package com.example.gundfos_summer.ui.settings

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gundfos_summer.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {

    val startTime   by viewModel.startTime.collectAsStateWithLifecycle()
    val runMinutes  by viewModel.runMinutes.collectAsStateWithLifecycle()
    val feedTimeout by viewModel.feedbackTimeout.collectAsStateWithLifecycle()
    val saving      by viewModel.saving.collectAsStateWithLifecycle()
    val isLoading   by viewModel.isLoading.collectAsStateWithLifecycle()
    val error       by viewModel.error.collectAsStateWithLifecycle()
    val saveSuccess by viewModel.saveSuccess.collectAsStateWithLifecycle()

    // TimePicker state – parsuj "HH:mm" ze StateFlow
    val initHour   = startTime.substringBefore(":").toIntOrNull() ?: 8
    val initMinute = startTime.substringAfter(":").toIntOrNull() ?: 0
    val timeState  = rememberTimePickerState(
        initialHour   = initHour,
        initialMinute = initMinute,
        is24Hour      = true
    )

    // Lokální int stavy pro NumberPickery
    val localRunMinutes  = remember { mutableIntStateOf(runMinutes) }
    val localFeedTimeout = remember { mutableIntStateOf(feedTimeout) }

    // Synchronizuj lokální stavy po prvním načtení ze serveru
    LaunchedEffect(runMinutes)  { localRunMinutes.intValue  = runMinutes }
    LaunchedEffect(feedTimeout) { localFeedTimeout.intValue = feedTimeout }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        // Nadpis
        Text(
            text       = "Nastavení",
            style      = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            fontSize   = 32.sp,
            textAlign  = TextAlign.Center,
            modifier   = Modifier.padding(bottom = 28.dp)
        )

        // Chybová / success zpráva
        if (error != null) {
            StatusBanner(text = error!!, isError = true)
            Spacer(modifier = Modifier.height(12.dp))
        }
        if (saveSuccess) {
            StatusBanner(text = "✓ Nastavení bylo úspěšně uloženo", isError = false)
            Spacer(modifier = Modifier.height(12.dp))
        }

        // TimePicker – čas spuštění
        SettingsCard(title = "Čas spuštění") {
            TimePicker(
                state  = timeState,
                colors = TimePickerDefaults.colors(
                    clockDialColor                = MaterialTheme.colorScheme.surfaceVariant,
                    clockDialSelectedContentColor = MaterialTheme.colorScheme.onPrimary,
                    selectorColor                 = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // NumberPicker – doba běhu
        SettingsCard(title = "Doba běhu") {
            NumberPicker(
                value         = localRunMinutes.intValue,
                range         = 1..60,
                unit          = "min",
                onValueChange = { localRunMinutes.intValue = it }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // NumberPicker – feedback timeout
        SettingsCard(title = "Timeout zpětné vazby") {
            NumberPicker(
                value         = localFeedTimeout.intValue,
                range         = 10..300,
                step          = 10,
                unit          = "s",
                onValueChange = { localFeedTimeout.intValue = it }
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Tlačítko Uložit
        Button(
            onClick = {
                val hh = timeState.hour.toString().padStart(2, '0')
                val mm = timeState.minute.toString().padStart(2, '0')
                viewModel.saveSettings(
                    startTime       = "$hh:$mm",
                    runMinutes      = localRunMinutes.intValue,
                    feedbackTimeout = localFeedTimeout.intValue
                )
            },
            enabled  = !saving && !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor         = Color(0xFF4CAF50),
                disabledContainerColor = Color.Gray.copy(alpha = 0.4f)
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            if (saving) {
                CircularProgressIndicator(
                    modifier    = Modifier.size(22.dp),
                    color       = Color.White,
                    strokeWidth = 2.5.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text("Ukládám…", fontWeight = FontWeight.SemiBold)
            } else {
                Text("Uložit", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

// ─── Karta sekce ─────────────────────────────────────────────────────────────
@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(14.dp),
        colors   = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        )
    ) {
        Column(
            modifier            = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text       = title,
                style      = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color      = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier   = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            )
            content()
        }
    }
}

// ─── NumberPicker  ▲  value  ▼ ───────────────────────────────────────────────
@Composable
private fun NumberPicker(
    value: Int,
    range: IntRange,
    unit: String,
    step: Int = 1,
    onValueChange: (Int) -> Unit
) {
    val canDecrease = value - step >= range.first
    val canIncrease = value + step <= range.last

    Row(
        verticalAlignment    = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier             = Modifier.fillMaxWidth()
    ) {
        // Minus
        IconButton(
            onClick  = { if (canDecrease) onValueChange(value - step) },
            enabled  = canDecrease,
            modifier = Modifier
                .size(52.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
        ) {
            Icon(
                imageVector        = Icons.Default.KeyboardArrowDown,
                contentDescription = "Snížit",
                tint               = if (canDecrease) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.35f),
                modifier           = Modifier.size(28.dp)
            )
        }

        Spacer(modifier = Modifier.width(24.dp))

        // Hodnota + jednotka
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier            = Modifier.widthIn(min = 80.dp)
        ) {
            Text(
                text       = value.toString(),
                fontWeight = FontWeight.Bold,
                fontSize   = 44.sp,
                textAlign  = TextAlign.Center,
                color      = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text  = unit,
                style = MaterialTheme.typography.labelMedium,
                color = Color.Gray
            )
        }

        Spacer(modifier = Modifier.width(24.dp))

        // Plus
        IconButton(
            onClick  = { if (canIncrease) onValueChange(value + step) },
            enabled  = canIncrease,
            modifier = Modifier
                .size(52.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
        ) {
            Icon(
                imageVector        = Icons.Default.KeyboardArrowUp,
                contentDescription = "Zvýšit",
                tint               = if (canIncrease) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.35f),
                modifier           = Modifier.size(28.dp)
            )
        }
    }

    Spacer(modifier = Modifier.height(6.dp))

    Text(
        text     = "Rozsah: ${range.first} – ${range.last} $unit, krok: $step $unit",
        style    = MaterialTheme.typography.labelSmall,
        color    = Color.Gray,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}

// ─── StatusBanner ────────────────────────────────────────────────────────────
@Composable
private fun StatusBanner(text: String, isError: Boolean) {
    val bg    = if (isError) Color(0xFFF44336).copy(alpha = 0.15f) else Color(0xFF4CAF50).copy(alpha = 0.15f)
    val fg    = if (isError) Color(0xFFF44336) else Color(0xFF4CAF50)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(12.dp),
        colors   = CardDefaults.cardColors(containerColor = bg)
    ) {
        Text(
            text       = text,
            color      = fg,
            style      = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            modifier   = Modifier.padding(12.dp)
        )
    }
}
