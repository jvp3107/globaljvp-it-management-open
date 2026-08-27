package com.globaljvp.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.globaljvp.data.model.Ticket
import com.globaljvp.ui.MainViewModel
import com.globaljvp.ui.theme.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.Brush
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TicketOperationsScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val tickets by viewModel.tickets.collectAsState()
    val filteredTickets by viewModel.filteredTickets.collectAsState()
    val statusFilter by viewModel.ticketStatusFilter.collectAsState()
    val priorityFilter by viewModel.ticketPriorityFilter.collectAsState()
    val searchQuery by viewModel.ticketSearchQuery.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    
    var ticketIdForDetail by remember { mutableStateOf<String?>(null) }
    var ticketForResolution by remember { mutableStateOf<Ticket?>(null) }
    var ticketIdForChat by remember { mutableStateOf<String?>(null) }

    val sortedTickets = remember(filteredTickets) { filteredTickets.sortedByDescending { it.id } }
    val context = LocalContext.current

    // Performance: Lookup ticket object from ID to ensure we always have the LATEST state during chat/details
    val ticketForDetail = remember(tickets, ticketIdForDetail) { tickets.find { it.id == ticketIdForDetail } }
    val ticketForChat = remember(tickets, ticketIdForChat) { tickets.find { it.id == ticketIdForChat } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            val isDark = isSystemInDarkTheme()
            val gradient = if (isDark) {
                listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surfaceVariant)
            } else {
                listOf(SoftBrown.copy(alpha=0.3f), SoftBeige.copy(alpha=0.25f))
            }
            Box(modifier = Modifier.fillMaxWidth().background(Brush.horizontalGradient(gradient)).padding(horizontal = 20.dp, vertical = 16.dp)) {
                Column {
                    Text("Incident Service Pipeline", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                    Text("Monitoring ${tickets.size} lifecycle records", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                }
            }
        }
    ) { innerPadding ->
    val screenWidth = LocalContext.current.resources.configuration.screenWidthDp
    val gridColumns = if (screenWidth > 900) 2 else 1

    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
        columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(gridColumns),
        modifier = modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 14.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(gridColumns) }) {
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setTicketSearchQuery(it) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        placeholder = { Text("Search Assets, Staff, or ID...", fontSize = 14.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)) },
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(onClick = { }, label = { Text("Status: $statusFilter", fontSize = 12.sp) }, leadingIcon = { Icon(Icons.Default.FilterList, null, Modifier.size(16.dp)) }, shape = RoundedCornerShape(8.dp))
                        AssistChip(onClick = { }, label = { Text("Priority: $priorityFilter", fontSize = 12.sp) }, shape = RoundedCornerShape(8.dp))
                    }
                }
            }
        }

        if (sortedTickets.isEmpty()) {
            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(gridColumns) }) {
                Box(modifier = Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                    Text("Queue Clear: No incidents matching filters", color = SlateMuted, style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            items(sortedTickets, key = { it.id }) { ticket ->
                MaterialTicketCard(
                    ticket = ticket,
                    onClick = { ticketIdForDetail = ticket.id },
                    onOpenChat = { ticketIdForChat = ticket.id }
                )
            }
        }
    }
    }

    ticketForDetail?.let {
        TicketViewerDialog(
            ticket = it,
            viewModel = viewModel,
            currentUserRole = currentUser?.role,
            onDismiss = { ticketIdForDetail = null },
            onOpenChat = { ticketIdForChat = it.id; ticketIdForDetail = null },
            onResolve = { ticketForResolution = it; ticketIdForDetail = null },
            onTakeTicket = { viewModel.assignTicketToMe(it.id); ticketIdForDetail = null },
            onCall = {
                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${it.phone}"))
                context.startActivity(intent)
            }
        )
    }

    ticketForChat?.let {
        IncidentChatDialog(ticket = it, viewModel = viewModel, onDismiss = { ticketIdForChat = null })
    }
    
    if (ticketForResolution != null) {
        ResolutionDialog(ticket = ticketForResolution!!, onDismiss = { ticketForResolution = null }) { note ->
            viewModel.resolveTicket(ticketForResolution!!.id, note)
            ticketForResolution = null
        }
    }
}

