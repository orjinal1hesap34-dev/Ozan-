package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.CrashLog
import com.example.ui.theme.DarkAnthraciteBackground
import com.example.ui.theme.DarkSurfaceCard
import com.example.ui.theme.EmergencyRedBright
import com.example.ui.theme.SafeGreenBright
import com.example.ui.theme.TextSecondaryGrey
import com.example.ui.theme.WarningGold
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CrashHistoryScreen(crashLogs: List<CrashLog>) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkAnthraciteBackground)
            .padding(16.dp)
    ) {
        Text(
            text = "Kaza & Alarm Geçmişi",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Text(
            text = "Algılanan tüm kaza skorları ve alarm kayıtları yerel olarak burada saklanır.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondaryGrey,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
        )

        if (crashLogs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = SafeGreenBright,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "🟢 Güvenli! Kayıtlı kaza veya alarm olayı bulunmuyor.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(crashLogs) { log ->
                    CrashLogCard(log = log) { lat, lng ->
                        val uri = Uri.parse("https://maps.google.com/?q=$lat,$lng")
                        val mapIntent = Intent(Intent.ACTION_VIEW, uri)
                        context.startActivity(mapIntent)
                    }
                }
            }
        }
    }
}

@Composable
fun CrashLogCard(log: CrashLog, onOpenMap: (lat: Double, lng: Double) -> Unit) {
    val dateFormat = SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale("tr", "TR"))
    val dateStr = dateFormat.format(Date(log.timestampMillis))

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "🚨 $dateStr",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "Skor: ${log.crashScore}/100",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (log.crashScore >= 70) EmergencyRedBright else WarningGold,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (log.userCancelled) {
                Text(
                    text = "🟢 Yanlış Alarm - Kullanıcı 60s içinde 'İYİYİM' butonuna basarak iptal etti.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SafeGreenBright,
                    fontWeight = FontWeight.Medium
                )
            } else if (log.emergencyProcedureTriggered) {
                Text(
                    text = "🚨 ACİL DURUM PROSEDÜRÜ BAŞLATILDI (SMS + Konum gönderildi)",
                    style = MaterialTheme.typography.bodySmall,
                    color = EmergencyRedBright,
                    fontWeight = FontWeight.Bold
                )
            }

            if (log.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Detay: ${log.note}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryGrey
                )
            }

            if (log.latitude != 0.0 || log.longitude != 0.0) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { onOpenMap(log.latitude, log.longitude) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(imageVector = Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Konumu Haritada Aç (%.4f, %.4f)".format(log.latitude, log.longitude), fontSize = 12.sp)
                }
            }
        }
    }
}
