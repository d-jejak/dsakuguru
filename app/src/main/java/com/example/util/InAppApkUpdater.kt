package com.example.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.data.remote.AppReleaseInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.InetAddress
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit

sealed interface ApkDownloadState {
    data object Idle : ApkDownloadState

    data class Downloading(
        val tagName: String,
        val progressPercent: Int?,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : ApkDownloadState

    data class Verifying(val tagName: String) : ApkDownloadState

    data class ReadyToInstall(
        val tagName: String,
        val apkPath: String,
        val incomingVersionCode: Long?
    ) : ApkDownloadState

    data class PermissionRequired(
        val tagName: String,
        val apkPath: String
    ) : ApkDownloadState

    data class SignatureConflict(
        val tagName: String,
        val apkPath: String,
        val installedShaShort: String,
        val incomingShaShort: String
    ) : ApkDownloadState

    data class VersionConflict(
        val tagName: String,
        val installedVersionCode: Long,
        val incomingVersionCode: Long
    ) : ApkDownloadState

    data class Error(
        val message: String,
        val fallbackUrl: String?
    ) : ApkDownloadState
}

object InAppApkUpdater {

    private const val UPDATES_SUBDIR = "updates"
    private const val SAFE_APK_FILENAME = "dsaku-guru-update.apk"
    private const val MAX_APK_SIZE_BYTES = 200L * 1024L * 1024L // 200 MB safety cap
    private const val MAX_REDIRECT_HOPS = 5
    private const val APK_MIME_TYPE = "application/vnd.android.package-archive"

    private val allowedDownloadHosts = setOf(
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "github-releases.githubusercontent.com",
        "codeload.github.com"
    )

    private val downloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }

    fun isAllowedReleaseUrl(rawUrl: String): Boolean {
        val parsed = rawUrl.trim().toHttpUrlOrNull() ?: return false
        if (!parsed.isHttps) return false
        if (parsed.username.isNotEmpty() || parsed.password.isNotEmpty()) return false
        val host = parsed.host.lowercase(Locale.ROOT)
        return host in allowedDownloadHosts || host.endsWith(".githubusercontent.com")
    }

    private fun isPublicNonPrivateHost(host: String): Boolean {
        val lower = host.lowercase(Locale.ROOT)
        if (lower == "localhost" || lower.endsWith(".local") || lower.endsWith(".internal")) {
            return false
        }
        return runCatching {
            val addresses = InetAddress.getAllByName(host)
            addresses.isNotEmpty() && addresses.all { addr ->
                !addr.isAnyLocalAddress &&
                    !addr.isLoopbackAddress &&
                    !addr.isLinkLocalAddress &&
                    !addr.isSiteLocalAddress &&
                    !addr.isMulticastAddress
            }
        }.getOrDefault(false)
    }

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        return runCatching {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun launchApkInstaller(context: Context, apkPath: String): Result<Unit> {
        return runCatching {
            val updatesDir = File(context.cacheDir, UPDATES_SUBDIR).canonicalFile
            val apkFile = File(apkPath).canonicalFile
            require(apkFile.path.startsWith(updatesDir.path + File.separator)) {
                "Lokasi berkas pembaruan tidak valid."
            }
            require(apkFile.exists() && apkFile.length() > 1024L) {
                "Berkas APK tidak ditemukan atau rusak."
            }
            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, APK_MIME_TYPE)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
        }
    }

