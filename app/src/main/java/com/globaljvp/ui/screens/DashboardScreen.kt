package com.globaljvp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.globaljvp.ui.MainViewModel
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import com.globaljvp.ui.components.TicketResolutionChart
import com.globaljvp.ui.theme.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.Brush

import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    modifier: Modifier = Modifier,
    viewModel: MainViewModel,
    windowWidthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    onNavigateToTickets: (String?) -> Unit = {}
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val allCompanies by viewModel.companies.collectAsState()
    val tickets by viewModel.tickets.collectAsState()
    val corporateUsers by viewModel.corporateUsers.collectAsState()
    val stats by viewModel.dashboardStats.collectAsState()
    val context = LocalContext.current

    val openTickets = remember(stats) { (stats["open_list"] as? List<com.globaljvp.data.model.Ticket>) ?: emptyList() }
    val criticalCount = (stats["critical"] as? Int) ?: 0
    val highCount = (stats["high"] as? Int) ?: 0
    val mediumCount = (stats["medium"] as? Int) ?: 0
    val lowCount = (stats["low"] as? Int) ?: 0
    
    // Technician stats optimized with remember
    val techStats = remember(tickets, currentUser) {
        val assigned = tickets.filter { it.assignedTo == currentUser?.name }
        Triple(
            assigned.count { it.status == "Open" },
            assigned.count { it.status == "In Progress" },
            assigned.count { it.status == "Resolved" || it.status == "Closed" }
        )
    }

    val isRefreshing by viewModel.isLoadingUsers.collectAsState()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.selectTab(com.globaljvp.ui.AppNavTab.CORPORATE_USERS) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                shape = RoundedCornerShape(20.dp)
            ) {
                Icon(Icons.Default.SupervisorAccount, contentDescription = "Directory")
            }
        }
    ) { innerPadding ->
        androidx.compose.material3.pulltorefresh.PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { 
                viewModel.refreshDirectory()
                viewModel.refreshTickets()
            },
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 14.dp),
                contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(modifier = Modifier.padding(bottom = 8.dp)) {
                        Text(
                            text = "Hello, Mr. ${currentUser?.name?.split(" ")?.firstOrNull() ?: "Admin"}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface,
                            letterSpacing = (-0.2).sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Operational Dashboard",
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMuted,
                                fontWeight = FontWeight.Bold
                            )
                            androidx.compose.material3.IconButton(
                                onClick = { 
                                    viewModel.refreshDirectory()
                                    viewModel.refreshTickets()
                                },
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(MaterialTheme.colorScheme.surface, CircleShape)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), CircleShape)
                            ) {
                                Icon(Icons.Default.Sync, contentDescription = "Refresh", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedCard(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Assignment Overview", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    StatItem(techStats.first.toString(), "Open", MaterialTheme.colorScheme.error)
                                    StatItem(techStats.second.toString(), "Pending", MaterialTheme.colorScheme.primary)
                                    StatItem(techStats.third.toString(), "Done", EmeraldSuccess)
                                }
                            }
                        }

                        if (viewModel.hasPermission("global.admin")) {
                            OutlinedCard(
                                modifier = Modifier.weight(0.6f).height(IntrinsicSize.Min),
                                shape = RoundedCornerShape(14.dp),
                                onClick = { com.globaljvp.util.PdfHelper.generateAndShareReport(context, corporateUsers, tickets) }
                            ) {
                                Box(modifier = Modifier.fillMaxSize().background(Brush.linearGradient(listOf(SoftBrown.copy(alpha=0.15f), SoftBeige.copy(alpha=0.15f), LatteLight.copy(alpha=0.15f))))) {
                                    Column(
                                        modifier = Modifier.fillMaxSize().padding(16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("Export", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("Audit Log", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                    }
                                }
                            }
                        }
                    }
                }
                
                item {
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onNavigateToTickets(null) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(SoftBrown.copy(alpha=0.25f), SoftBeige.copy(alpha=0.25f))))) {
                            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text("INFRASTRUCTURE STATUS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                                        Text("Enterprise Cloud Health", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                    SuggestionChip(
                                        onClick = { },
                                        label = { Text("LIVE SYNC", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) },
                                        colors = SuggestionChipDefaults.suggestionChipColors(labelColor = EmeraldSuccess)
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Monitoring ${openTickets.size} active incidents across all department endpoints.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                
                item {
                    val columns = if (windowWidthSizeClass == WindowWidthSizeClass.Compact) 2 else 4
                    
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("CRITICAL KPI METRICS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = SlateMuted, letterSpacing = 1.sp)
                        
                        if (columns == 4) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                MetricBox("CRITICAL", criticalCount.toString(), MaterialTheme.colorScheme.error, Modifier.weight(1f)) { onNavigateToTickets("Critical") }
                                MetricBox("HIGH", highCount.toString(), Color(0xFFF97316), Modifier.weight(1f)) { onNavigateToTickets("High") }
                                MetricBox("MEDIUM", mediumCount.toString(), MaterialTheme.colorScheme.primary, Modifier.weight(1f)) { onNavigateToTickets("Medium") }
                                MetricBox("LOW", lowCount.toString(), EmeraldSuccess, Modifier.weight(1f)) { onNavigateToTickets("Low") }
                            }
                        } else {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                MetricBox("CRITICAL", criticalCount.toString(), MaterialTheme.colorScheme.error, Modifier.weight(1f)) { onNavigateToTickets("Critical") }
                                MetricBox("HIGH", highCount.toString(), Color(0xFFF97316), Modifier.weight(1f)) { onNavigateToTickets("High") }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                MetricBox("MEDIUM", mediumCount.toString(), MaterialTheme.colorScheme.primary, Modifier.weight(1f)) { onNavigateToTickets("Medium") }
                                MetricBox("LOW", lowCount.toString(), EmeraldSuccess, Modifier.weight(1f)) { onNavigateToTickets("Low") }
                            }
                        }
                    }
                }
                
                item {
                    TicketResolutionChart(tickets = tickets)
                }

                // NEW: Infrastructure Snapshot & Shift Handover
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Infra Snapshot
                        OutlinedCard(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("NODE FLEET HEALTH", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = EspressoDark)
                                Spacer(Modifier.height(8.dp))
                                val nodes by viewModel.serverNodes.collectAsState()
                                val healthy = nodes.count { it.status == com.globaljvp.data.model.NodeStatus.HEALTHY }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(EmeraldSuccess))
                                    Spacer(Modifier.width(8.dp))
                                    Text("$healthy / ${nodes.size} Nodes Online", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Shift Handover Trigger
                        var showHandover by remember { mutableStateOf(false) }
                        OutlinedCard(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            onClick = { showHandover = true }
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("SHIFT HANDOVER", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = MochaMedium)
                                Spacer(Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Edit, null, tint = MochaMedium, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Log Update", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        
                        if (showHandover) {
                            var note by remember { mutableStateOf("") }
                            AlertDialog(
                                onDismissRequest = { showHandover = false },
                                title = { Text("Log Shift Handover") },
                                text = { OutlinedTextField(value = note, onValueChange = { note = it }, placeholder = { Text("Status update for next engineer...") }, modifier = Modifier.fillMaxWidth()) },
                                confirmButton = {
                                    Button(onClick = { if (note.isNotBlank()) viewModel.addShiftHandoverNote(note); showHandover = false }) { Text("Post Log") }
                                }
                            )
                        }
                    }
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (viewModel.hasPermission("view.directory")) {
                            OutlinedCard(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                onClick = { viewModel.selectTab(com.globaljvp.ui.AppNavTab.CORPORATE_USERS) }
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.SupervisorAccount, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Client Directory", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        
                        if (viewModel.hasPermission("view.itstaff")) {
                            OutlinedCard(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                onClick = { viewModel.selectTab(com.globaljvp.ui.AppNavTab.IT_STAFF) }
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(32.dp))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Ops Team", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatItem(value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Black)
        Text(label, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun MetricBox(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val isDark = isSystemInDarkTheme()
    val gradient = remember(title, isDark) {
        if (isDark) {
            listOf(color.copy(alpha = 0.15f), color.copy(alpha = 0.05f))
        } else {
            when(title) {
                "CRITICAL" -> listOf(Color(0xFFFFEEF2), Color(0xFFFFDDE6))
                "HIGH" -> listOf(Color(0xFFFFF4EE), Color(0xFFFFE8D9))
                "MEDIUM" -> listOf(Color(0xFFEEF7FF), Color(0xFFD9EDFF))
                else -> listOf(Color(0xFFEEFFF4), Color(0xFFD9FFE7))
            }
        }
    }
    
    OutlinedCard(
        modifier = if (onClick != null) modifier.clickable { onClick() } else modifier,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, color.copy(alpha = if (isDark) 0.4f else 0.2f)),
        colors = CardDefaults.outlinedCardColors(
            containerColor = color.copy(alpha = 0.02f)
        )
    ) {
            Box(modifier = Modifier.fillMaxWidth().background(Brush.verticalGradient(gradient)).padding(14.dp)) {
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = title, 
                    style = MaterialTheme.typography.labelSmall, 
                    color = color, 
                    fontWeight = FontWeight.ExtraBold, 
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = value, 
                    style = MaterialTheme.typography.headlineSmall, 
                    color = MaterialTheme.colorScheme.onSurface, 
                    fontWeight = FontWeight.Black,
                    fontSize = 22.sp
                )
            }
        }
    }
}
