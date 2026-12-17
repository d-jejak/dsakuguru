package com.example.util

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.math.BigInteger
import java.nio.charset.StandardCharsets
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.Signature
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class GeneratedSigningKeystore(
    val base64Content: String,
    val sha256Short: String
)

/**
 * Generates a private, on-device PKCS12 Android debug signing keystore
 * (alias: "androiddebugkey", password: "android") encoded as Base64
 * so the Admin can paste it once into GitHub Actions Secret `DEBUG_KEYSTORE_BASE64`.
 */
object SigningKeystoreGenerator {

    private const val KEY_ALIAS = "androiddebugkey"
    private const val STORE_PASS = "android"
    private const val VALIDITY_YEARS = 25

    // OID 1.2.840.113549.1.1.11 (sha256WithRSAEncryption)
    private val OID_SHA256_WITH_RSA = byteArrayOf(
        0x06, 0x09, 0x2A, 0x86.toByte(), 0x48, 0x86.toByte(), 0xF7.toByte(), 0x0D, 0x01, 0x01, 0x0B
    )

    // OID 2.5.4.3 (CN), 2.5.4.10 (O), 2.5.4.6 (C)
    private val OID_CN = byteArrayOf(0x06, 0x03, 0x55, 0x04, 0x03)
    private val OID_O = byteArrayOf(0x06, 0x03, 0x55, 0x04, 0x0A)
    private val OID_C = byteArrayOf(0x06, 0x03, 0x55, 0x04, 0x06)

    suspend fun generatePermanentDebugKeystore(): GeneratedSigningKeystore = withContext(Dispatchers.Default) {
        val rawBytes = generatePkcs12Bytes()
        val cert = extractCertFromPkcs12(rawBytes)
        val sha256Short = computeSha256Short(cert.encoded)
        val base64 = encodeBase64NoWrap(rawBytes)
        GeneratedSigningKeystore(
            base64Content = base64,
            sha256Short = sha256Short
        )
    }

