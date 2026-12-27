package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.FeatureType
import com.example.model.JenjangHelper
import com.example.model.NpsnHelper
import com.example.model.TeacherProfile
import com.example.model.UserAccount
import com.example.model.UserRole
import com.example.ui.components.RoleConfirmationBannerCard
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftIconCircleButton
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletPrimary
import java.util.Calendar

/**
 * Strictly individual Principal workspace focused on personal administration
 * (SK, Surat Dinas, managerial AI documents, Kop Sekolah, calendar, archive & portfolio)
 * without cross-teacher NPSN linking or monitoring other teachers' accounts.
 */
@Composable
fun PrincipalDashboardScreen(
    currentUser: UserAccount,
    teacherProfile: TeacherProfile,
    onBack: () -> Unit,
    onOpenProfileSettings: () -> Unit,
    onNotify: (String) -> Unit,
    showBackButton: Boolean = true,
    headerTitle: String = "Beranda Kepala Sekolah",
    headerSubtitle: String = "Administrasi individu, SK, Surat Dinas & arsip pribadi",
    quickActionsMenu: (@Composable () -> Unit)? = null,
    personalDocsCount: Int = 0,
    personalCalendarCount: Int = 0,
    showRoleConfirmBanner: Boolean = false,
    onOpenRoleConfirm: () -> Unit = {},
    onOpenAiAssistant: () -> Unit = {},
    onOpenFeatureGenerator: (FeatureType) -> Unit = {},
    onOpenArchive: () -> Unit = {},
    onOpenCalendar: () -> Unit = {},
    onOpenPortfolio: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (showBackButton) {
        BackHandler(onBack = onBack)
    }

    val effectiveJenjang = remember(currentUser.schoolName, teacherProfile.namaSekolah, teacherProfile.defaultJenjang) {
        JenjangHelper.resolveEffectiveJenjang(
            schoolName = currentUser.schoolName.ifBlank { teacherProfile.namaSekolah },
            storedJenjang = teacherProfile.defaultJenjang
        )
    }
    val cleanNpsn = remember(teacherProfile.npsn) { NpsnHelper.normalize(teacherProfile.npsn) }
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 4..10 -> "Selamat pagi"
            in 11..14 -> "Selamat siang"
            in 15..18 -> "Selamat sore"
            else -> "Selamat malam"
        }
    }
    val hasCustomKop = remember(teacherProfile) { teacherProfile.hasCustomKop() }

    LazyColumn(
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showBackButton) {
                    SoftIconCircleButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali",
                        onClick = onBack,
                        modifier = Modifier.testTag("principal_back_button")
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = headerSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                quickActionsMenu?.invoke()
            }
        }

        // One-time role confirmation banner (when unlocked & not Admin)
        if (showRoleConfirmBanner && currentUser.role != UserRole.ADMIN) {
            item {
                RoleConfirmationBannerCard(onOpenConfirm = onOpenRoleConfirm)
            }
        }

        // Personal Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(Brush.linearGradient(listOf(VioletPrimary, VioletBright)))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.School,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "Kepala Sekolah • ${effectiveJenjang.code}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                                if (teacherProfile.roleConfirmedLocked) {
                                    Surface(
                                        color = GoldAccent.copy(alpha = 0.32f),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = "Terkunci",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$greeting, ${currentUser.fullName}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Text(
                        text = buildString {
                            append(teacherProfile.namaSekolah.ifBlank { currentUser.schoolName }.ifBlank { "Sekolah belum diisi" })
                            if (cleanNpsn.length == 8) append(" • NPSN $cleanNpsn")
                            if (currentUser.nip.isNotBlank() && currentUser.nip != "-") append(" • NIP ${currentUser.nip}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onOpenProfileSettings,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("principal_open_profile_button")
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Profil & Kop", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenAiAssistant,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("principal_open_ai_hero_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Asisten AI", color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Individual Summary Metrics
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SoftCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("principal_stat_docs"),
                    onClick = onOpenArchive,
                    contentPadding = 14.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = personalDocsCount.toString(),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = VioletPrimary
                        )
                        Text(
                            text = "Dokumen Pribadi",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                SoftCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("principal_stat_agenda"),
                    onClick = onOpenCalendar,
                    contentPadding = 14.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = personalCalendarCount.toString(),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = StatusSuccessFg
                        )
                        Text(
                            text = "Agenda & Kalender",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Quick Document Creation Shortcuts (SK & Surat Dinas)
        item {
            Text(
                text = "Aksi Cepat Administrasi",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp, start = 2.dp)
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PrincipalQuickActionTile(
                    icon = Icons.Rounded.Gavel,
                    title = "Buat SK",
                    subtitle = "SK Pembagian Tugas",
                    tint = VioletPrimary,
                    onClick = { onOpenFeatureGenerator(FeatureType.KS_SK_PEMBAGIAN_TUGAS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("principal_quick_sk")
                )
                PrincipalQuickActionTile(
                    icon = Icons.Rounded.MailOutline,
                    title = "Surat Dinas",
                    subtitle = "Surat Tugas / Resmi",
                    tint = StatusSuccessFg,
                    onClick = { onOpenFeatureGenerator(FeatureType.KS_SURAT_DINAS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("principal_quick_surat")
                )
            }
        }

        // Full Individual Management Menu Cards
        item {
            PrincipalMenuCard(
                icon = Icons.Rounded.AutoAwesome,
                title = "Asisten AI Kepala Sekolah",
                subtitle = "RKT/RKJM, KOSP, RKAS/BOS, Supervisi, SK, Surat Dinas, SOP Sekolah, EDS, Sarpras, GTK & MoU",
                badge = "18 Dokumen",
                tint = VioletPrimary,
                onClick = onOpenAiAssistant,
                modifier = Modifier.testTag("principal_menu_ai")
            )
        }

        item {
            PrincipalMenuCard(
                icon = Icons.Rounded.FolderOpen,
                title = "Arsip Dokumen Saya",
                subtitle = "Baca, ekspor PDF A4 & unduh Word (.docx) lengkap dengan Kop Sekolah",
                badge = "$personalDocsCount tersimpan",
                tint = MaterialTheme.colorScheme.secondary,
                onClick = onOpenArchive,
                modifier = Modifier.testTag("principal_menu_archive")
            )
        }

        item {
            PrincipalMenuCard(
                icon = Icons.Rounded.Image,
                title = "Kop Sekolah (Logo Kiri & Kanan)",
                subtitle = if (hasCustomKop) "Kop surat kustom aktif untuk SK, Surat Dinas & laporan" else "Atur nama dinas, alamat sekolah & logo kiri/kanan di Profil",
                badge = if (hasCustomKop) "Aktif" else "Atur",
                tint = if (hasCustomKop) StatusSuccessFg else MaterialTheme.colorScheme.primary,
                onClick = onOpenProfileSettings,
                modifier = Modifier.testTag("principal_menu_kop")
            )
        }

        item {
            PrincipalMenuCard(
                icon = Icons.Rounded.CalendarMonth,
                title = "Kalender & Agenda Pribadi",
                subtitle = "Kelola jadwal rapat, supervisi, dan agenda penting satuan pendidikan",
                badge = "$personalCalendarCount agenda",
                tint = MaterialTheme.colorScheme.tertiary,
                onClick = onOpenCalendar,
                modifier = Modifier.testTag("principal_menu_calendar")
            )
        }

        item {
            PrincipalMenuCard(
                icon = Icons.Rounded.Language,
                title = "Portofolio & Profil Pimpinan",
                subtitle = "Link kustom CV pimpinan, profil satuan pendidikan & kartu QR",
                badge = null,
                tint = MaterialTheme.colorScheme.primary,
                onClick = onOpenPortfolio,
                modifier = Modifier.testTag("principal_menu_portfolio")
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = StatusSuccessBg.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, StatusSuccessFg.copy(alpha = 0.22f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = StatusSuccessFg,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Mode Administrasi Individu: akun Kepala Sekolah kini berdiri sendiri dan tidak terhubung ke akun guru lain, sehingga seluruh dokumen, agenda, dan arsip fokus untuk kebutuhan pimpinan masing-masing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun PrincipalQuickActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    SoftCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = 14.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PrincipalMenuCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badge: String?,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    SoftCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!badge.isNullOrBlank()) {
                        Surface(
                            color = tint.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = tint,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
