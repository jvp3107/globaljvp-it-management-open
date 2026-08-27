package com.globaljvp.ui.screens

import com.globaljvp.ui.theme.CyanNeon
import com.globaljvp.ui.theme.EmeraldSuccess
import com.globaljvp.ui.theme.IndigoAccent
import com.globaljvp.ui.theme.SlateMuted
import com.globaljvp.ui.theme.CrimsonDanger


import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.globaljvp.data.model.AlertSeverity
import com.globaljvp.data.model.SystemAlert
import com.globaljvp.ui.MainViewModel
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton

@Composable
fun AlertsAnomalyScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val activeAlerts by viewModel.activeAlerts.collectAsState()
    val selectedAlert by viewModel.selectedAlertForMitigation.collectAsState()

    val canManageAlerts = currentUser?.role == com.globaljvp.data.model.AdminRole.SUPER_ADMIN || 
                          currentUser?.role == com.globaljvp.data.model.AdminRole.SYSADMIN

    var cpuThreshold by remember { mutableFloatStateOf(85f) }
    var latencyThreshold by remember { mutableFloatStateOf(250f) }
    var errorRateThreshold by remember { mutableFloatStateOf(2.5f) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 24.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ANOMALY DETECTION",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.2).sp
                    )
                    Text(
                        text = "Automated telemetry deviation engine",
                        style = MaterialTheme.typography.titleMedium,
                        color = SlateMuted,
                        fontWeight = FontWeight.Medium
                    )
                }

                SuggestionChip(
                    onClick = { },
                    label = {
                        Text(
                            text = "${activeAlerts.count { !it.isMitigated }} INCIDENTS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black
                        )
                    },
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        labelColor = if (activeAlerts.any { !it.isMitigated }) CrimsonDanger else EmeraldSuccess
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        // Configurable Anomaly Threshold Sliders Card
        if (canManageAlerts) {
            item {
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CyanNeon.copy(alpha = 0.4f))
                ) {
                Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Tune, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "CUSTOM ANOMALY THRESHOLDS & RULES",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // CPU Threshold Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("CPU Utilization Trigger", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        Text("> %.0f%%".format(cpuThreshold), style = MaterialTheme.typography.labelSmall, color = CyanNeon, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = cpuThreshold,
                        onValueChange = { cpuThreshold = it },
                        valueRange = 50f..95f,
                        colors = SliderDefaults.colors(thumbColor = CyanNeon, activeTrackColor = CyanNeon, inactiveTrackColor = Color(0x331E293B))
                    )

                    // Latency SLA Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("p99 Latency SLA Violation", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        Text("> %.0f ms".format(latencyThreshold), style = MaterialTheme.typography.labelSmall, color = CyanNeon, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = latencyThreshold,
                        onValueChange = { latencyThreshold = it },
                        valueRange = 100f..500f,
                        colors = SliderDefaults.colors(thumbColor = CyanNeon, activeTrackColor = CyanNeon, inactiveTrackColor = Color(0x331E293B))
                    )

                    // Error rate Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("HTTP 5xx Server Error Surge", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        Text("> %.1f%% of traffic".format(errorRateThreshold), style = MaterialTheme.typography.labelSmall, color = CrimsonDanger, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = errorRateThreshold,
                        onValueChange = { errorRateThreshold = it },
                        valueRange = 1f..10f,
                        colors = SliderDefaults.colors(thumbColor = CrimsonDanger, activeTrackColor = CrimsonDanger, inactiveTrackColor = Color(0x331E293B))
                    )
                }
            }
        }
    }

        // Section Title: Active Incidents
        item {
            Text(
                text = "ACTIVE SYSTEM ANOMALIES & INCIDENTS",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
        }

        // List of Alerts
        items(activeAlerts, key = { it.id }) { alert ->
            SystemAlertCard(
                alert = alert,
                canMitigate = canManageAlerts,
                onAcknowledge = { viewModel.acknowledgeAlert(alert.id) },
                onOpenMitigation = { viewModel.openAlertMitigation(alert) }
            )
        }
    }

    // Mitigation Playbook Dialog
    if (selectedAlert != null) {
        MitigationPlaybookDialog(
            alert = selectedAlert!!,
            onDismiss = { viewModel.openAlertMitigation(null) },
            onExecute = { playbook ->
                viewModel.triggerPlaybook(selectedAlert!!.id, playbook)
            }
        )
    }
}

@Composable
fun SystemAlertCard(
    alert: SystemAlert,
    canMitigate: Boolean,
    onAcknowledge: () -> Unit,
    onOpenMitigation: () -> Unit
) {
    val borderColor = when (alert.severity) {
        AlertSeverity.CRITICAL -> CrimsonDanger
        AlertSeverity.HIGH -> Color(0xFFFF6B6B)
        AlertSeverity.MEDIUM -> CrimsonDanger
        AlertSeverity.LOW -> CyanNeon
    }

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor.copy(alpha = 0.5f)),
        colors = androidx.compose.material3.CardDefaults.outlinedCardColors(
            containerColor = if (alert.isMitigated) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.15f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f)
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (alert.isMitigated) EmeraldSuccess else borderColor)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    SuggestionChip(
                        onClick = { },
                        label = { Text(text = alert.severity.name, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black) },
                        colors = SuggestionChipDefaults.suggestionChipColors(labelColor = borderColor),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = alert.id,
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMuted,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = alert.timestamp,
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = alert.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = alert.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha=0.5f))
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Source: ${alert.sourceService} (${alert.region})",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanNeon,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Val: ${alert.currentValue} (${alert.thresholdValue})",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (alert.isMitigated) EmeraldSuccess else CrimsonDanger,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!alert.isAcknowledged) {
                    OutlinedButton(
                        onClick = onAcknowledge,
                        modifier = Modifier.height(40.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Acknowledge", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }

                if (!alert.isMitigated) {
                    if (canMitigate) {
                        Button(
                            onClick = onOpenMitigation,
                            modifier = Modifier.height(40.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonDanger)
                        ) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Execute Playbook", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Text(
                            text = "Admin Access Required",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Incident Mitigated", style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}

@Composable
fun MitigationPlaybookDialog(
    alert: SystemAlert,
    onDismiss: () -> Unit,
    onExecute: (String) -> Unit
) {
    val playbooks = when (alert.sourceService) {
        "secops-guardian" -> listOf(
            "Playbook #09: Automated IP Subnet Firewall Ban",
            "Playbook #14: Enforce Bastion 2FA Re-authentication",
            "Playbook #22: Rotate SSH Host Key & Quarantine Node"
        )
        "cdn-edge-proxy" -> listOf(
            "Playbook #03: Flush Edge CDN Cache & Rebalance Anycast Routes",
            "Playbook #07: Enable Aggressive Edge Compression & Stale-While-Revalidate",
            "Playbook #12: Shift 30% Traffic to Frankfurt Secondary Proxy"
        )
        else -> listOf(
            "Playbook #01: Auto-Scale Kubernetes Worker Pod Replicas (+4)",
            "Playbook #04: Trigger Graceful Node Reboot with Pod Eviction",
            "Playbook #18: Flush Redis In-Memory Query Cache"
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = CyanNeon)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Automated Mitigation Engine",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Incident: ${alert.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CrimsonDanger,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Select an automated remediation playbook to execute across the target cluster infrastructure:",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted
                )

                playbooks.forEach { pb ->
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        colors = androidx.compose.material3.CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                        onClick = { onExecute(pb) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = pb,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SlateMuted)
            }
        }
    )
}
