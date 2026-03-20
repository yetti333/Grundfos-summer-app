package com.example.gundfos_summer.ui.provisioning

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gundfos_summer.viewmodel.ProvisioningViewModel

@Composable
fun ProvisioningScreen(
    viewModel: ProvisioningViewModel
) {
    val devices by viewModel.devices.collectAsStateWithLifecycle()
    val provisioningStatus by viewModel.provisioningStatus.collectAsStateWithLifecycle()


    val selectedDevice = rememberSaveable { mutableStateOf<String?>(null) }
    val ssid = rememberSaveable { mutableStateOf("") }
    val password = rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Nadpis
        Text(
            text = "Nastavení WiFi pro ESP32",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Tlačítko na skenování
        Button(
            onClick = { viewModel.scanDevices() },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Text("Vyhledat zařízení")
        }

        // Seznam nalezených zařízení
        if (devices.isNotEmpty()) {
            Text(
                text = "Nalezená zařízení:",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .background(Color.LightGray.copy(alpha = 0.3f))
                    .padding(8.dp)
            ) {
                items(devices) { device ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (selectedDevice.value == device)
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                                else
                                    Color.White
                            )
                            .clickable {
                                selectedDevice.value = device
                                viewModel.connectToDevice(device)
                            }
                            .padding(12.dp)
                    ) {
                        Text(
                            text = device,
                            modifier = Modifier.align(Alignment.CenterStart)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Formulář pro zadání WiFi údajů (zobrazí se po výběru zařízení)
        if (selectedDevice.value != null) {
            Text(
                text = "Zadejte WiFi přihlašovací údaje:",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )

            OutlinedTextField(
                value = ssid.value,
                onValueChange = { ssid.value = it },
                label = { Text("SSID (název WiFi sítě)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
            )

            OutlinedTextField(
                value = password.value,
                onValueChange = { password.value = it },
                label = { Text("Heslo") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
            )

            Button(
                onClick = {
                    viewModel.sendCredentials(
                        ssid = ssid.value,
                        password = password.value
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = ssid.value.isNotBlank() && password.value.isNotBlank()
            ) {
                Text("Odeslat do ESP32")
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Stavový text dole
        Spacer(modifier = Modifier.weight(1f))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    when {
                        provisioningStatus.contains("Error", ignoreCase = true) -> Color.Red.copy(alpha = 0.2f)
                        provisioningStatus.contains("Connected", ignoreCase = true) -> Color.Green.copy(alpha = 0.2f)
                        provisioningStatus.contains("Sending", ignoreCase = true) ||
                        provisioningStatus.contains("Scanning", ignoreCase = true) ||
                        provisioningStatus.contains("Connecting", ignoreCase = true) -> Color.Yellow.copy(alpha = 0.2f)
                        else -> Color.Transparent
                    }
                )
                .padding(12.dp)
        ) {
            Text(
                text = "Status: $provisioningStatus",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}