    internal fun generatePkcs12Bytes(): ByteArray {
        val random = SecureRandom()
        val keyPairGen = KeyPairGenerator.getInstance("RSA")
        keyPairGen.initialize(2048, random)
        val keyPair = keyPairGen.generateKeyPair()

        val now = Date()
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            time = now
            add(Calendar.DAY_OF_YEAR, -1)
        }
        val notBefore = cal.time
        val notAfterCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            time = now
            add(Calendar.YEAR, VALIDITY_YEARS)
        }
        val notAfter = notAfterCal.time

        val serialBytes = ByteArray(8).also { random.nextBytes(it) }
        serialBytes[0] = ((serialBytes[0].toInt() and 0x7F) or 0x01).toByte()
        val serial = BigInteger(1, serialBytes)

        val sha256RsaAlgId = derSequence(OID_SHA256_WITH_RSA, byteArrayOf(0x05, 0x00))
        val dn = buildDistinguishedName(
            commonName = "Android Debug",
            organization = "DSakuGuru",
            country = "ID"
        )
        val validity = derSequence(encodeAsn1Time(notBefore), encodeAsn1Time(notAfter))
        val versionV3 = derExplicitTag(0xA0, derInteger(BigInteger.valueOf(2)))
        val spki = keyPair.public.encoded

        val tbsCert = derSequence(
            versionV3,
            derInteger(serial),
            sha256RsaAlgId,
            dn,
            validity,
            dn,
            spki
        )

        val signer = Signature.getInstance("SHA256withRSA")
        signer.initSign(keyPair.private, random)
        signer.update(tbsCert)
        val signatureBytes = signer.sign()

        val certDer = derSequence(
            tbsCert,
            sha256RsaAlgId,
            derBitString(signatureBytes)
        )

        val certFactory = CertificateFactory.getInstance("X.509")
        val x509 = certFactory.generateCertificate(ByteArrayInputStream(certDer)) as X509Certificate

        val keyStore = KeyStore.getInstance("PKCS12")
        val passwordChars = STORE_PASS.toCharArray()
        keyStore.load(null, null)
        keyStore.setKeyEntry(KEY_ALIAS, keyPair.private, passwordChars, arrayOf(x509))

        val out = ByteArrayOutputStream()
        keyStore.store(out, passwordChars)
        return out.toByteArray()
    }

    private fun extractCertFromPkcs12(pkcs12Bytes: ByteArray): X509Certificate {
        val ks = KeyStore.getInstance("PKCS12")
        ks.load(ByteArrayInputStream(pkcs12Bytes), STORE_PASS.toCharArray())
        return ks.getCertificate(KEY_ALIAS) as X509Certificate
    }

    private fun computeSha256Short(certBytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(certBytes)
        return digest.joinToString(":") { b -> String.format(Locale.US, "%02X", b) }.take(17)
    }

    private fun encodeBase64NoWrap(bytes: ByteArray): String {
        return runCatching {
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        }.getOrElse {
            java.util.Base64.getEncoder().encodeToString(bytes)
        }
    }

    private fun buildDistinguishedName(commonName: String, organization: String, country: String): ByteArray {
        val cnAttr = derSet(derSequence(OID_CN, derUtf8String(commonName)))
        val oAttr = derSet(derSequence(OID_O, derUtf8String(organization)))
        val cAttr = derSet(derSequence(OID_C, derPrintableString(country)))
        return derSequence(cnAttr, oAttr, cAttr)
    }

    private fun encodeAsn1Time(date: Date): ByteArray {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { time = date }
        val year = cal.get(Calendar.YEAR)
        return if (year in 1950..2049) {
            val fmt = SimpleDateFormat("yyMMddHHmmss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            derTagged(0x17, fmt.format(date).toByteArray(StandardCharsets.US_ASCII))
        } else {
            val fmt = SimpleDateFormat("yyyyMMddHHmmss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            derTagged(0x18, fmt.format(date).toByteArray(StandardCharsets.US_ASCII))
        }
    }

    private fun derInteger(value: BigInteger): ByteArray = derTagged(0x02, value.toByteArray())

    private fun derBitString(bytes: ByteArray): ByteArray {
        val content = ByteArray(bytes.size + 1)
        content[0] = 0x00 // 0 unused bits
        System.arraycopy(bytes, 0, content, 1, bytes.size)
        return derTagged(0x03, content)
    }

    private fun derUtf8String(value: String): ByteArray =
        derTagged(0x0C, value.toByteArray(StandardCharsets.UTF_8))

    private fun derPrintableString(value: String): ByteArray =
        derTagged(0x13, value.toByteArray(StandardCharsets.US_ASCII))

    private fun derSequence(vararg parts: ByteArray): ByteArray = derTagged(0x30, concat(*parts))

    private fun derSet(vararg parts: ByteArray): ByteArray = derTagged(0x31, concat(*parts))

    private fun derExplicitTag(tag: Int, content: ByteArray): ByteArray = derTagged(tag, content)

    private fun derTagged(tag: Int, content: ByteArray): ByteArray {
        val len = encodeDerLength(content.size)
        val out = ByteArray(1 + len.size + content.size)
        out[0] = tag.toByte()
        System.arraycopy(len, 0, out, 1, len.size)
        System.arraycopy(content, 0, out, 1 + len.size, content.size)
        return out
    }

    private fun encodeDerLength(length: Int): ByteArray {
        return when {
            length < 0x80 -> byteArrayOf(length.toByte())
            length <= 0xFF -> byteArrayOf(0x81.toByte(), length.toByte())
            length <= 0xFFFF -> byteArrayOf(
                0x82.toByte(),
                ((length shr 8) and 0xFF).toByte(),
                (length and 0xFF).toByte()
            )
            else -> byteArrayOf(
                0x83.toByte(),
                ((length shr 16) and 0xFF).toByte(),
                ((length shr 8) and 0xFF).toByte(),
                (length and 0xFF).toByte()
            )
        }
    }

    private fun concat(vararg parts: ByteArray): ByteArray {
        val total = parts.sumOf { it.size }
        val result = ByteArray(total)
        var offset = 0
        for (p in parts) {
            System.arraycopy(p, 0, result, offset, p.size)
            offset += p.size
        }
        return result
    }
}