@Composable
fun MaterialTicketCard(
    ticket: Ticket,
    onClick: () -> Unit,
    onOpenChat: () -> Unit
) {
    val statusColor = when (ticket.status.lowercase()) {
        "open" -> MaterialTheme.colorScheme.error
        "in progress" -> MaterialTheme.colorScheme.primary
        "resolved", "closed" -> EmeraldSuccess
        else -> SlateMuted
    }

    OutlinedCard(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(statusColor.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Filled.Assignment, contentDescription = null, tint = statusColor, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(ticket.subject, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                Text("${ticket.company} • ${ticket.date.take(10)}", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
            }
            IconButton(onClick = onOpenChat, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.QuestionAnswer, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
fun TicketViewerDialog(
    ticket: Ticket, 
    viewModel: MainViewModel, 
    currentUserRole: com.globaljvp.data.model.AdminRole?,
    onDismiss: () -> Unit,
    onOpenChat: () -> Unit,
    onResolve: () -> Unit,
    onTakeTicket: () -> Unit,
    onCall: () -> Unit
) {
    val kbSuggestions by viewModel.suggestedResolutions.collectAsState()
    val context = LocalContext.current
    
    LaunchedEffect(ticket.id) {
        viewModel.fetchKnowledgeBaseInsights(ticket)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        title = { Text("Incident Detailed Manifest: ${ticket.id}", fontWeight = FontWeight.Black) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f), shape = RoundedCornerShape(12.dp)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(ticket.subject, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            val remaining = viewModel.getSlaTimeRemaining(ticket)
                            if (remaining != "COMPLIANT") {
                                Surface(color = if (remaining == "BREACHED") CrimsonDanger.copy(alpha=0.1f) else Color.Yellow.copy(alpha=0.1f), shape = RoundedCornerShape(8.dp)) {
                                    Text(remaining, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, color = if (remaining == "BREACHED") CrimsonDanger else MochaMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(ticket.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // Data Farm Insights
                if (kbSuggestions.isNotEmpty()) {
                    Text("DATA FARM INSIGHTS (HISTORICAL RCA)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.secondary)
                    kbSuggestions.forEach { suggestion ->
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f))
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AutoAwesome, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(suggestion, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                // REMOTE CONTROL SECTION
                if (ticket.remoteId.isNotBlank()) {
                    Text("REMOTE DIAGNOSTIC ACCESS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.VpnKey, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("ID: ${ticket.remoteId}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                                IconButton(onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Remote ID", ticket.remoteId))
                                    Toast.makeText(context, "ID Copied", Toast.LENGTH_SHORT).show()
                                }, modifier = Modifier.size(24.dp)) {
                                    Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Lock, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("PASS: ${ticket.remotePass}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                                IconButton(onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Remote Pass", ticket.remotePass))
                                    Toast.makeText(context, "Password Copied", Toast.LENGTH_SHORT).show()
                                }, modifier = Modifier.size(24.dp)) {
                                    Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }

                // Reporter Info
                Text("REPORTER IDENTIFICATION", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = SlateMuted)
                Column(modifier = Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DetailRow("Requester", ticket.name)
                    DetailRow("Organization", ticket.company)
                    DetailRow("Contact Phone", ticket.phone)
                    DetailRow("Email", ticket.email)
                }

                // Technical Classification
                Text("TECHNICAL CLASSIFICATION", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = SlateMuted)
                Column(modifier = Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DetailRow("Service Category", ticket.category)
                    DetailRow("Asset Tag", ticket.asset)
                    DetailRow("Device Model", ticket.device)
                }

                // NEW: Operational Metadata (Additional Details)
                Text("OPERATIONAL METADATA", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = SlateMuted)
                Column(modifier = Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DetailRow("Request Type", ticket.requestType)
                    DetailRow("Impact Level", ticket.impactLevel)
                    DetailRow("Priority Rank", ticket.priority)
                    DetailRow("Assigned To", if (ticket.assignedTo.isBlank()) "Unassigned" else ticket.assignedTo)
                    if (ticket.assignedDate.isNotBlank()) {
                        DetailRow("Assignment Date", ticket.assignedDate)
                    }
                    if (ticket.resolveDescription.isNotBlank()) {
                        DetailRow("Resolution Note", ticket.resolveDescription)
                    }
                }

                if (ticket.attachment.isNotBlank()) {
                    Text("FIELD ATTACHMENTS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = SlateMuted)
                    Button(
                        onClick = { 
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(ticket.attachment))
                            context.startActivity(intent)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.AttachFile, null)
                        Spacer(Modifier.width(8.dp))
                        Text("View Cloud Attachment")
                    }
                }

                // Actions
                // RESTORED STRICT ACTION LOGIC: Hide Take/Resolve if already resolved or assigned
                val isResolved = ticket.status.trim().lowercase() in listOf("resolved", "closed")
                val isAssigned = ticket.assignedTo.isNotBlank() && ticket.assignedTo != "Unassigned"
                
                if (!isResolved) {
                    Text("IT STAFF ACTIONS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = SlateMuted)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!isAssigned) {
                            Button(onClick = onTakeTicket, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) { Text("Take Ticket") }
                        }
                        Button(onClick = onResolve, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = Color.Black), shape = RoundedCornerShape(12.dp)) { Text("Resolve") }
                    }
                } else {
                    Surface(color = EmeraldSuccess.copy(alpha = 0.1f), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, EmeraldSuccess)) {
                        Row(modifier = Modifier.padding(12.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, null, tint = EmeraldSuccess)
                            Spacer(Modifier.width(12.dp))
                            Text("INCIDENT RESOLVED", fontWeight = FontWeight.Bold, color = EmeraldSuccess)
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onOpenChat, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) { Icon(Icons.Default.QuestionAnswer, null); Spacer(Modifier.width(8.dp)); Text("Chat") }
                    OutlinedButton(onClick = onCall, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) { Icon(Icons.Default.Phone, null); Spacer(Modifier.width(8.dp)); Text("Call") }
                }
                
                Button(
                    onClick = { com.globaljvp.util.PdfHelper.generateSingleTicketReport(context, ticket) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.PictureAsPdf, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Export Incident Manifest")
                }

                // DANGER ZONE: Delete Ticket
                if (viewModel.hasPermission("global.admin")) {
                    var showDeleteConfirm by remember { mutableStateOf(false) }
                    
                    Text("DANGER ZONE", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = CrimsonDanger)
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonDanger),
                        border = BorderStroke(1.dp, CrimsonDanger.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.DeleteForever, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Delete Incident Record")
                    }

                    if (showDeleteConfirm) {
                        AlertDialog(
                            onDismissRequest = { showDeleteConfirm = false },
                            title = { Text("Permanently Delete Ticket?") },
                            text = { Text("This action cannot be undone. This will remove incident ${ticket.id} from the central database.") },
                            confirmButton = {
                                Button(
                                    onClick = { 
                                        viewModel.deleteTicket(ticket.id)
                                        showDeleteConfirm = false
                                        onDismiss()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonDanger)
                                ) {
                                    Text("Yes, Delete")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
                            }
                        )
                    }
                }
            }
        }
    )
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = SlateMuted)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun ResolutionDialog(ticket: Ticket, onDismiss: () -> Unit, onResolve: (String) -> Unit) {
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Close Incident") },
        text = {
            OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Resolution Notes") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
        },
        confirmButton = {
            Button(onClick = { onResolve(note) }) { Text("Submit Resolution") }
        }
    )
}

@Composable
fun IncidentChatDialog(ticket: Ticket, viewModel: MainViewModel, onDismiss: () -> Unit) {
    val chatHistory = remember(ticket.chatHistory) {
        com.globaljvp.data.model.IncidentChatMessage.parseChatHistory(ticket.chatHistory, ticket.name, ticket.date)
    }
    val isGenerating by viewModel.isGeneratingAiResponse.collectAsState()
    var messageText by remember { mutableStateOf("") }
    val listState = rememberScrollState()

    LaunchedEffect(chatHistory.size) {
        listState.animateScrollTo(listState.maxValue)
    }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 600.dp)
                .fillMaxHeight(0.85f),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Incident Communications", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                        Text("Session ID: ${ticket.id}", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)) {
                        Icon(Icons.Default.Close, null, modifier = Modifier.size(18.dp))
                    }
                }

                // Chat Messages Area
                Box(modifier = Modifier.weight(1f).padding(horizontal = 16.dp)) {
                    if (chatHistory.isEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.QuestionAnswer, null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(Modifier.height(12.dp))
                            Text("No messages yet", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                            Text("Consult Gemini AI for quick diagnostics", style = MaterialTheme.typography.labelSmall, color = SlateMuted.copy(alpha=0.7f))
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(listState)
                                .padding(bottom = 12.dp)
                        ) {
                            chatHistory.forEach { msg ->
                                val isMe = msg.isStaff
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    horizontalAlignment = if (isMe) Alignment.End else Alignment.Start
                                ) {
                                    Surface(
                                        color = if (isMe) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(
                                            topStart = 14.dp,
                                            topEnd = 14.dp,
                                            bottomStart = if (isMe) 14.dp else 2.dp,
                                            bottomEnd = if (isMe) 2.dp else 14.dp
                                        ),
                                        modifier = Modifier.widthIn(max = 400.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            if (!isMe || msg.isAi) {
                                                Text(
                                                    text = if (msg.isAi) "Gemini ITSM AI" else msg.senderName, 
                                                    style = MaterialTheme.typography.labelSmall, 
                                                    fontWeight = FontWeight.Black,
                                                    color = if (msg.isAi) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                                                )
                                                Spacer(Modifier.height(2.dp))
                                            }
                                            Text(msg.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = msg.timestamp, 
                                                style = MaterialTheme.typography.labelSmall, 
                                                color = SlateMuted,
                                                fontSize = 9.sp,
                                                modifier = Modifier.align(Alignment.End)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Input Area
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    tonalElevation = 2.dp,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = messageText,
                            onValueChange = { messageText = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("Ask AI or Type...", fontSize = 14.sp) },
                            shape = RoundedCornerShape(12.dp),
                            maxLines = 3,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            ),
                            trailingIcon = {
                                if (isGenerating) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            }
                        )
                        Spacer(Modifier.width(8.dp))
                        
                        IconButton(
                            onClick = {
                                if (messageText.isNotBlank()) {
                                    viewModel.sendTicketMessage(ticket.id, messageText)
                                    messageText = ""
                                }
                            }, 
                            enabled = !isGenerating && messageText.isNotBlank(),
                            modifier = Modifier.background(MaterialTheme.colorScheme.primary, CircleShape).size(44.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        
                        Spacer(Modifier.width(4.dp))

                        IconButton(
                            onClick = {
                                if (messageText.isNotBlank()) {
                                    viewModel.askGeminiForIncident(ticket, messageText, emptyList())
                                    messageText = ""
                                }
                            }, 
                            enabled = !isGenerating && messageText.isNotBlank(),
                            modifier = Modifier.background(MaterialTheme.colorScheme.secondaryContainer, CircleShape).size(44.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}
