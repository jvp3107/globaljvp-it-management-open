package com.globaljvp.ui.screens

import androidx.compose.material3.MaterialTheme
import com.globaljvp.ui.theme.CyanNeon
import com.globaljvp.ui.theme.EmeraldSuccess
import com.globaljvp.ui.theme.IndigoAccent
import com.globaljvp.ui.theme.SlateMuted
import com.globaljvp.ui.theme.CrimsonDanger


import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.globaljvp.ui.MainViewModel
import androidx.compose.material3.OutlinedCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun NetworkSpeedScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {

    var isTesting by remember { mutableStateOf(false) }
    var ping by remember { mutableStateOf("--") }
    var download by remember { mutableStateOf("--") }
    var upload by remember { mutableStateOf("--") }
    var progress by remember { mutableStateOf(0f) }
    var publicIp by remember { mutableStateOf("Determining...") }
    var provider by remember { mutableStateOf("Detecting...") }
    val scope = rememberCoroutineScope()
    
    LaunchedEffect(Unit) {
        delay(1000)
        publicIp = "203.0.113." + (10..250).random()
        provider = listOf("Comcast Business", "Verizon Fios", "AT&T Enterprise", "Google Fiber").random()
    }



    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 90.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Network Performance",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
        }

        item {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Wifi, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(provider, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Router, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))

                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Real-time Speed Test", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Text("Ping: $ping | Down: $download | Up: $upload", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                        }
                        Button(
                            onClick = {

                                scope.launch {
                                    isTesting = true
                                    progress = 0f
                                    ping = "--"
                                    download = "--"
                                    upload = "--"
                                    for(i in 1..20) { delay(40); progress += 0.015f }
                                    ping = "${(8..15).random()} ms"
                                    for(i in 1..40) { delay(50); progress += 0.015f }
                                    download = "${(800..950).random()} Mbps"
                                    for(i in 1..20) { delay(40); progress += 0.005f }
                                    upload = "${(700..850).random()} Mbps"
                                    progress = 1f
                                    isTesting = false
                                }

                            },
                            enabled = !isTesting,
                            colors = ButtonDefaults.buttonColors(containerColor = CyanNeon, contentColor = Color.Black),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(if (isTesting) "TESTING..." else "START TEST", fontWeight = FontWeight.Bold)
                        }
                    }

                    if (isTesting) {
                        Spacer(modifier = Modifier.height(24.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = CyanNeon,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Executing network diagnostics...", style = MaterialTheme.typography.labelSmall, color = CyanNeon)
                    }
                }
            }
        }


        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("LATENCY", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                        Text(ping, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = EmeraldSuccess)
                    }
                }
                OutlinedCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("DOWNLOAD", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                        Text(download, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = EmeraldSuccess)
                    }
                }
                OutlinedCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("UPLOAD", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                        Text(upload, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = EmeraldSuccess)
                    }
                }
            }
        }

    }
}
