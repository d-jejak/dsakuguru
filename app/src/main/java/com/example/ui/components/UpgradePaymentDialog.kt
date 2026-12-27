package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.UpgradePaymentConfig
import com.example.model.UpgradePaymentMethod
import com.example.model.UpgradePaymentRequest
import com.example.model.UpgradeRequestStatus
import com.example.model.UserAccount
import com.example.model.WhatsAppHelper
import com.example.model.computeUpgradeUniqueCode
import com.example.model.formatRupiah
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
import com.example.ui.theme.VioletPrimary
import com.example.util.UpgradePaymentRepository
import kotlinx.coroutines.launch
import java.net.URLEncoder
import java.util.UUID

/**
 * Semi-automated BRI Transfer / QRIS Upgrade Dialog with WhatsApp confirmation handoff.
 */
@Composable
fun UpgradePaymentDialog(
    currentUser: UserAccount,
    currentDailyLimit: Int,
    onDismiss: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var config by remember { mutableStateOf(UpgradePaymentConfig()) }
    var latestRequest by remember { mutableStateOf<UpgradePaymentRequest?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isSubmitting by remember { mutableStateOf(false) }

    var selectedPkgId by remember { mutableStateOf("PRO_15") }
    var selectedMethod by remember { mutableStateOf(UpgradePaymentMethod.BRI) }
    var senderName by remember { mutableStateOf(currentUser.fullName) }
    var note by remember { mutableStateOf("") }

    val uniqueCode = remember(currentUser.id) {
        computeUpgradeUniqueCode(currentUser.id, System.currentTimeMillis())
    }

    LaunchedEffect(currentUser.id) {
        isLoading = true
        val loadedCfg = UpgradePaymentRepository.loadConfig(context)
        config = loadedCfg
        if (loadedCfg.packages.isNotEmpty() && loadedCfg.packages.none { it.id == selectedPkgId }) {
            selectedPkgId = loadedCfg.packages.getOrNull(1)?.id ?: loadedCfg.packages.first().id
        }
        latestRequest = UpgradePaymentRepository.loadMyLatestRequest(context, currentUser.id)
        if (!loadedCfg.isBriConfigured && loadedCfg.isQrisConfigured) {
            selectedMethod = UpgradePaymentMethod.QRIS
        }
        isLoading = false
    }

    val selectedPackage = config.packages.firstOrNull { it.id == selectedPkgId } ?: config.packages.first()
    val totalAmount = selectedPackage.priceRupiah + uniqueCode
    val qrisBitmap = remember(config.qrisImageBase64) {
        UpgradePaymentRepository.decodeBase64Bitmap(config.qrisImageBase64)
    }

    fun copyText(label: String, value: String) {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cb?.setPrimaryClip(ClipData.newPlainText(label, value))
        onNotify("$label disalin ke clipboard.")
    }

    fun openWhatsAppConfirm(req: UpgradePaymentRequest) {
        val adminWa = WhatsAppHelper.normalize(config.adminWhatsapp)
        val msg = buildString {
            appendLine("Halo Admin D'SAKU GURU, saya ingin konfirmasi pembayaran upgrade kuota AI:")
            appendLine("• Nama: ${req.userName}")
            appendLine("• Email: ${req.userEmail}")
            appendLine("• Sekolah: ${req.schoolName.ifBlank { "-" }}")
            appendLine("• Paket: ${req.packageName} (${req.quotaLabel})")
            appendLine("• Metode: ${req.method.label}")
            appendLine("• Total Transfer: ${req.formattedTotal} (kode unik ${req.uniqueCode})")
            if (req.senderName.isNotBlank()) appendLine("• Nama Pengirim: ${req.senderName}")
            appendLine("Mohon aktivasi paket. Bukti transfer saya lampirkan berikut ini.")
        }
        val encoded = URLEncoder.encode(msg, "UTF-8")
        val url = if (adminWa.length >= 10) "https://wa.me/$adminWa?text=$encoded" else "https://wa.me/?text=$encoded"
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure {
            onNotify("Tidak dapat membuka WhatsApp. Silakan hubungi Admin secara manual.")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.RocketLaunch,
                    contentDescription = null,
                    tint = VioletPrimary
                )
                Column {
                    Text(
                        text = "Upgrade Kuota AI",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                    )
                    Text(
                        text = "Kuota Anda saat ini: $currentDailyLimit dok/hari • Bayar via BRI / QRIS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Show status banner if user has an existing request
                    latestRequest?.let { req ->
                        val (bg, fg, icon) = when (req.status) {
                            UpgradeRequestStatus.PENDING -> Triple(StatusWarningBg, StatusWarningFg, Icons.Rounded.HourglassTop)
                            UpgradeRequestStatus.APPROVED -> Triple(StatusSuccessBg, StatusSuccessFg, Icons.Rounded.CheckCircle)
                            UpgradeRequestStatus.REJECTED -> Triple(StatusErrorBg, StatusErrorFg, Icons.Rounded.HourglassTop)
                        }
                        Surface(
                            color = bg,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, fg.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Pengajuan Terakhir: ${req.status.label}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = fg
                                    )
                                }
                                Text(
                                    text = "${req.packageName} (${req.quotaLabel}) • ${req.formattedTotal}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = fg
                                )
                                if (req.status == UpgradeRequestStatus.PENDING) {
                                    OutlinedButton(
                                        onClick = { openWhatsAppConfirm(req) },
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(1.dp, fg.copy(alpha = 0.5f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("upgrade_wa_resend_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Kirim Bukti ke WA Admin", color = fg, fontWeight = FontWeight.Bold)
                                    }
                                } else if (req.status == UpgradeRequestStatus.APPROVED) {
                                    val memberUrl = config.effectiveMemberGroupUrl
                                    HorizontalDivider(color = fg.copy(alpha = 0.25f))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = "Grup WhatsApp Khusus Member",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = fg
                                        )
                                    }
                                    Text(
                                        text = "Terima kasih telah melakukan pembayaran dan disetujui Admin! Gabung ke grup khusus member di bawah ini:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = fg.copy(alpha = 0.92f)
                                    )
                                    Button(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(memberUrl)))
                                            }.onFailure {
                                                onNotify("Gagal membuka tautan grup WhatsApp. Gunakan tombol Salin Link.")
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = StatusSuccessFg),
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("upgrade_join_member_group_button")
                                    ) {
                                        Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Gabung Grup Member WA", fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { copyText("Link Grup Member WA", memberUrl) },
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(1.dp, fg.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("upgrade_copy_member_group_button")
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Salin Link Grup Member", color = fg, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "1. Pilih Paket Upgrade",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                    )
                    config.packages.forEach { pkg ->
                        val selected = pkg.id == selectedPackage.id
                        Surface(
                            onClick = { selectedPkgId = pkg.id },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) VioletPrimary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("upgrade_pkg_${pkg.id.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pkg.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (selected) VioletPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${pkg.quotaLabel} • ${pkg.durationLabel}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (pkg.description.isNotBlank()) {
                                        Text(
                                            text = pkg.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = pkg.formattedPrice,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                    color = if (selected) VioletPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    Text(
                        text = "2. Pilih Metode Pembayaran",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UpgradePaymentMethod.entries.forEach { method ->
                            FilterChip(
                                selected = selectedMethod == method,
                                onClick = { selectedMethod = method },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (method == UpgradePaymentMethod.BRI) {
                                            Icons.Rounded.AccountBalance
                                        } else {
                                            Icons.Rounded.QrCode2
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                label = { Text(if (method == UpgradePaymentMethod.BRI) "BRI / BRImo" else "QRIS") },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("upgrade_method_${method.code.lowercase()}")
                            )
                        }
                    }

                    // Total nominal box
                    Surface(
                        color = GoldAccent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Total Transfer (termasuk kode unik $uniqueCode)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatRupiah(totalAmount),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            TextButton(
                                onClick = { copyText("Nominal transfer", totalAmount.toString()) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin nominal", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Salin")
                            }
                        }
                    }

                    // Payment instructions card
                    if (selectedMethod == UpgradePaymentMethod.BRI) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (config.isBriConfigured) {
                                    Text(
                                        text = "Bank ${config.bankName}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = VioletPrimary
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = config.accountNumber,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        TextButton(
                                            onClick = { copyText("Nomor Rekening", config.accountNumber.replace(" ", "")) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin rekening", modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Salin")
                                        }
                                    }
                                    Text(
                                        text = "a.n. ${config.accountHolder}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Text(
                                        text = "Nomor rekening BRI belum diatur oleh Admin. Silakan hubungi Admin melalui tab Pengaturan → Akun Guru → Upgrade.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StatusWarningFg
                                    )
                                }
                            }
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (qrisBitmap != null) {
                                    Image(
                                        bitmap = qrisBitmap.asImageBitmap(),
                                        contentDescription = "Kode QRIS Pembayaran",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(210.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.White)
                                            .padding(6.dp)
                                    )
                                    Text(
                                        text = "Scan QRIS di BRImo, DANA, OVO, GoPay, atau m-banking lainnya dengan nominal ${formatRupiah(totalAmount)}.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                } else {
                                    Text(
                                        text = "Gambar QRIS belum diunggah oleh Admin. Gunakan metode Transfer BRI / BRImo.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StatusWarningFg,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = senderName,
                        onValueChange = { senderName = it },
                        label = { Text("Nama Pengirim di Rekening / E-Wallet") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upgrade_sender_input")
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Catatan (opsional, mis: waktu transfer)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        isSubmitting = true
                        val req = UpgradePaymentRequest(
                            id = UUID.randomUUID().toString(),
                            userId = currentUser.id,
                            userName = currentUser.fullName,
                            userEmail = currentUser.email,
                            schoolName = currentUser.schoolName,
                            packageId = selectedPackage.id,
                            packageName = selectedPackage.name,
                            dailyLimit = selectedPackage.dailyLimit,
                            basePriceRupiah = selectedPackage.priceRupiah,
                            uniqueCode = uniqueCode,
                            totalAmountRupiah = totalAmount,
                            method = selectedMethod,
                            senderName = senderName,
                            note = note
                        )
                        val res = UpgradePaymentRepository.submitRequest(context, req)
                        isSubmitting = false
                        res.onSuccess { saved ->
                            latestRequest = saved
                            onNotify("Pengajuan upgrade dikirim! Silakan kirim bukti transfer ke WA Admin.")
                            openWhatsAppConfirm(saved)
                        }.onFailure { err ->
                            onNotify(err.message ?: "Gagal mengirim pengajuan upgrade.")
                        }
                    }
                },
                enabled = !isLoading && !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("upgrade_submit_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                } else {
                    Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ajukan & Konfirmasi WA", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Tutup")
            }
        }
    )
}