    suspend fun downloadAndVerifyRelease(
        context: Context,
        release: AppReleaseInfo,
        onState: (ApkDownloadState) -> Unit
    ): ApkDownloadState = withContext(Dispatchers.IO) {
        val rawApkUrl = release.apkDownloadUrl?.takeIf { it.isNotBlank() }
        if (rawApkUrl == null) {
            val err = ApkDownloadState.Error(
                message = "Rilis ${release.tagName} belum menyertakan berkas .apk langsung. Silakan buka halaman rilis di browser.",
                fallbackUrl = release.releasePageUrl
            )
            onState(err)
            return@withContext err
        }

        if (!isAllowedReleaseUrl(rawApkUrl)) {
            val err = ApkDownloadState.Error(
                message = "Tautan unduhan pembaruan tidak berasal dari domain rilis GitHub HTTPS resmi.",
                fallbackUrl = release.releasePageUrl
            )
            onState(err)
            return@withContext err
        }

        val updatesDir = File(context.cacheDir, UPDATES_SUBDIR).apply { mkdirs() }
        val canonicalDir = updatesDir.canonicalFile
        // Clean up any stale APK downloads first to save storage
        updatesDir.listFiles()?.forEach { file ->
            if (file.isFile) runCatching { file.delete() }
        }

        val targetFile = File(canonicalDir, SAFE_APK_FILENAME).canonicalFile
        if (!targetFile.path.startsWith(canonicalDir.path + File.separator)) {
            val err = ApkDownloadState.Error(
                message = "Gagal menyiapkan direktori unduhan aman.",
                fallbackUrl = release.primaryDownloadUrl
            )
            onState(err)
            return@withContext err
        }

        val tempFile = File(canonicalDir, "$SAFE_APK_FILENAME.part").canonicalFile
        if (!tempFile.path.startsWith(canonicalDir.path + File.separator)) {
            val err = ApkDownloadState.Error(
                message = "Gagal menyiapkan berkas sementara unduhan.",
                fallbackUrl = release.primaryDownloadUrl
            )
            onState(err)
            return@withContext err
        }

        onState(
            ApkDownloadState.Downloading(
                tagName = release.tagName,
                progressPercent = 0,
                downloadedBytes = 0L,
                totalBytes = release.apkSizeBytes ?: -1L
            )
        )

        try {
            var currentUrl: String = rawApkUrl
            var response = executeValidatedRequest(currentUrl)
            var hops = 0
            while (response.isRedirect && hops < MAX_REDIRECT_HOPS) {
                val location = response.header("Location")?.trim()?.takeIf { it.isNotEmpty() }
                response.close()
                if (location == null) {
                    val err = ApkDownloadState.Error(
                        message = "Tautan pengalihan unduhan tidak valid.",
                        fallbackUrl = release.primaryDownloadUrl
                    )
                    onState(err)
                    return@withContext err
                }
                val resolved = currentUrl.toHttpUrlOrNull()?.resolve(location)?.toString()
                if (resolved == null || !isAllowedReleaseUrl(resolved)) {
                    val err = ApkDownloadState.Error(
                        message = "Pengalihan unduhan diblokir karena tidak berasal dari server rilis GitHub HTTPS.",
                        fallbackUrl = release.releasePageUrl
                    )
                    onState(err)
                    return@withContext err
                }
                currentUrl = resolved
                hops++
                response = executeValidatedRequest(currentUrl)
            }

            response.use { finalResponse ->
                if (!finalResponse.isSuccessful) {
                    val err = ApkDownloadState.Error(
                        message = "Gagal mengunduh APK (HTTP ${finalResponse.code}). Coba lagi atau unduh via browser.",
                        fallbackUrl = release.primaryDownloadUrl
                    )
                    onState(err)
                    return@withContext err
                }

                val body = finalResponse.body ?: run {
                    val err = ApkDownloadState.Error(
                        message = "Server mengembalikan berkas pembaruan kosong.",
                        fallbackUrl = release.primaryDownloadUrl
                    )
                    onState(err)
                    return@withContext err
                }

                val headerLength = body.contentLength()
                val totalBytes = when {
                    headerLength > 0L -> headerLength
                    (release.apkSizeBytes ?: 0L) > 0L -> release.apkSizeBytes!!
                    else -> -1L
                }
                if (totalBytes > MAX_APK_SIZE_BYTES) {
                    val err = ApkDownloadState.Error(
                        message = "Ukuran berkas pembaruan melebihi batas aman (200 MB).",
                        fallbackUrl = release.releasePageUrl
                    )
                    onState(err)
                    return@withContext err
                }

                var downloaded = 0L
                var lastEmitTime = 0L
                var headerChecked = false
                val buffer = ByteArray(16 * 1024)

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            if (!headerChecked && read >= 4) {
                                headerChecked = true
                                val isZipMagic = buffer[0] == 0x50.toByte() &&
                                    buffer[1] == 0x4B.toByte() &&
                                    buffer[2] == 0x03.toByte() &&
                                    buffer[3] == 0x04.toByte()
                                if (!isZipMagic) {
                                    throw IOException("Berkas yang diunduh bukan paket APK yang valid.")
                                }
                            }
                            downloaded += read
                            if (downloaded > MAX_APK_SIZE_BYTES) {
                                throw IOException("Ukuran berkas melebihi batas aman (200 MB).")
                            }
                            output.write(buffer, 0, read)

                            val now = System.currentTimeMillis()
                            if (now - lastEmitTime >= 120L) {
                                lastEmitTime = now
                                val percent = if (totalBytes > 0L) {
                                    ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                } else {
                                    null
                                }
                                onState(
                                    ApkDownloadState.Downloading(
                                        tagName = release.tagName,
                                        progressPercent = percent,
                                        downloadedBytes = downloaded,
                                        totalBytes = totalBytes
                                    )
                                )
                            }
                        }
                        output.flush()
                    }
                }

