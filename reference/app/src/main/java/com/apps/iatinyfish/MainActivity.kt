package com.apps.iatinyfish

import android.os.Bundle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.apps.iatinyfish.data.remote.TinyPriceApiFactory
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.apps.iatinyfish.ui.deals.DealsApp
import com.apps.iatinyfish.ui.deals.DealsViewModel
import com.apps.iatinyfish.ui.theme.IATinyFishTheme

class MainActivity : ComponentActivity() {
    private val viewModel: DealsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.state.collectAsState()
            IATinyFishTheme {
                var unlocked by remember { mutableStateOf(!BuildConfig.USE_CLOUD || TinyPriceApiFactory.labToken != null) }
                if (unlocked) {
                    DealsApp(state = state, onEvent = viewModel::onEvent)
                } else {
                    var code by remember { mutableStateOf("") }
                    AlertDialog(
                        onDismissRequest = { finish() },
                        title = { Text("Acceso al laboratorio en la nube") },
                        text = {
                            OutlinedTextField(
                                value = code,
                                onValueChange = { code = it.trim() },
                                label = { Text("Código del laboratorio") },
                                supportingText = { Text("32 caracteres hexadecimales. Nunca uses la clave de TinyFish.") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                            )
                        },
                        confirmButton = {
                            TextButton(
                                enabled = code.matches(Regex("[a-f0-9]{32}")),
                                onClick = {
                                    TinyPriceApiFactory.labToken = code
                                    unlocked = true
                                },
                            ) { Text("Continuar") }
                        },
                    )
                }
            }
        }
    }
}
