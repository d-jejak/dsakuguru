package com.example.model

import java.text.NumberFormat
import java.util.Locale

enum class UpgradePaymentMethod(val code: String, val label: String) {
    BRI("BRI", "Transfer BRI / BRImo"),
    QRIS("QRIS", "Scan QRIS");

    companion object {
        fun fromCode(code: String?): UpgradePaymentMethod =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: BRI
    }
}

enum class UpgradeRequestStatus(val code: String, val label: String) {
    PENDING("PENDING", "Menunggu Konfirmasi"),
    APPROVED("APPROVED", "Disetujui"),
    REJECTED("REJECTED", "Ditolak");

    companion object {
        fun fromCode(code: String?): UpgradeRequestStatus =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: PENDING
    }
}

data class UpgradePackage(
    val id: String,
    val name: String,
    val dailyLimit: Int, // -1 = unlimited
    val priceRupiah: Int,
    val durationLabel: String = "30 Hari",
    val description: String = ""
) {
    val isUnlimited: Boolean get() = dailyLimit == -1
    val quotaLabel: String get() = if (isUnlimited) "Tanpa Batas / hari" else "$dailyLimit dokumen / hari"
    val formattedPrice: String get() = formatRupiah(priceRupiah)

    companion object {
        val defaults: List<UpgradePackage> = listOf(
            UpgradePackage(
                id = "HEMAT_5",
                name = "Paket Hemat",
                dailyLimit = 5,
                priceRupiah = 15_000,
                durationLabel = "30 Hari",
                description = "Cocok untuk kebutuhan harian normal guru."
            ),
            UpgradePackage(
                id = "PRO_15",
                name = "Paket Pro",
                dailyLimit = 15,
                priceRupiah = 25_000,
                durationLabel = "30 Hari",
                description = "Lega untuk wali kelas, mapel, ujian & rapor."
            ),
            UpgradePackage(
                id = "FAIR_30",
                name = "Paket Tanpa Batas (Fair Use)",
                dailyLimit = 30,
                priceRupiah = 49_000,
                durationLabel = "30 Hari",
                description = "Kuota tinggi 30 dok/hari (fair use) untuk pemakaian intensif."
            )
        )
    }
}

data class UpgradePaymentConfig(
    val bankName: String = "BRI",
    val accountNumber: String = "",
    val accountHolder: String = "",
    val adminWhatsapp: String = "",
    val qrisImageBase64: String = "",
    val memberGroupUrl: String = DEFAULT_MEMBER_GROUP_URL,
    val note: String = "Sertakan nominal persis (termasuk 3 digit kode unik) agar verifikasi Admin lebih cepat.",
    val packages: List<UpgradePackage> = UpgradePackage.defaults,
    val updatedBy: String = "",
    val updatedAtMs: Long = 0L
) {
    val isBriConfigured: Boolean get() = accountNumber.isNotBlank() && accountHolder.isNotBlank()
    val isQrisConfigured: Boolean get() = qrisImageBase64.isNotBlank()
    val isAnyMethodConfigured: Boolean get() = isBriConfigured || isQrisConfigured
    val effectiveMemberGroupUrl: String get() = memberGroupUrl.trim().ifBlank { DEFAULT_MEMBER_GROUP_URL }

    companion object {
        const val DEFAULT_MEMBER_GROUP_URL = "https://chat.whatsapp.com/CGGzg6OoQZnLnBgmOkmFo9"
    }
}

data class UpgradePaymentRequest(
    val id: String,
    val userId: String,
    val userName: String,
    val userEmail: String,
    val schoolName: String,
    val packageId: String,
    val packageName: String,
    val dailyLimit: Int,
    val basePriceRupiah: Int,
    val uniqueCode: Int,
    val totalAmountRupiah: Int,
    val method: UpgradePaymentMethod = UpgradePaymentMethod.BRI,
    val senderName: String = "",
    val note: String = "",
    val status: UpgradeRequestStatus = UpgradeRequestStatus.PENDING,
    val createdAtMs: Long = System.currentTimeMillis(),
    val reviewedBy: String = "",
    val reviewedAtMs: Long = 0L
) {
    val formattedTotal: String get() = formatRupiah(totalAmountRupiah)
    val quotaLabel: String get() = if (dailyLimit == -1) "Tanpa Batas / hari" else "$dailyLimit dokumen / hari"
}

fun formatRupiah(amount: Int): String {
    val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"))
    return "Rp ${nf.format(amount)}"
}

fun computeUpgradeUniqueCode(userId: String, timestampMs: Long): Int {
    val seed = ((userId.hashCode().toLong() and 0x7FFFFFFFL) + (timestampMs / 1000L)) % 900L
    return (100L + seed).toInt()
}
