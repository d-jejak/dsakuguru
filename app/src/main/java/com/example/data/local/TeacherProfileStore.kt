package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.model.AppThemeMode
import com.example.model.JenjangPendidikan
import com.example.model.TeacherProfile
import com.example.util.ProfilePhotoHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.teacherDataStore by preferencesDataStore(name = "teacher_profile_prefs")

class TeacherProfileStore(private val context: Context) {

    private object Keys {
        val NAMA_GURU = stringPreferencesKey("nama_guru")
        val NIP_GURU = stringPreferencesKey("nip_guru")
        val NAMA_SEKOLAH = stringPreferencesKey("nama_sekolah")
        val NPSN = stringPreferencesKey("npsn")
        val KEPALA_SEKOLAH = stringPreferencesKey("kepala_sekolah")
        val NIP_KEPALA_SEKOLAH = stringPreferencesKey("nip_kepala_sekolah")
        val KOTA = stringPreferencesKey("kota")
        val TAHUN_AJARAN = stringPreferencesKey("tahun_ajaran")
        val DEFAULT_JENJANG = stringPreferencesKey("default_jenjang")
        val IS_GURU_KELAS_SD = booleanPreferencesKey("is_guru_kelas_sd")
        val MATA_PELAJARAN_DIAMPU = stringPreferencesKey("mata_pelajaran_diampu")
        val TEACHER_ROLE_TYPE = stringPreferencesKey("teacher_role_type")
        val WHATSAPP_NUMBER = stringPreferencesKey("whatsapp_number")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AUTO_SYNC_ENABLED = booleanPreferencesKey("auto_sync_enabled")
        val LOGGED_IN_USER_ID = stringPreferencesKey("logged_in_user_id")
        val GITHUB_UPDATE_REPO = stringPreferencesKey("github_update_repo")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val APP_LOCK_TIMEOUT_SECONDS = intPreferencesKey("app_lock_timeout_seconds")
        val KOP_BARIS_1 = stringPreferencesKey("kop_baris_1")
        val KOP_BARIS_2 = stringPreferencesKey("kop_baris_2")
        val KOP_NAMA_SEKOLAH = stringPreferencesKey("kop_nama_sekolah")
        val KOP_ALAMAT = stringPreferencesKey("kop_alamat")
        val KOP_KONTAK = stringPreferencesKey("kop_kontak")
        val KOP_LOGO_PATH = stringPreferencesKey("kop_logo_path")
        val KOP_LOGO_KANAN_PATH = stringPreferencesKey("kop_logo_kanan_path")
        val ROLE_CONFIRMED_LOCKED = booleanPreferencesKey("role_confirmed_locked")
        val ROLE_CONFIRMED_AT_MS = longPreferencesKey("role_confirmed_at_ms")
    }

    val profileFlow: Flow<TeacherProfile> = context.teacherDataStore.data.map { prefs ->
        val default = TeacherProfile()
        val rawSubjects = prefs[Keys.MATA_PELAJARAN_DIAMPU].orEmpty()
        val parsedSubjects = rawSubjects
            .split("||")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
        TeacherProfile(
            namaGuru = prefs[Keys.NAMA_GURU] ?: default.namaGuru,
            nipGuru = prefs[Keys.NIP_GURU] ?: default.nipGuru,
            namaSekolah = prefs[Keys.NAMA_SEKOLAH] ?: default.namaSekolah,
            kepalaSekolah = prefs[Keys.KEPALA_SEKOLAH] ?: default.kepalaSekolah,
            nipKepalaSekolah = prefs[Keys.NIP_KEPALA_SEKOLAH] ?: default.nipKepalaSekolah,
            kota = prefs[Keys.KOTA] ?: default.kota,
            tahunAjaran = prefs[Keys.TAHUN_AJARAN] ?: default.tahunAjaran,
            defaultJenjang = JenjangPendidikan.fromCode(prefs[Keys.DEFAULT_JENJANG]),
            isGuruKelasSd = prefs[Keys.IS_GURU_KELAS_SD] ?: default.isGuruKelasSd,
            mataPelajaranDiampu = parsedSubjects,
            npsn = prefs[Keys.NPSN] ?: default.npsn,
            teacherRoleType = prefs[Keys.TEACHER_ROLE_TYPE] ?: default.teacherRoleType,
            whatsappNumber = prefs[Keys.WHATSAPP_NUMBER] ?: default.whatsappNumber,
            kopBaris1 = prefs[Keys.KOP_BARIS_1] ?: default.kopBaris1,
            kopBaris2 = prefs[Keys.KOP_BARIS_2] ?: default.kopBaris2,
            kopNamaSekolah = prefs[Keys.KOP_NAMA_SEKOLAH] ?: default.kopNamaSekolah,
            kopAlamat = prefs[Keys.KOP_ALAMAT] ?: default.kopAlamat,
            kopKontak = prefs[Keys.KOP_KONTAK] ?: default.kopKontak,
            kopLogoPath = prefs[Keys.KOP_LOGO_PATH] ?: default.kopLogoPath,
            kopLogoKananPath = prefs[Keys.KOP_LOGO_KANAN_PATH] ?: default.kopLogoKananPath,
            roleConfirmedLocked = prefs[Keys.ROLE_CONFIRMED_LOCKED] ?: default.roleConfirmedLocked,
            roleConfirmedAtMs = prefs[Keys.ROLE_CONFIRMED_AT_MS] ?: default.roleConfirmedAtMs
        )
    }