                if (!headerChecked || downloaded < 1024L) {
                    runCatching { tempFile.delete() }
                    val err = ApkDownloadState.Error(
                        message = "Unduhan tidak lengkap atau bukan berkas APK yang sah.",
                        fallbackUrl = release.primaryDownloadUrl
                    )
                    onState(err)
                    return@withContext err
                }
            }

            if (targetFile.exists()) runCatching { targetFile.delete() }
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                runCatching { tempFile.delete() }
            }

            onState(ApkDownloadState.Verifying(release.tagName))
            val verifiedState = verifyApkCompatibility(context, targetFile, release)
            onState(verifiedState)
            verifiedState
        } catch (ce: CancellationException) {
            runCatching { tempFile.delete() }
            runCatching { targetFile.delete() }
            throw ce
        } catch (e: IOException) {
            runCatching { tempFile.delete() }
            val err = ApkDownloadState.Error(
                message = e.message ?: "Koneksi terputus saat mengunduh pembaruan.",
                fallbackUrl = release.primaryDownloadUrl
            )
            onState(err)
            err
        } catch (e: Exception) {
            runCatching { tempFile.delete() }
            val err = ApkDownloadState.Error(
                message = "Gagal memproses pembaruan: ${e.message ?: "Kesalahan tidak diketahui"}",
                fallbackUrl = release.primaryDownloadUrl
            )
            onState(err)
            err
        }
    }

    private fun executeValidatedRequest(url: String): okhttp3.Response {
        val parsed = url.toHttpUrlOrNull()
            ?: throw IOException("URL pembaruan tidak valid.")
        if (!parsed.isHttps || !isPublicNonPrivateHost(parsed.host)) {
            throw IOException("Server pembaruan tidak diizinkan.")
        }
        val request = Request.Builder()
            .url(parsed)
            .header("Accept", "application/octet-stream")
            .header("User-Agent", "DSakuGuru-Android-Updater")
            .get()
            .build()
        return downloadClient.newCall(request).execute()
    }

    private fun verifyApkCompatibility(
        context: Context,
        apkFile: File,
        release: AppReleaseInfo
    ): ApkDownloadState {
        val pm = context.packageManager
        val archiveInfo = readArchivePackageInfo(pm, apkFile.absolutePath)
            ?: return ApkDownloadState.Error(
                message = "Berkas APK gagal dibaca sistem Android. Coba unduh ulang.",
                fallbackUrl = release.primaryDownloadUrl
            )

        if (archiveInfo.packageName != context.packageName) {
            runCatching { apkFile.delete() }
            return ApkDownloadState.Error(
                message = "Paket APK (${archiveInfo.packageName}) tidak sesuai dengan D'SAKU GURU.",
                fallbackUrl = release.releasePageUrl
            )
        }

        val installedInfo = readInstalledPackageInfo(pm, context.packageName)
        val installedCode = installedInfo?.let(::extractVersionCode) ?: 0L
        val incomingCode = extractVersionCode(archiveInfo)

        if (installedCode > 0L && incomingCode < installedCode) {
            return ApkDownloadState.VersionConflict(
                tagName = release.tagName,
                installedVersionCode = installedCode,
                incomingVersionCode = incomingCode
            )
        }

        val installedCerts = installedInfo?.let(::extractSigningSha256Set).orEmpty()
        val incomingCerts = extractSigningSha256Set(archiveInfo)

        if (installedCerts.isNotEmpty() && incomingCerts.isNotEmpty()) {
            val hasMatchingCert = installedCerts.any { it in incomingCerts }
            if (!hasMatchingCert) {
                return ApkDownloadState.SignatureConflict(
                    tagName = release.tagName,
                    apkPath = apkFile.absolutePath,
                    installedShaShort = installedCerts.first().take(17),
                    incomingShaShort = incomingCerts.first().take(17)
                )
            }
        }

        return if (canInstallPackages(context)) {
            ApkDownloadState.ReadyToInstall(
                tagName = release.tagName,
                apkPath = apkFile.absolutePath,
                incomingVersionCode = incomingCode
            )
        } else {
            ApkDownloadState.PermissionRequired(
                tagName = release.tagName,
                apkPath = apkFile.absolutePath
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun readArchivePackageInfo(pm: PackageManager, apkPath: String): PackageInfo? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(
                    apkPath,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pm.getPackageArchiveInfo(apkPath, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                pm.getPackageArchiveInfo(apkPath, PackageManager.GET_SIGNATURES)
            }
        }.getOrNull()
    }

    @Suppress("DEPRECATION")
    private fun readInstalledPackageInfo(pm: PackageManager, packageName: String): PackageInfo? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pm.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                pm.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
            }
        }.getOrNull()
    }

    @Suppress("DEPRECATION")
    private fun extractVersionCode(info: PackageInfo): Long {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            info.versionCode.toLong()
        }
    }

    @Suppress("DEPRECATION")
    private fun extractSigningSha256Set(info: PackageInfo): Set<String> {
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo
            if (signingInfo != null) {
                if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
            } else {
                null
            }
        } else {
            info.signatures
        } ?: return emptySet()

        val md = MessageDigest.getInstance("SHA-256")
        return signatures.mapNotNull { sig ->
            runCatching {
                val digest = md.digest(sig.toByteArray())
                digest.joinToString(":") { b -> String.format(Locale.US, "%02X", b) }
            }.getOrNull()
        }.toSet()
    }

    fun getInstalledSignatureShort(context: Context): String? {
        val info = readInstalledPackageInfo(context.packageManager, context.packageName) ?: return null
        return extractSigningSha256Set(info).firstOrNull()?.take(17)
    }

    fun getInstalledSigningFingerprints(context: Context): Pair<String, String>? {
        val info = readInstalledPackageInfo(context.packageManager, context.packageName) ?: return null
        val sha1 = extractSigningDigestSet(info, "SHA-1").firstOrNull() ?: return null
        val sha256 = extractSigningDigestSet(info, "SHA-256").firstOrNull() ?: return null
        return sha1 to sha256
    }

    @Suppress("DEPRECATION")
    private fun extractSigningDigestSet(info: PackageInfo, algorithm: String): Set<String> {
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo
            if (signingInfo != null) {
                if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
            } else {
                null
            }
        } else {
            info.signatures
        } ?: return emptySet()

        val md = MessageDigest.getInstance(algorithm)
        return signatures.mapNotNull { sig ->
            runCatching {
                val digest = md.digest(sig.toByteArray())
                digest.joinToString(":") { b -> String.format(Locale.US, "%02X", b) }
            }.getOrNull()
        }.toSet()
    }

    fun formatBytesMb(bytes: Long): String {
        if (bytes <= 0L) return "0.0 MB"
        return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    }
}
