package com.example.gundfos_summer.ui.diagnostics

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gundfos_summer.data.models.ErrorRecord
import com.example.gundfos_summer.viewmodel.DiagnosticsViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DiagnosticsScreen(viewModel: DiagnosticsViewModel) {

    val errorHistory    by viewModel.errorHistory.collectAsStateWithLifecycle()
    val pulseHistory    by viewModel.pulseHistory.collectAsStateWithLifecycle()
    val firmwareVersion by viewModel.firmwareVersion.collectAsStateWithLifecycle()
    val isLoading       by viewModel.isLoading.collectAsStateWithLifecycle()
    val error           by viewModel.error.collectAsStateWithLifecycle()

    // LazyColumn řídí celý scroll
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        // ── Nadpis ────────────────────────────────────────────────────────────
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text       = "Diagnostika",
                style      = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                fontSize   = 32.sp,
                textAlign  = TextAlign.Center,
                modifier   = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 8.dp)
            )
        }

        // ── Firmware verze + Refresh ──────────────────────────────────────────
        item {
            Row(
                modifier              = Modifier.fillMaxWidth(),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text  = "Firmware",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray
                    )
                    Text(
                        text       = firmwareVersion,
                        style      = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color      = MaterialTheme.colorScheme.primary
                    )
                }

                Button(
                    onClick  = { viewModel.loadDiagnostics() },
                    enabled  = !isLoading,
                    shape    = RoundedCornerShape(12.dp),
                    colors   = ButtonDefaults.buttonColors(
                        containerColor         = MaterialTheme.colorScheme.primary,
                        disabledContainerColor = Color.Gray.copy(alpha = 0.4f)
                    )
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier    = Modifier.size(18.dp),
                            color       = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Refresh", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // ── Chybová zpráva ────────────────────────────────────────────────────
        if (error != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape    = RoundedCornerShape(12.dp),
                    colors   = CardDefaults.cardColors(
                        containerColor = Color(0xFFF44336).copy(alpha = 0.15f)
                    )
                ) {
                    Text(
                        text       = error!!,
                        color      = Color(0xFFF44336),
                        style      = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier   = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // ── Graf pulzů ────────────────────────────────────────────────────────
        item {
            SectionCard(title = "Pulzy — průběh (posledních ${pulseHistory.size} vzorků)") {
                if (pulseHistory.size < 2) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text  = "Není dostatek dat",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray
                        )
                    }
                } else {
                    PulseLineChart(
                        data     = pulseHistory.reversed(), // nejstarší vlevo
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .padding(bottom = 4.dp)
                    )
                }
            }
        }

        // ── Hlavička chybové tabulky ──────────────────────────────────────────
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text       = "Posledních ${errorHistory.size} chyb",
                    style      = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                if (errorHistory.isNotEmpty()) {
                    Text(
                        text     = "Vymazat",
                        style    = MaterialTheme.typography.labelSmall,
                        color    = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }

        // ── Prázdný stav ──────────────────────────────────────────────────────
        if (errorHistory.isEmpty()) {
            item {
                Box(
                    modifier         = Modifier
                        .fillMaxWidth()
                        .height(80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text  = "✓ Žádné chyby",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF4CAF50),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // ── Záznamy chyb ──────────────────────────────────────────────────────
        items(errorHistory, key = { "${it.timestamp}_${it.type}" }) { record ->
            ErrorRecordItem(record = record)
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

// ─── Canvas line chart ────────────────────────────────────────────────────────
@Composable
private fun PulseLineChart(data: List<Int>, modifier: Modifier = Modifier) {
    val lineColor  = Color(0xFF2196F3)
    val fillColor  = Color(0xFF2196F3).copy(alpha = 0.12f)
    val axisColor  = Color.Gray.copy(alpha = 0.4f)
    val dotColor   = Color(0xFF1565C0)
    val labelColor = Color.Gray

    val maxVal = (data.max().coerceAtLeast(1)).toFloat()
    val minVal = 0f

    Canvas(modifier = modifier) {
        if (data.size < 2) return@Canvas

        val w     = size.width
        val h     = size.height
        val padH  = 20f   // horizontální padding
        val padV  = 12f   // vertikální padding
        val chartW = w - padH * 2
        val chartH = h - padV * 2

        fun xOf(i: Int)   = padH + i * chartW / (data.size - 1)
        fun yOf(v: Int)   = padV + chartH * (1f - (v - minVal) / (maxVal - minVal))

        // Mřížka (3 vodorovné čáry)
        for (step in 0..2) {
            val yGrid = padV + chartH * step / 2f
            drawLine(
                color       = axisColor,
                start       = Offset(padH, yGrid),
                end         = Offset(w - padH, yGrid),
                strokeWidth = 1f
            )
        }

        // Výplňový polygon pod čarou
        val fillPath = Path().apply {
            moveTo(xOf(0), h - padV)
            data.forEachIndexed { i, v -> lineTo(xOf(i), yOf(v)) }
            lineTo(xOf(data.lastIndex), h - padV)
            close()
        }
        drawPath(fillPath, color = fillColor)

        // Spojnicová čára
        val linePath = Path().apply {
            data.forEachIndexed { i, v ->
                if (i == 0) moveTo(xOf(i), yOf(v)) else lineTo(xOf(i), yOf(v))
            }
        }
        drawPath(linePath, color = lineColor, style = Stroke(width = 3f))

        // Tečky na každém vzorku
        data.forEachIndexed { i, v ->
            drawCircle(color = dotColor, radius = 4f, center = Offset(xOf(i), yOf(v)))
            drawCircle(color = Color.White, radius = 2f, center = Offset(xOf(i), yOf(v)))
        }
    }
}

// ─── Karta sekce ──────────────────────────────────────────────────────────────
@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(14.dp),
        colors   = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text       = title,
                style      = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color      = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier   = Modifier.padding(bottom = 12.dp)
            )
            content()
        }
    }
}

// ─── Jeden záznam chyby ───────────────────────────────────────────────────────
@Composable
private fun ErrorRecordItem(record: ErrorRecord) {
    val typeColor = when (record.type) {
        "WIFI" -> Color(0xFF2196F3)
        "TIME" -> Color(0xFFFFC107)
        "PUMP" -> Color(0xFFF44336)
        else   -> Color.Gray
    }
    val dateStr = remember(record.timestamp) {
        SimpleDateFormat("dd.MM. HH:mm:ss", Locale.getDefault())
            .format(Date(record.timestamp))
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier          = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Barevná tečka — typ chyby
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(typeColor)
            )

            Spacer(modifier = Modifier.width(10.dp))

            // Typ badge
            Text(
                text       = record.type,
                style      = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color      = typeColor,
                modifier   = Modifier
                    .background(typeColor.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )

            Spacer(modifier = Modifier.width(10.dp))

            // Zpráva
            Text(
                text     = record.message,
                style    = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f)
            )

            // Čas
            Text(
                text  = dateStr,
                style = MaterialTheme.typography.labelSmall,
                color = Color.Gray
            )
        }

        HorizontalDivider(color = Color.Gray.copy(alpha = 0.15f))
    }
}