    val themeModeFlow: Flow<AppThemeMode> = context.teacherDataStore.data.map { prefs ->
        AppThemeMode.fromCode(prefs[Keys.THEME_MODE])
    }

    val autoSyncEnabledFlow: Flow<Boolean> = context.teacherDataStore.data.map { prefs ->
        prefs[Keys.AUTO_SYNC_ENABLED] ?: true
    }

    val loggedInUserIdFlow: Flow<String?> = context.teacherDataStore.data.map { prefs ->
        prefs[Keys.LOGGED_IN_USER_ID]?.takeIf { it.isNotBlank() }
    }

    val githubUpdateRepoFlow: Flow<String> = context.teacherDataStore.data.map { prefs ->
        prefs[Keys.GITHUB_UPDATE_REPO]?.takeIf { it.isNotBlank() }
            ?: BuildConfig.GITHUB_UPDATE_REPO
    }

    val appLockEnabledFlow: Flow<Boolean> = context.teacherDataStore.data.map { prefs ->
        prefs[Keys.APP_LOCK_ENABLED] ?: false
    }

    val appLockTimeoutSecondsFlow: Flow<Int> = context.teacherDataStore.data.map { prefs ->
        (prefs[Keys.APP_LOCK_TIMEOUT_SECONDS] ?: 0).coerceIn(0, 300)
    }

    fun userPhotoPathFlow(userId: String, userEmail: String = ""): Flow<String?> {
        val idKey = stringPreferencesKey("user_photo_path_$userId")
        val normalizedEmail = ProfilePhotoHelper.normalizeEmailKey(userEmail)
        val emailKey = if (normalizedEmail.isNotBlank()) {
            stringPreferencesKey("user_photo_path_email_$normalizedEmail")
        } else {
            null
        }
        return context.teacherDataStore.data.map { prefs ->
            val fromId = prefs[idKey]?.takeIf { it.isNotBlank() }
            val fromEmail = emailKey?.let { prefs[it]?.takeIf { path -> path.isNotBlank() } }
            val preferred = when {
                ProfilePhotoHelper.isValidAvatarFile(fromId) -> fromId
                ProfilePhotoHelper.isValidAvatarFile(fromEmail) -> fromEmail
                else -> null
            }
            ProfilePhotoHelper.resolveSavedAvatarPath(
                context = context,
                userId = userId,
                userEmail = userEmail,
                preferredCandidate = preferred
            )
        }
    }

    fun resolveUserPhotoPathNow(userId: String, userEmail: String = ""): String? {
        return ProfilePhotoHelper.resolveSavedAvatarPath(
            context = context,
            userId = userId,
            userEmail = userEmail
        )
    }

    fun readAnnouncementIdsFlow(userId: String): Flow<Set<String>> {
        val key = stringSetPreferencesKey("read_announcements_$userId")
        return context.teacherDataStore.data.map { prefs ->
            prefs[key] ?: emptySet()
        }
    }

    suspend fun saveProfile(profile: TeacherProfile) {
        context.teacherDataStore.edit { prefs ->
            prefs[Keys.NAMA_GURU] = profile.namaGuru.trim()
            prefs[Keys.NIP_GURU] = profile.nipGuru.trim()
            prefs[Keys.NAMA_SEKOLAH] = profile.namaSekolah.trim()
            prefs[Keys.KEPALA_SEKOLAH] = profile.kepalaSekolah.trim()
            prefs[Keys.NIP_KEPALA_SEKOLAH] = profile.nipKepalaSekolah.trim()
            prefs[Keys.KOTA] = profile.kota.trim()
            prefs[Keys.TAHUN_AJARAN] = profile.tahunAjaran.trim()
            prefs[Keys.DEFAULT_JENJANG] = profile.defaultJenjang.code
            prefs[Keys.IS_GURU_KELAS_SD] = profile.isGuruKelasSd
            prefs[Keys.MATA_PELAJARAN_DIAMPU] = profile.mataPelajaranDiampu
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString("||")
            prefs[Keys.NPSN] = profile.npsn.filter { it in '0'..'9' }.take(8)
            prefs[Keys.TEACHER_ROLE_TYPE] = profile.teacherRoleType.trim()
            prefs[Keys.WHATSAPP_NUMBER] = profile.whatsappNumber.filter { it in '0'..'9' }.take(15)
            prefs[Keys.KOP_BARIS_1] = profile.kopBaris1.trim()
            prefs[Keys.KOP_BARIS_2] = profile.kopBaris2.trim()
            prefs[Keys.KOP_NAMA_SEKOLAH] = profile.kopNamaSekolah.trim()
            prefs[Keys.KOP_ALAMAT] = profile.kopAlamat.trim()
            prefs[Keys.KOP_KONTAK] = profile.kopKontak.trim()
            prefs[Keys.KOP_LOGO_PATH] = profile.kopLogoPath.trim()
            prefs[Keys.KOP_LOGO_KANAN_PATH] = profile.kopLogoKananPath.trim()
            prefs[Keys.ROLE_CONFIRMED_LOCKED] = profile.roleConfirmedLocked
            prefs[Keys.ROLE_CONFIRMED_AT_MS] = profile.roleConfirmedAtMs
        }
    }

