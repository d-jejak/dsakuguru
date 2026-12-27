package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.UpgradePackage
import com.example.model.UpgradePaymentConfig
import com.example.model.UpgradePaymentRequest
import com.example.model.UpgradeRequestStatus
import com.example.model.UserAccount
import com.example.model.formatRupiah
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
import com.example.ui.theme.VioletPrimary
import com.example.util.UpgradePaymentRepository
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Admin panel section for configuring BRI bank account / QRIS image and approving teacher upgrade requests.
 */
@Composable
fun AdminUpgradeManagementCard(
    currentUser: UserAccount,
    onApproveQuota: (userId: String, dailyLimit: Int?) -> Unit,
    onNotify: (String) -> Unit,
    onPendingCountChange: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dateFmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale.forLanguageTag("id-ID")) }

    var isLoading by remember { mutableStateOf(true) }
    var isSavingCfg by remember { mutableStateOf(false) }
    var bankName by remember { mutableStateOf("BRI") }
    var accountNumber by remember { mutableStateOf("") }
    var accountHolder by remember { mutableStateOf("") }
    var adminWhatsapp by remember { mutableStateOf("") }
    var paymentNote by remember { mutableStateOf("Sertakan nominal persis (termasuk 3 digit kode unik) agar verifikasi Admin lebih cepat.") }
    var memberGroupUrl by remember { mutableStateOf(UpgradePaymentConfig.DEFAULT_MEMBER_GROUP_URL) }
    var qrisImageBase64 by remember { mutableStateOf("") }
    var editablePackages by remember { mutableStateOf(UpgradePackage.defaults) }
    var requests by remember { mutableStateOf<List<UpgradePaymentRequest>>(emptyList()) }
    var workingRequestId by remember { mutableStateOf<String?>(null) }

    fun refreshAll() {
        scope.launch {
            isLoading = true
            val cfg = UpgradePaymentRepository.loadConfig(context)
            bankName = cfg.bankName
            accountNumber = cfg.accountNumber
            accountHolder = cfg.accountHolder
            adminWhatsapp = cfg.adminWhatsapp
            paymentNote = cfg.note
            memberGroupUrl = cfg.effectiveMemberGroupUrl
            qrisImageBase64 = cfg.qrisImageBase64
            editablePackages = cfg.packages.ifEmpty { UpgradePackage.defaults }
            val list = UpgradePaymentRepository.loadAllRequestsForAdmin(context)
            requests = list
            onPendingCountChange(list.count { it.status == UpgradeRequestStatus.PENDING })
            isLoading = false
        }
    }

    LaunchedEffect(Unit) { refreshAll() }

    val qrisPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = UpgradePaymentRepository.encodeQrisUriToBase64(context, uri)
            if (encoded != null) {
                qrisImageBase64 = encoded
                onNotify("Gambar QRIS siap. Tekan 'Simpan Pengaturan' agar tersinkron ke semua guru.")
            } else {
                onNotify("Gagal membaca gambar QRIS yang dipilih.")
            }
        }
    }

    val qrisBitmap = remember(qrisImageBase64) {
        UpgradePaymentRepository.decodeBase64Bitmap(qrisImageBase64)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // BRI & QRIS Configuration Card
        SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = VioletPrimary)
                        Column {
                            Text(
                                text = "Pengaturan Transfer BRI & QRIS",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            Text(
                                text = "Ditampilkan kepada guru saat mengajukan upgrade kuota AI",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    SoftIconCircleButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Muat ulang data upgrade",
                        onClick = { refreshAll() }
                    )
                }

                OutlinedTextField(
                    value = bankName,
                    onValueChange = { bankName = it },
                    label = { Text("Nama Bank") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = accountNumber,
                    onValueChange = { accountNumber = it.filter { ch -> ch in '0'..'9' || ch == ' ' || ch == '-' }.take(32) },
                    label = { Text("Nomor Rekening BRI") },
                    placeholder = { Text("cth: 1234 0100 5678 509") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_bri_number_input")
                )
                OutlinedTextField(
                    value = accountHolder,
                    onValueChange = { accountHolder = it },
                    label = { Text("Nama Pemilik Rekening") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_bri_holder_input")
                )
                OutlinedTextField(
                    value = adminWhatsapp,
                    onValueChange = { adminWhatsapp = it.filter { ch -> ch in '0'..'9' }.take(15) },
                    label = { Text("WhatsApp Konfirmasi Admin") },
                    placeholder = { Text("cth: 081234567890") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_bri_wa_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (qrisBitmap != null) {
                        Image(
                            bitmap = qrisBitmap.asImageBitmap(),
                            contentDescription = "Preview QRIS",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White)
                                .padding(4.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(
                            onClick = {
                                qrisPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("admin_pick_qris_button")
                        ) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (qrisBitmap != null) "Ganti Gambar QRIS" else "Unggah Gambar QRIS")
                        }
                        if (qrisBitmap != null) {
                            TextButton(
                                onClick = { qrisImageBase64 = "" },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = StatusErrorFg, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Hapus QRIS", color = StatusErrorFg)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = paymentNote,
                    onValueChange = { paymentNote = it },
                    label = { Text("Catatan Pembayaran") },
                    singleLine = false,
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = memberGroupUrl,
                    onValueChange = { memberGroupUrl = it },
                    label = { Text("Link Grup WA Khusus Member (Muncul Setelah Disetujui)") },
                    placeholder = { Text(UpgradePaymentConfig.DEFAULT_MEMBER_GROUP_URL) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_member_group_url_input")
                )

                // Editable Upgrade Packages & Prices
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Edit Harga & Kuota Paket Upgrade",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                    )
                    Text(
                        text = "Isi kuota -1 untuk Tanpa Batas. Perubahan harga langsung berlaku untuk seluruh guru.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    editablePackages.forEachIndexed { idx, pkg ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Paket ${idx + 1} (${pkg.id})",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = VioletPrimary
                                    )
                                    Text(
                                        text = formatRupiah(pkg.priceRupiah),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                                OutlinedTextField(
                                    value = pkg.name,
                                    onValueChange = { updated ->
                                        editablePackages = editablePackages.toMutableList().apply {
                                            this[idx] = pkg.copy(name = updated.take(40))
                                        }
                                    },
                                    label = { Text("Nama Paket") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = if (pkg.priceRupiah == 0) "" else pkg.priceRupiah.toString(),
                                        onValueChange = { raw ->
                                            val digits = raw.filter { it in '0'..'9' }.take(9)
                                            editablePackages = editablePackages.toMutableList().apply {
                                                this[idx] = pkg.copy(priceRupiah = digits.toIntOrNull() ?: 0)
                                            }
                                        },
                                        label = { Text("Harga (Rp)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("admin_pkg_price_${pkg.id.lowercase()}")
                                    )
                                    OutlinedTextField(
                                        value = pkg.dailyLimit.toString(),
                                        onValueChange = { raw ->
                                            val cleaned = raw.filter { it in '0'..'9' || it == '-' }.take(4)
                                            val parsed = cleaned.toIntOrNull()
                                            if (parsed != null || cleaned.isEmpty() || cleaned == "-") {
                                                editablePackages = editablePackages.toMutableList().apply {
                                                    this[idx] = pkg.copy(dailyLimit = parsed ?: if (cleaned == "-") -1 else 0)
                                                }
                                            }
                                        },
                                        label = { Text("Kuota/Hari") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(0.75f)
                                    )
                                }
                                OutlinedTextField(
                                    value = pkg.durationLabel,
                                    onValueChange = { updated ->
                                        editablePackages = editablePackages.toMutableList().apply {
                                            this[idx] = pkg.copy(durationLabel = updated.take(24))
                                        }
                                    },
                                    label = { Text("Durasi (cth: 30 Hari / 1 Semester)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        scope.launch {
                            isSavingCfg = true
                            val sanitizedPackages = editablePackages.map { p ->
                                p.copy(
                                    name = p.name.trim().ifBlank { "Paket Upgrade" },
                                    dailyLimit = when {
                                        p.dailyLimit == -1 -> -1
                                        p.dailyLimit < 1 -> 5
                                        else -> p.dailyLimit
                                    },
                                    priceRupiah = p.priceRupiah.coerceAtLeast(1_000),
                                    durationLabel = p.durationLabel.trim().ifBlank { "30 Hari" }
                                )
                            }
                            editablePackages = sanitizedPackages
                            val res = UpgradePaymentRepository.saveConfigByAdmin(
                                context = context,
                                actor = currentUser,
                                config = UpgradePaymentConfig(
                                    bankName = bankName,
                                    accountNumber = accountNumber,
                                    accountHolder = accountHolder,
                                    adminWhatsapp = adminWhatsapp,
                                    qrisImageBase64 = qrisImageBase64,
                                    memberGroupUrl = memberGroupUrl,
                                    note = paymentNote,
                                    packages = sanitizedPackages
                                )
                            )
                            isSavingCfg = false
                            res.onSuccess {
                                onNotify("Pengaturan BRI, QRIS & harga paket tersimpan ke semua guru.")
                            }.onFailure { err ->
                                onNotify(err.message ?: "Gagal menyimpan pengaturan pembayaran.")
                            }
                        }
                    },
                    enabled = !isSavingCfg,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("admin_save_payment_cfg_button")
                ) {
                    if (isSavingCfg) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                    } else {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Simpan Pengaturan & Harga Paket", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Pending & History Upgrade Requests
        SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pengajuan Upgrade Kuota (${requests.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                } else if (requests.isEmpty()) {
                    Text(
                        text = "Belum ada pengajuan upgrade dari guru.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    requests.forEach { req ->
                        val (badgeBg, badgeFg) = when (req.status) {
                            UpgradeRequestStatus.PENDING -> StatusWarningBg to StatusWarningFg
                            UpgradeRequestStatus.APPROVED -> StatusSuccessBg to StatusSuccessFg
                            UpgradeRequestStatus.REJECTED -> StatusErrorBg to StatusErrorFg
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = req.userName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                                        )
                                        Text(
                                            text = "${req.userEmail} • ${dateFmt.format(Date(req.createdAtMs))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(color = badgeBg, shape = RoundedCornerShape(50)) {
                                        Text(
                                            text = req.status.label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = badgeFg,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${req.packageName} (${req.quotaLabel}) • ${req.formattedTotal} via ${req.method.label}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = VioletPrimary
                                )
                                if (req.senderName.isNotBlank() || req.note.isNotBlank()) {
                                    Text(
                                        text = buildString {
                                            if (req.senderName.isNotBlank()) append("Pengirim: ${req.senderName}")
                                            if (req.note.isNotBlank()) {
                                                if (isNotEmpty()) append(" • ")
                                                append("Catatan: ${req.note}")
                                            }
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (req.status == UpgradeRequestStatus.PENDING) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                scope.launch {
                                                    workingRequestId = req.id
                                                    val res = UpgradePaymentRepository.reviewRequestByAdmin(
                                                        context = context,
                                                        actor = currentUser,
                                                        request = req,
                                                        newStatus = UpgradeRequestStatus.APPROVED
                                                    )
                                                    workingRequestId = null
                                                    res.onSuccess { updated ->
                                                        onApproveQuota(updated.userId, updated.dailyLimit)
                                                        requests = requests.map { if (it.userId == updated.userId) updated else it }
                                                        onPendingCountChange(requests.count { it.status == UpgradeRequestStatus.PENDING })
                                                        onNotify("Disetujui! Kuota ${updated.userName} otomatis dinaikkan ke ${updated.quotaLabel}.")
                                                    }.onFailure { err ->
                                                        onNotify(err.message ?: "Gagal menyetujui pengajuan.")
                                                    }
                                                }
                                            },
                                            enabled = workingRequestId == null,
                                            colors = ButtonDefaults.buttonColors(containerColor = StatusSuccessFg),
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("admin_upgrade_approve_${req.userId}")
                                        ) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Setujui & Aktifkan", fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                scope.launch {
                                                    workingRequestId = req.id
                                                    val res = UpgradePaymentRepository.reviewRequestByAdmin(
                                                        context = context,
                                                        actor = currentUser,
                                                        request = req,
                                                        newStatus = UpgradeRequestStatus.REJECTED
                                                    )
                                                    workingRequestId = null
                                                    res.onSuccess { updated ->
                                                        requests = requests.map { if (it.userId == updated.userId) updated else it }
                                                        onPendingCountChange(requests.count { it.status == UpgradeRequestStatus.PENDING })
                                                        onNotify("Pengajuan upgrade ${updated.userName} ditolak.")
                                                    }.onFailure { err ->
                                                        onNotify(err.message ?: "Gagal menolak pengajuan.")
                                                    }
                                                }
                                            },
                                            enabled = workingRequestId == null,
                                            border = BorderStroke(1.dp, StatusErrorFg.copy(alpha = 0.5f)),
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("admin_upgrade_reject_${req.userId}")
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Tolak", tint = StatusErrorFg, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
