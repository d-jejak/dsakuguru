package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Diversity3
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Signpost
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FeatureType
import com.example.model.JenjangPendidikan
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GradAtpEnd
import com.example.ui.theme.GradAtpStart
import com.example.ui.theme.GradBahanEnd
import com.example.ui.theme.GradBahanStart
import com.example.ui.theme.GradCpEnd
import com.example.ui.theme.GradCpStart
import com.example.ui.theme.GradHeroEnd
import com.example.ui.theme.GradHeroMid
import com.example.ui.theme.GradHeroStart
import com.example.ui.theme.GradP5End
import com.example.ui.theme.GradP5Start
import com.example.ui.theme.GradRaporEnd
import com.example.ui.theme.GradRaporStart
import com.example.ui.theme.GradRemedialEnd
import com.example.ui.theme.GradRemedialStart
import com.example.ui.theme.GradRubrikEnd
import com.example.ui.theme.GradRubrikStart
import com.example.ui.theme.GradTpEnd
import com.example.ui.theme.GradTpStart
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletGlow
import com.example.ui.theme.VioletPrimary

import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HomeWork
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.SupportAgent

fun featureIcon(type: FeatureType): ImageVector = when (type) {
    FeatureType.PAKET_LENGKAP -> Icons.Rounded.AutoAwesome
    FeatureType.CP -> Icons.Rounded.Flag
    FeatureType.TP -> Icons.Rounded.TrackChanges
    FeatureType.ATP -> Icons.Rounded.Signpost
    FeatureType.CP_TP_ATP -> Icons.Rounded.Signpost
    FeatureType.PROTA -> Icons.Rounded.CalendarMonth
    FeatureType.PROSEM -> Icons.Rounded.EventAvailable
    FeatureType.KKTP -> Icons.Rounded.Checklist
    FeatureType.SILABUS -> Icons.Rounded.MenuBook
    FeatureType.LKPD -> Icons.Rounded.Diamond
    FeatureType.RPP -> Icons.Rounded.Description
    FeatureType.SOAL -> Icons.Rounded.SmartToy
    FeatureType.MODUL_AJAR -> Icons.Rounded.AutoStories
    FeatureType.MODUL_P5 -> Icons.Rounded.Diversity3
    FeatureType.BAHAN_AJAR -> Icons.Rounded.LibraryBooks
    FeatureType.RUBRIK_ASESMEN -> Icons.AutoMirrored.Rounded.FactCheck
    FeatureType.REMEDIAL_PENGAYAAN -> Icons.AutoMirrored.Rounded.TrendingUp
    FeatureType.DESKRIPSI_RAPOR -> Icons.Rounded.WorkspacePremium
    // Guru BK
    FeatureType.BK_RPL_KLASIKAL -> Icons.Rounded.Groups
    FeatureType.BK_KONSELING_INDIVIDU -> Icons.Rounded.Psychology
    FeatureType.BK_KONSELING_KELOMPOK -> Icons.Rounded.Diversity3
    FeatureType.BK_PROTA_PROSEM -> Icons.Rounded.CalendarMonth
    FeatureType.BK_AKPD_ASESMEN -> Icons.Rounded.Quiz
    FeatureType.BK_LAPORAN_LAYANAN -> Icons.AutoMirrored.Rounded.FactCheck
    FeatureType.BK_HOME_VISIT -> Icons.Rounded.HomeWork
    FeatureType.BK_MATERI_LAYANAN -> Icons.Rounded.AutoStories
    FeatureType.BK_CATATAN_ANEKDOT -> Icons.Rounded.SupportAgent
    FeatureType.BK_PEMINATAN_KARIER -> Icons.Rounded.Explore
    FeatureType.BK_BIMBINGAN_KELOMPOK -> Icons.Rounded.Groups
    FeatureType.BK_LKPD_ICE_BREAKING -> Icons.Rounded.Extension
    FeatureType.BK_JURNAL_AGENDA -> Icons.Rounded.EditNote
    FeatureType.BK_ADMINISTRASI_SURAT -> Icons.Rounded.MailOutline
    FeatureType.BK_EVALUASI_UCA -> Icons.Rounded.AssignmentTurnedIn
    FeatureType.BK_SOP -> Icons.Rounded.Policy
    // Kepala Sekolah
    FeatureType.KS_RKT_RKJM -> Icons.Rounded.Flag
    FeatureType.KS_SUPERVISI_AKADEMIK -> Icons.Rounded.RateReview
    FeatureType.KS_SK_PEMBAGIAN_TUGAS -> Icons.Rounded.Gavel
    FeatureType.KS_SURAT_DINAS -> Icons.Rounded.MailOutline
    FeatureType.KS_NOTULEN_RAPAT -> Icons.Rounded.Description
    FeatureType.KS_EVALUASI_PKG -> Icons.Rounded.AssignmentTurnedIn
    FeatureType.KS_KOSP -> Icons.Rounded.MenuBook
    FeatureType.KS_PROPOSAL_LPJ -> Icons.Rounded.Badge
    FeatureType.KS_PIDATO_SAMBUTAN -> Icons.Rounded.Campaign
    FeatureType.KS_RKAS_BOS -> Icons.Rounded.AccountBalanceWallet
    FeatureType.KS_SUPERVISI_TENDIK -> Icons.AutoMirrored.Rounded.FactCheck
    FeatureType.KS_SOP_SEKOLAH -> Icons.Rounded.Policy
    FeatureType.KS_PERATURAN_SEKOLAH -> Icons.Rounded.Shield
    FeatureType.KS_AKREDITASI_EDS -> Icons.Rounded.WorkspacePremium
    FeatureType.KS_KALENDER_AGENDA -> Icons.Rounded.CalendarMonth
    FeatureType.KS_SARPRAS_ASET -> Icons.Rounded.Inventory2
    FeatureType.KS_KEPEGAWAIAN_GTK -> Icons.Rounded.Groups
    FeatureType.KS_MOU_KEMITRAAN -> Icons.Rounded.Handshake
}

