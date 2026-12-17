package com.example.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.security.KeyStore
import java.security.cert.X509Certificate

class SigningKeystoreGeneratorTest {

    @Test
    fun generatedPkcs12_isReadableByKeyStoreAndKeytool() {
        val pkcs12 = SigningKeystoreGenerator.generatePkcs12Bytes()
        assertTrue("Keystore should be non-empty", pkcs12.size > 1000)

        val ks = KeyStore.getInstance("PKCS12")
        ks.load(ByteArrayInputStream(pkcs12), "android".toCharArray())
        assertTrue("Alias androiddebugkey must exist", ks.containsAlias("androiddebugkey"))

        val cert = ks.getCertificate("androiddebugkey") as X509Certificate
        cert.verify(cert.publicKey)
        assertTrue(cert.subjectX500Principal.name.contains("CN=Android Debug"))

        // Verify exact same command used in .github/workflows/build-apk.yml
        val tempFile = File.createTempFile("dsaku_test_ks_", ".keystore")
        try {
            tempFile.writeBytes(pkcs12)
            val proc = ProcessBuilder(
                "keytool", "-list", "-v",
                "-keystore", tempFile.absolutePath,
                "-storepass", "android",
                "-alias", "androiddebugkey"
            ).redirectErrorStream(true).start()
            val output = proc.inputStream.bufferedReader().readText()
            val exitCode = proc.waitFor()
            assertEquals("keytool must accept generated keystore: $output", 0, exitCode)
            assertTrue("keytool output must contain SHA256: $output", output.contains("SHA256:"))
        } finally {
            tempFile.delete()
        }
    }
}
