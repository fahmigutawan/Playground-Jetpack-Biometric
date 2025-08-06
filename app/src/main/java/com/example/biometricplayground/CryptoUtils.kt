package com.example.biometricplayground

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.IvParameterSpec

class CryptoUtils private constructor() {
    private val ks = KeyStore.getInstance("AndroidKeyStore").apply {
        load(null)
    }
    private val transformation = "AES/CBC/PKCS7Padding"
    private val String.toPreservedByteArray: ByteArray
        get() {
            return this.toByteArray(Charsets.ISO_8859_1)
        }
    private val ByteArray.toPreservedString: String
        get() {
            return String(this, Charsets.ISO_8859_1)
        }


    private fun generateKey(alias: String) {
        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        ).apply {
            init(
                KeyGenParameterSpec.Builder(
                    alias,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_CBC)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_PKCS7)
                    .setInvalidatedByBiometricEnrollment(true) //ini harus ada, jika pake biometric
                    .setUserAuthenticationRequired(true) //ini harus ada, jika pake biometric
                    .build()
            )
        }

        generator.generateKey()
    }

    private fun getOrGenerateKey(alias: String): SecretKey {
        if (!ks.containsAlias(alias)) {
            generateKey(alias)
        }

        val entry = ks.getEntry(alias, null) as KeyStore.SecretKeyEntry
        return entry.secretKey
    }

    private fun getDecryptionIv(cipherTextByteArray: ByteArray): ByteArray {
        val iv = ByteArray(16)
        System.arraycopy(cipherTextByteArray, 0, iv, 0, iv.size)
        return iv
    }

    private fun getDecryptionCipherArray(cipherTextByteArray: ByteArray): ByteArray {
        val cipherArr = ByteArray(cipherTextByteArray.size - 16)
        System.arraycopy(cipherTextByteArray, 16, cipherArr, 0, cipherArr.size)
        return cipherArr
    }

    fun getPreservedByteArray(cipherText: String) = cipherText.toByteArray(Charsets.ISO_8859_1)

    fun getEncryptionCipher(keystoreKey: String): Cipher {
        val cipher = Cipher.getInstance(transformation)
        cipher.init(Cipher.ENCRYPT_MODE, getOrGenerateKey(keystoreKey))
        return cipher
    }

    fun getDecryptionCipher(
        keystoreKey: String,
        cipherTextByteArray: ByteArray,
    ): Cipher {
        val cipher = Cipher.getInstance(transformation)
        val ivArray = getDecryptionIv(cipherTextByteArray)
        cipher.init(
            Cipher.DECRYPT_MODE,
            getOrGenerateKey(keystoreKey),
            IvParameterSpec(ivArray)
        )
        return cipher
    }

    fun encrypt(
        cipher: Cipher,
        text: String,
    ): String {
        val iv = cipher.iv
        val cipherText = cipher.doFinal(text.encodeToByteArray())
        val combined = ByteArray(iv.size + cipherText.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(cipherText, 0, combined, iv.size, cipherText.size)
        return combined.toPreservedString
    }

    fun decrypt(
        cipher: Cipher,
        cipherTextByteArray: ByteArray
    ): String {
        val cipherArray = getDecryptionCipherArray(cipherTextByteArray)
        return cipher.doFinal(cipherArray).toPreservedString
    }

    companion object Companion {
        private lateinit var instance: CryptoUtils
        fun getInstance(): CryptoUtils {
            if (!::instance.isInitialized) {
                instance = CryptoUtils()
            }

            return instance
        }
    }
}