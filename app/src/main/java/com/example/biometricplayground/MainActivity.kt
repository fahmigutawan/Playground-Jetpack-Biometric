package com.example.biometricplayground

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import com.example.biometricplayground.components.GetterSheet
import com.example.biometricplayground.components.SaverSheet
import com.example.biometricplayground.ui.theme.BiometricPlaygroundTheme

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val showSaverSheet = remember { mutableStateOf(false) }
            val message = remember { mutableStateOf("") }
            val cryptoUtils = CryptoUtils.getInstance()
            val sharedPrefUtils = SharedPrefUtils.getInstance(this)
            val sharedPreferencesKey = "SECRET_MSG" //ini adalah contoh
            val keystoreAlias = "SECRET_MSG_KEYSTORE" //ini adalah contoh

            if (showSaverSheet.value) {
                SaverSheet(
                    onDismissRequest = {
                        showSaverSheet.value = false
                    },
                    onSaveClick = { value ->
                        BiometricUtils.authenticate(
                            context = this,
                            cipher = cryptoUtils.getEncryptionCipher(keystoreAlias),
                            onSuccess = { result ->
                                result.cryptoObject?.cipher?.let { cipher ->
                                    val encryptedMessage = cryptoUtils.encrypt(
                                        cipher = cipher,
                                        text = value
                                    )

                                    sharedPrefUtils.save(
                                        key = sharedPreferencesKey,
                                        value = encryptedMessage
                                    )
                                }

                                showSaverSheet.value = false
                            },
                            onFailed = { e ->
                                //TODO
                            }
                        )
                    }
                )
            }

            if (message.value.isNotEmpty()) {
                GetterSheet(
                    value = message.value,
                    onDismissRequest = {
                        message.value = ""
                    }
                )
            }

            BiometricPlaygroundTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Button(
                            onClick = {
                                showSaverSheet.value = true
                            }
                        ) {
                            Text(text = "Save Message")
                        }

                        Button(
                            onClick = {
                                val secretMessage = sharedPrefUtils.get(sharedPreferencesKey)

                                if (secretMessage.isNotEmpty()) {
                                    BiometricUtils.authenticate(
                                        context = this@MainActivity,
                                        cipher = cryptoUtils.getDecryptionCipher(
                                            keystoreKey = keystoreAlias,
                                            cipherTextByteArray = cryptoUtils.getPreservedByteArray(
                                                secretMessage
                                            )
                                        ),
                                        onSuccess = { result ->
                                            result.cryptoObject?.cipher?.let { cipher ->
                                                val decryptedMessage = cryptoUtils.decrypt(
                                                    cipher = cipher,
                                                    cipherTextByteArray = cryptoUtils.getPreservedByteArray(
                                                        secretMessage
                                                    )
                                                )

                                                message.value = decryptedMessage
                                            }
                                        },
                                        onFailed = { e ->
                                            //TODO
                                        }
                                    )
                                }
                            }
                        ) {
                            Text(text = "Get Message")
                        }
                    }
                }
            }
        }
    }
}