package com.example.gundfos_summer.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gundfos_summer.viewmodel.DashboardViewModel

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onNavigateToManual: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToDiagnostics: () -> Unit = {}
) {
    val deviceStatus by viewModel.deviceStatus.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Nadpis
        Text(
            text = "Dashboard",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        // Loading indikátor s textem
        if (isLoading) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(48.dp)
                        .padding(bottom = 12.dp)
                )
                Text(
                    text = "Načítání...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray
                )
            }
        }

        // Chybová zpráva - viditelná červeně
        if (error != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFFFEBEE)
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                ) {
                    Text(
                        text = "⚠ CHYBA",
                        color = Color(0xFFD32F2F),
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    Text(
                        text = error ?: "",
                        color = Color(0xFFC62828),
                        modifier = Modifier.padding(4.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // Obsah
        if (deviceStatus != null) {
            val status = deviceStatus!!

            // ─── VELKÝ INDIKÁTOR PUMPY ───────────────────────────────────
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (status.pumpRunning)
                        Color(0xFF4CAF50).copy(alpha = 0.1f)
                    else
                        Color(0xFFFF5252).copy(alpha = 0.1f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Pumpa",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.Gray,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    
                    // Velký barevný indikátor
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .background(
                                color = if (status.pumpRunning)
                                    Color(0xFF4CAF50)
                                else
                                    Color(0xFFFF5252),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (status.pumpRunning) "BĚŽÍ" else "STOP",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                    
                    Text(
                        text = if (status.pumpRunning) "Pumpa je aktivní" else "Pumpa je vypnutá",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }

            // Režim
            StatusCard(
                title = "Režim",
                value = status.mode,
                backgroundColor = if (status.mode == "AUTO")
                    Color(0xFF4CAF50).copy(alpha = 0.2f)
                else
                    Color(0xFF2196F3).copy(alpha = 0.2f)
            )


            Spacer(modifier = Modifier.height(12.dp))

            // Feedback (pulzy)
            StatusCard(
                title = "Pulzy",
                value = "${status.feedback}",
                subtitle = "Stabilní: ${if (status.feedbackStable) "ANO" else "NE"}",
                backgroundColor = if (status.feedbackStable)
                    Color.Green.copy(alpha = 0.2f)
                else
                    Color.Yellow.copy(alpha = 0.2f)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Chyby
            ErrorCard(errors = status.errors)

            Spacer(modifier = Modifier.height(24.dp))

            // Tlačítka pro ovládání
            Button(
                onClick = { viewModel.switchMode() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(bottom = 8.dp),
                enabled = !isLoading
            ) {
                Text("Přepnout režim")
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.startPump(bypass = false) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Green
                    )
                ) {
                    Text("Start Pump")
                }

                Button(
                    onClick = { viewModel.stopPump() },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Red
                    )
                ) {
                    Text("Stop Pump")
                }
            }

            // Tlačítko Refresh
            Button(
                onClick = { viewModel.refreshStatus() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Text("Refresh")
            }

            Spacer(modifier = Modifier.height(32.dp))

            // ── Navigační tlačítka ──────────────────────────────────────────
            Text(
                text = "Přejít na",
                style = MaterialTheme.typography.labelMedium,
                color = Color.Gray,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )

            NavButton(
                label    = "Manuální režim",
                subtitle = "Ruční ovládání pumpy",
                color    = Color(0xFF4CAF50),
                onClick  = onNavigateToManual
            )

            Spacer(modifier = Modifier.height(8.dp))

            NavButton(
                label    = "Nastavení",
                subtitle = "Čas spuštění, doba běhu",
                color    = Color(0xFF2196F3),
                onClick  = onNavigateToSettings
            )

            Spacer(modifier = Modifier.height(8.dp))

            NavButton(
                label    = "Diagnostika",
                subtitle = "Chyby a průběh pulzů",
                color    = Color(0xFFFF9800),
                onClick  = onNavigateToDiagnostics
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

/**
 * Komponenta pro zobrazení statusu.
 */
@Composable
private fun StatusCard(
    title: String,
    value: String,
    subtitle: String? = null,
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = Color.Gray
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

/**
 * Komponenta pro zobrazení chyb.
 */
@Composable
private fun ErrorCard(errors: com.example.gundfos_summer.data.models.ErrorInfo) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (errors.wifi || errors.time || errors.pump)
                Color.Red.copy(alpha = 0.2f)
            else
                Color.Green.copy(alpha = 0.2f)
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Chyby",
                style = MaterialTheme.typography.labelMedium,
                color = Color.Gray
            )

            ErrorRow(label = "WiFi", hasError = errors.wifi)
            ErrorRow(label = "Čas", hasError = errors.time)
            ErrorRow(label = "Pumpa", hasError = errors.pump)
        }
    }
}

/**
 * Komponenta pro zobrazení jednotlivé chyby.
 */
@Composable
private fun ErrorRow(label: String, hasError: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(12.dp)
                .height(12.dp)
                .background(
                    color = if (hasError) Color.Red else Color.Green,
                    shape = RoundedCornerShape(50)
                )
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = if (hasError) "CHYBA" else "OK",
            style = MaterialTheme.typography.bodySmall,
            color = if (hasError) Color.Red else Color.Green,
            fontWeight = FontWeight.Bold
        )
    }
}

// ─── Navigační tlačítko ───────────────────────────────────────────────────────
@Composable
private fun NavButton(
    label: String,
    subtitle: String,
    color: Color,
    onClick: () -> Unit
) {
    Card(
        onClick  = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(12.dp),
        colors   = CardDefaults.cardColors(
            containerColor = color.copy(alpha = 0.1f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text       = label,
                    style      = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color      = color
                )
                Text(
                    text  = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }
            Icon(
                imageVector        = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint               = color,
                modifier           = Modifier.padding(start = 8.dp)
            )
        }
    }
}