/**
 * Signature Purple Bento Hero Card supporting SD, SMP & SMA dynamically.
 */
@Composable
fun OneClickHeroCard(
    jenjang: JenjangPendidikan,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(24.dp)
    val gradient = Brush.linearGradient(
        colors = listOf(GradHeroStart, GradHeroMid, GradHeroEnd),
        start = Offset(0f, 0f),
        end = Offset(700f, 550f)
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = shape,
                ambientColor = VioletGlow.copy(alpha = 0.45f),
                spotColor = VioletGlow.copy(alpha = 0.55f)
            )
            .clip(shape)
            .background(gradient)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("hero_one_click_bundle_card")
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    color = Color.White.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "PAKET 1-KLIK ${jenjang.code}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "RPP, Silabus & Bahan Ajar",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "${jenjang.faseSummary} • 3 perangkat lengkap sekaligus.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(50)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Mulai Sekarang",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = VioletPrimary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = VioletPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            SoftRingProgress(
                progress = 0.82f,
                centerTitle = "1-KLIK",
                centerSubtitle = jenjang.code,
                size = 90.dp,
                ringColor = Color.White,
                trackColor = Color.White.copy(alpha = 0.24f),
                titleColor = Color.White,
                subtitleColor = Color.White.copy(alpha = 0.85f)
            )
        }
    }
}

/**
 * Signature 3-circle quick action strip inside a plush SoftCard.
 */
@Composable
fun QuickThreeCirclesCard(
    jenjang: JenjangPendidikan,
    onSelectFeature: (FeatureType) -> Unit,
    modifier: Modifier = Modifier
) {
    val quickItems = listOf(
        Triple(FeatureType.RPP, "RPP", "Otomatis"),
        Triple(FeatureType.SILABUS, "Silabus", "ATP Plus"),
        Triple(FeatureType.MODUL_AJAR, "Bahan Ajar", "Interaktif")
    )

    SoftCard(modifier = modifier.fillMaxWidth(), contentPadding = 18.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Akses Cepat ${jenjang.code}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Kurikulum 2026",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            quickItems.forEach { (type, title, caption) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(role = Role.Button) { onSelectFeature(type) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("quick_circle_${type.code.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .shadow(
                                elevation = 8.dp,
                                shape = CircleShape,
                                ambientColor = VioletGlow.copy(alpha = 0.4f),
                                spotColor = VioletGlow.copy(alpha = 0.5f)
                            )
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(VioletPrimary, VioletBright))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = featureIcon(type),
                            contentDescription = title,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Neumorphism & Claymorphism Bento card for each of the 9 AI Generators.
 */
@Composable
fun SoftFeatureBentoCard(
    feature: FeatureType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (orbStart, orbEnd) = when (feature) {
        FeatureType.CP -> GradCpStart to GradCpEnd
        FeatureType.TP -> GradTpStart to GradTpEnd
        FeatureType.ATP -> GradAtpStart to GradAtpEnd
        FeatureType.CP_TP_ATP -> Color(0xFF7C3AED) to Color(0xFFA855F7)
        FeatureType.PROTA -> Color(0xFF4F46E5) to Color(0xFF6366F1)
        FeatureType.PROSEM -> Color(0xFFF59E0B) to Color(0xFFFBBF24)
        FeatureType.KKTP -> Color(0xFFEA580C) to Color(0xFFFB923C)
        FeatureType.SILABUS -> Color(0xFF0D9488) to Color(0xFF2DD4BF)
        FeatureType.LKPD -> Color(0xFF0284C7) to Color(0xFF38BDF8)
        FeatureType.RPP -> Color(0xFF9333EA) to Color(0xFFC084FC)
        FeatureType.SOAL -> Color(0xFFE11D48) to Color(0xFFFB7185)
        FeatureType.MODUL_AJAR -> Color(0xFF059669) to Color(0xFF34D399)
        FeatureType.MODUL_P5 -> GradP5Start to GradP5End
        FeatureType.BAHAN_AJAR -> GradBahanStart to GradBahanEnd
        FeatureType.RUBRIK_ASESMEN -> GradRubrikStart to GradRubrikEnd
        FeatureType.REMEDIAL_PENGAYAAN -> GradRemedialStart to GradRemedialEnd
        FeatureType.DESKRIPSI_RAPOR -> GradRaporStart to GradRaporEnd
        FeatureType.PAKET_LENGKAP -> VioletPrimary to VioletBright
        else -> feature.gradientStart to feature.gradientEnd
    }
    val darkTheme = MaterialTheme.colorScheme.background.red < 0.25f

    SoftCard(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 88.dp)
            .testTag("feature_card_${feature.code.lowercase()}"),
        cornerRadius = 16.dp,
        onClick = onClick,
        contentPadding = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .claymorphicGlow(
                        cornerRadius = 12.dp,
                        glowColor = orbStart,
                        darkTheme = darkTheme,
                        blurRadius = 6.dp,
                        offsetY = 2.dp
                    )
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(orbEnd, orbStart)))
                    .clayInnerBevel(
                        cornerRadius = 12.dp,
                        darkTheme = false,
                        strokeWidth = 1.dp,
                        brightAlpha = 0.55f,
                        shadeAlpha = 0.25f
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = featureIcon(feature),
                    contentDescription = feature.shortLabel,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }

            Spacer(modifier = Modifier.height(7.dp))

            Text(
                text = feature.shortLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    lineHeight = 13.5.sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