    fun isRoleConfirmedLockedFlow(userId: String): Flow<Boolean> {
        val key = booleanPreferencesKey("role_confirmed_locked_$userId")
        return context.teacherDataStore.data.map { prefs -> prefs[key] ?: false }
    }

    suspend fun setUserRoleConfirmedLock(userId: String, locked: Boolean, confirmedAtMs: Long) {
        if (userId.isBlank()) return
        val lockKey = booleanPreferencesKey("role_confirmed_locked_$userId")
        val tsKey = longPreferencesKey("role_confirmed_at_ms_$userId")
        context.teacherDataStore.edit { prefs ->
            prefs[lockKey] = locked
            prefs[tsKey] = confirmedAtMs
            prefs[Keys.ROLE_CONFIRMED_LOCKED] = locked
            prefs[Keys.ROLE_CONFIRMED_AT_MS] = confirmedAtMs
        }
    }

    suspend fun saveThemeMode(mode: AppThemeMode) {
        context.teacherDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.code
        }
    }

    suspend fun saveDefaultJenjang(jenjang: JenjangPendidikan) {
        context.teacherDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_JENJANG] = jenjang.code
        }
    }

    suspend fun saveAutoSyncEnabled(enabled: Boolean) {
        context.teacherDataStore.edit { prefs ->
            prefs[Keys.AUTO_SYNC_ENABLED] = enabled
        }
    }

    suspend fun saveLoggedInUserId(userId: String?) {
        context.teacherDataStore.edit { prefs ->
            if (userId.isNullOrBlank()) {
                prefs.remove(Keys.LOGGED_IN_USER_ID)
            } else {
                prefs[Keys.LOGGED_IN_USER_ID] = userId
            }
        }
    }

    suspend fun saveGithubUpdateRepo(repoSlug: String) {
        context.teacherDataStore.edit { prefs ->
            val trimmed = repoSlug.trim()
            if (trimmed.isBlank()) {
                prefs.remove(Keys.GITHUB_UPDATE_REPO)
            } else {
                prefs[Keys.GITHUB_UPDATE_REPO] = trimmed
            }
        }
    }

    suspend fun saveAppLockEnabled(enabled: Boolean) {
        context.teacherDataStore.edit { prefs ->
            prefs[Keys.APP_LOCK_ENABLED] = enabled
        }
    }

    suspend fun saveAppLockTimeoutSeconds(seconds: Int) {
        val allowed = if (seconds in listOf(0, 60, 300)) seconds else 0
        context.teacherDataStore.edit { prefs ->
            prefs[Keys.APP_LOCK_TIMEOUT_SECONDS] = allowed
        }
    }

    suspend fun saveUserPhotoPath(userId: String, photoPath: String?, userEmail: String = "") {
        ProfilePhotoHelper.persistPhotoPathSync(context, userId, userEmail, photoPath)
        val idKey = stringPreferencesKey("user_photo_path_$userId")
        val normalizedEmail = ProfilePhotoHelper.normalizeEmailKey(userEmail)
        val emailKey = if (normalizedEmail.isNotBlank()) {
            stringPreferencesKey("user_photo_path_email_$normalizedEmail")
        } else {
            null
        }
        context.teacherDataStore.edit { prefs ->
            if (photoPath.isNullOrBlank()) {
                prefs.remove(idKey)
                if (emailKey != null) prefs.remove(emailKey)
            } else {
                prefs[idKey] = photoPath
                if (emailKey != null) prefs[emailKey] = photoPath
            }
        }
    }

    suspend fun markAnnouncementRead(userId: String, announcementId: String) {
        if (userId.isBlank() || announcementId.isBlank()) return
        val key = stringSetPreferencesKey("read_announcements_$userId")
        context.teacherDataStore.edit { prefs ->
            val updated = (prefs[key] ?: emptySet()) + announcementId
            prefs[key] = updated.toList().takeLast(500).toSet()
        }
    }

    suspend fun markAllAnnouncementsRead(userId: String, announcementIds: Collection<String>) {
        if (userId.isBlank() || announcementIds.isEmpty()) return
        val key = stringSetPreferencesKey("read_announcements_$userId")
        context.teacherDataStore.edit { prefs ->
            val updated = (prefs[key] ?: emptySet()) + announcementIds
            prefs[key] = updated.toList().takeLast(500).toSet()
        }
    }
}
