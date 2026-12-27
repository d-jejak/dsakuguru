package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.JenjangHelper
import com.example.model.JenjangPendidikan
import com.example.model.RegistrationRoleType
import com.example.model.TeacherProfile
import com.example.model.UserAccount
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg

@Composable
fun RoleConfirmationBannerCard(
    onOpenConfirm: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = StatusWarningBg,
        border = BorderStroke(1.dp, StatusWarningFg.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("role_confirm_banner")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(StatusWarningFg.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = StatusWarningFg,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Konfirmasi Peran & Mata Pelajaran (1x)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = StatusWarningFg
                    )
                    Text(
                        text = "Anda diberi 1 kali kesempatan memastikan peran dan mata pelajaran. Setelah dikonfirmasi, data terkunci otomatis dan hanya Admin yang dapat mengubahnya.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Button(
                onClick = onOpenConfirm,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("role_confirm_banner_button")
            ) {
                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Konfirmasi & Kunci Sekarang", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoleConfirmationDialog(
    currentUser: UserAccount,
    teacherProfile: TeacherProfile,
    isSubmitting: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (RegistrationRoleType, List<String>) -> Unit
) {
    val effectiveJenjang = remember(currentUser.schoolName, teacherProfile.namaSekolah, teacherProfile.defaultJenjang) {
        JenjangHelper.resolveEffectiveJenjang(
            schoolName = currentUser.schoolName.ifBlank { teacherProfile.namaSekolah },
            storedJenjang = teacherProfile.defaultJenjang
        )
    }
    val initialRoleType = remember(currentUser.role, teacherProfile.teacherRoleType, teacherProfile.isGuruKelasSd) {
        teacherProfile.effectiveRoleType(currentUser.role)
    }
    var selectedRole by remember(currentUser.id) { mutableStateOf(initialRoleType) }
    var selectedSubjects by remember(currentUser.id, effectiveJenjang) {
        mutableStateOf<List<String>>(emptyList())
    }

    val allowedGuruKelas = remember(effectiveJenjang) {
        RegistrationRoleType.allowedSubjectsFor(RegistrationRoleType.GURU_KELAS, effectiveJenjang)
    }
    val allowedGuruMapel = remember(effectiveJenjang) {
        RegistrationRoleType.allowedSubjectsFor(RegistrationRoleType.GURU_MAPEL, effectiveJenjang)
    }
    val isValid = selectedRole != RegistrationRoleType.GURU_MAPEL || selectedSubjects.isNotEmpty()

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Konfirmasi Peran & Mapel (1x)",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StatusWarningBg,
                    border = BorderStroke(1.dp, StatusWarningFg.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Kesempatan 1 kali: setelah Anda menekan \"Konfirmasi & Kunci\", peran dan mata pelajaran otomatis terkunci oleh sistem. Perubahan selanjutnya hanya dapat dilakukan oleh Admin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Text(
                    text = "Sekolah: ${currentUser.schoolName.ifBlank { teacherProfile.namaSekolah }} (${effectiveJenjang.label})",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "Pilih Peran Anda:",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RegistrationRoleType.entries.forEach { opt ->
                        val label = when (opt) {
                            RegistrationRoleType.GURU_KELAS -> "Guru Kelas"
                            RegistrationRoleType.GURU_MAPEL -> "Guru Mata Pelajaran"
                            RegistrationRoleType.GURU_BK -> "Guru BK"
                            RegistrationRoleType.KEPALA_SEKOLAH -> "Kepala Sekolah"
                        }
                        FilterChip(
                            selected = selectedRole == opt,
                            onClick = {
                                if (!isSubmitting) {
                                    if (selectedRole != opt && opt == RegistrationRoleType.GURU_MAPEL) {
                                        selectedSubjects = emptyList()
                                    }
                                    selectedRole = opt
                                }
                            },
                            label = { Text(label) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("confirm_role_chip_${opt.code}")
                        )
                    }
                }

                when (selectedRole) {
                    RegistrationRoleType.GURU_MAPEL -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Pilih Mata Pelajaran (${effectiveJenjang.label}):",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    allowedGuruMapel.forEach { subj ->
                                        val checked = selectedSubjects.any { it.equals(subj, ignoreCase = true) }
                                        FilterChip(
                                            selected = checked,
                                            onClick = {
                                                if (!isSubmitting) {
                                                    selectedSubjects = if (checked) {
                                                        selectedSubjects.filterNot { it.equals(subj, ignoreCase = true) }
                                                    } else {
                                                        (selectedSubjects + subj).distinct()
                                                    }
                                                }
                                            },
                                            label = { Text(subj) },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("confirm_mapel_${subj.lowercase().replace(' ', '_')}")
                                        )
                                    }
                                }
                                if (selectedSubjects.isEmpty()) {
                                    Text(
                                        text = "Pilih minimal 1 mata pelajaran sebelum mengunci.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StatusErrorFg
                                    )
                                }
                            }
                        }
                    }

                    RegistrationRoleType.GURU_KELAS -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (effectiveJenjang == JenjangPendidikan.SD) {
                                        "Otomatis seluruh mata pelajaran kelas SD kecuali Pendidikan Agama & PJOK:"
                                    } else {
                                        "Otomatis seluruh mata pelajaran ${effectiveJenjang.label}:"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = allowedGuruKelas.joinToString(", "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    RegistrationRoleType.GURU_BK -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Layanan otomatis: ${RegistrationRoleType.SUBJECT_BK}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    RegistrationRoleType.KEPALA_SEKOLAH -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Fokus administrasi individu Kepala Sekolah (SK, Surat Dinas, perencanaan & arsip pribadi, tanpa terhubung ke guru lain).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalSubjects = when (selectedRole) {
                        RegistrationRoleType.GURU_KELAS -> allowedGuruKelas
                        RegistrationRoleType.GURU_MAPEL -> selectedSubjects
                        RegistrationRoleType.GURU_BK -> listOf(RegistrationRoleType.SUBJECT_BK)
                        RegistrationRoleType.KEPALA_SEKOLAH -> emptyList()
                    }
                    onConfirm(selectedRole, finalSubjects)
                },
                enabled = isValid && !isSubmitting,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_role_lock_submit")
            ) {
                Text(if (isSubmitting) "Mengunci..." else "Konfirmasi & Kunci", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSubmitting,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Nanti")
            }
        }
    )
}
