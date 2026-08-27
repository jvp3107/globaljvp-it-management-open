package com.globaljvp.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.globaljvp.ui.MainViewModel
import com.globaljvp.ui.components.DocumentViewerDialog
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import com.globaljvp.ui.components.SimpleMapPicker
import com.globaljvp.ui.theme.EmeraldSuccess
import com.globaljvp.ui.theme.SlateMuted
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientVisitScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val companies by viewModel.companies.collectAsState()
    val visitHistory by viewModel.visits.collectAsState()
    
    var selectedCompany by remember { mutableStateOf<String?>(null) }
    var manualCompanyName by remember { mutableStateOf("") }
    
    var attachedPhotos by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var uploadedPhotoUrls by remember { mutableStateOf<List<String>>(emptyList()) }
    var isUploadingPhotos by remember { mutableStateOf(false) }
    
    var attachedDocs by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var uploadedDocUrls by remember { mutableStateOf<List<String>>(emptyList()) }
    var isUploadingDocs by remember { mutableStateOf(false) }

    var selectedUrlForView by remember { mutableStateOf<String?>(null) }
    var showHistory by remember { mutableStateOf(false) }

    val visitAddress by viewModel.visitAddress.collectAsState()
    val visitLat by viewModel.visitLat.collectAsState()
    val visitLng by viewModel.visitLng.collectAsState()
    val clientPhone by viewModel.visitPhone.collectAsState()
    val clientContactName by viewModel.visitContact.collectAsState()
    val ocrResult by viewModel.visitOcr.collectAsState()
    
    var showMapPicker by remember { mutableStateOf(false) }

    val isVisitStarted by viewModel.isVisitStarted.collectAsState()
    val timeIn by viewModel.visitTimeIn.collectAsState()
    val visitCompanyName by viewModel.visitCompanyName.collectAsState()
    val visitSegments by viewModel.visitSegments.collectAsState()

    LaunchedEffect(isVisitStarted, visitCompanyName) {
        if (isVisitStarted && visitCompanyName.isNotBlank()) {
            manualCompanyName = visitCompanyName
        }
    }
    
    var timeOut by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf("") }

    var isProcessingOcr by remember { mutableStateOf(false) }

    val timeFormat = remember { java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()) }

    fun calculateDurationMs(start: String, end: String): Long {
        return try {
            val d1 = timeFormat.parse(start)
            val d2 = timeFormat.parse(end)
            if (d1 != null && d2 != null) d2.time - d1.time else 0L
        } catch (e: Exception) { 0L }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshVisits()
    }

    fun calculateDuration(start: String, end: String): String {
        return try {
            val d1 = timeFormat.parse(start)
            val d2 = timeFormat.parse(end)
            if (d1 != null && d2 != null) {
                val diff = d2.time - d1.time
                val hours = diff / (1000 * 60 * 60)
                val mins = (diff / (1000 * 60)) % 60
                "${hours}h ${mins}m"
            } else "0h 0m"
        } catch (e: Exception) {
            "0h 0m"
        }
    }

    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        attachedPhotos = attachedPhotos + uris
    }

    val docLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        attachedDocs = attachedDocs + uris
    }

    val screenWidth = LocalContext.current.resources.configuration.screenWidthDp
    val gridColumns = if (screenWidth > 800) 2 else 1 // Multi-column fix for big displays

    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
        columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(gridColumns),
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxOf(1, gridColumns)) }) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (showHistory) "Visit History" else "New Client Visit", 
                        style = MaterialTheme.typography.titleMedium, 
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface,
                        letterSpacing = (-0.2).sp
                    )
                    Text(
                        text = if (showHistory) "Past records (${visitHistory.size})" else "Log field operations",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMuted,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (showHistory && visitHistory.isNotEmpty()) {
                        IconButton(onClick = { com.globaljvp.util.PdfHelper.generateVisitReport(context, visitHistory) }, modifier = Modifier.size(36.dp).background(MaterialTheme.colorScheme.surface, CircleShape).border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha=0.5f), CircleShape)) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = "Export PDF", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    IconButton(onClick = { showHistory = !showHistory }, modifier = Modifier.size(36.dp).background(MaterialTheme.colorScheme.primary, CircleShape)) {
                        Icon(if (showHistory) Icons.Default.Add else Icons.Default.History, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        if (showHistory) {
            if (visitHistory.isEmpty()) {
                item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxOf(1, gridColumns)) }) {
                    Box(modifier = Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.History, null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(Modifier.height(16.dp))
                            Text("No visit records found", style = MaterialTheme.typography.titleMedium, color = SlateMuted)
                        }
                    }
                }
            } else {
                items(visitHistory, key = { it.id }) { visit ->
                    VisitHistoryCard(visit = visit)
                }
            }
        } else {
            // Client Info Section
            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxOf(1, gridColumns)) }) {
                OutlinedCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Client Identification", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        
                        var expanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = expanded,
                            onExpandedChange = { expanded = !expanded }
                        ) {
                            OutlinedTextField(
                                value = manualCompanyName,
                                onValueChange = { manualCompanyName = it },
                                label = { Text("Client / Company Name *") },
                                placeholder = { Text("Select or type new name") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            ExposedDropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false },
                                modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                            ) {
                                companies.forEach { company ->
                                    DropdownMenuItem(
                                        text = { Text(company.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium) },
                                        onClick = {
                                            manualCompanyName = company.name
                                            viewModel.updateVisitDetails(
                                                address = company.address,
                                                phone = company.phone,
                                                contact = company.itContact
                                            )
                                            expanded = false
                                        },
                                        colors = MenuDefaults.itemColors(
                                            textColor = MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = clientContactName,
                            onValueChange = { viewModel.updateVisitDetails(contact = it) },
                            label = { Text("Contact Person") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        OutlinedTextField(
                            value = clientPhone,
                            onValueChange = { viewModel.updateVisitDetails(phone = it) },
                            label = { Text("Contact Phone") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }

            // Location Section
            item {
                OutlinedCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("On-Site Location", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            IconButton(
                                onClick = { 
                                    viewModel.refreshLocation(context)
                                    viewModel.showFeedback("Updating GPS coordinates...")
                                },
                                modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.surface, CircleShape).border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha=0.5f), CircleShape)
                            ) {
                                Icon(Icons.Default.MyLocation, contentDescription = "Refresh GPS", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            }
                        }
                        OutlinedTextField(
                            value = visitAddress,
                            onValueChange = { viewModel.updateVisitDetails(address = it) },
                            label = { Text("Site Address") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Button(
                            onClick = { showMapPicker = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (visitLat.isNotEmpty()) "GPS Captured: $visitLat" else "Tag Map Location", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Time Tracking Section
            item {
                OutlinedCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("Visit Duration", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (!isVisitStarted) {
                                Button(
                                    onClick = { 
                                        if (manualCompanyName.isBlank()) {
                                            val nearest = viewModel.findNearestCompany()
                                            if (nearest != null) {
                                                manualCompanyName = nearest.name
                                                viewModel.updateVisitDetails(
                                                    address = nearest.address,
                                                    phone = nearest.phone,
                                                    contact = nearest.itContact
                                                )
                                                viewModel.showFeedback("Auto-detected: ${nearest.name}")
                                            }
                                        }

                                        if (manualCompanyName.isNotBlank()) {
                                            viewModel.startVisitSession(manualCompanyName)
                                        } else {
                                            viewModel.showFeedback("Enter Client Name or move closer to Site")
                                        }
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Start Visit", fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Button(
                                    onClick = { 
                                        val now = timeFormat.format(java.util.Date())
                                        val ms = calculateDurationMs(timeIn, now)
                                        viewModel.endVisitSegment(now, ms)
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.StopCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("End Session", fontWeight = FontWeight.Bold)
                                }
                            }
                            IconButton(onClick = { 
                                viewModel.clearVisitSession()
                                timeOut = ""; duration = "" 
                            }, modifier = Modifier.size(48.dp).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha=0.5f), CircleShape)) {
                                Icon(Icons.Default.RestartAlt, contentDescription = "Reset", modifier = Modifier.size(22.dp))
                            }
                        }
                        
                        // Display History of Segments in this session
                        if (visitSegments.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("Recorded Segments:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.secondary)
                            visitSegments.forEach { seg ->
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${seg.timeIn} - ${seg.timeOut}", style = MaterialTheme.typography.bodySmall)
                                    val segDur = (seg.durationMs / 60000).toInt()
                                    Text("${segDur}m", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (timeIn.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha=0.2f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Active Segment Start: $timeIn", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                        
                        val totalDuration = if (visitSegments.isNotEmpty()) {
                            val totalMs = visitSegments.sumOf { it.durationMs }
                            val h = totalMs / (1000 * 60 * 60)
                            val m = (totalMs / (1000 * 60)) % 60
                            "${h}h ${m}m"
                        } else "0h 0m"
                        
                        if (visitSegments.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                                Text("Total Engagement: ", style = MaterialTheme.typography.bodySmall)
                                Text(totalDuration, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            // Photos Section
            item {
                AnimatedVisibility(
                    visible = isVisitStarted,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    OutlinedCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text("Field Photos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { photoLauncher.launch("image/*") },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Add Photos", fontWeight = FontWeight.Bold)
                            }
                            
                            if (attachedPhotos.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    attachedPhotos.forEach { uri ->
                                        Box(modifier = Modifier.size(90.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))) {
                                            val b = if (Build.VERSION.SDK_INT < 28) {
                                                MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                                            } else {
                                                ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                                            }
                                            Image(bitmap = b.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                if (uploadedPhotoUrls.size < attachedPhotos.size) {
                                    Button(
                                        onClick = { 
                                            isUploadingPhotos = true
                                            viewModel.uploadMultipleFiles(context, attachedPhotos) { urls ->
                                                uploadedPhotoUrls = urls
                                                isUploadingPhotos = false
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().height(48.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                                        enabled = !isUploadingPhotos,
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        if (isUploadingPhotos) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onTertiary)
                                        else Text("Upload to Cloud", fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    SuggestionChip(
                                        onClick = {},
                                        label = { Text("All Photos Synchronized", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) },
                                        colors = SuggestionChipDefaults.suggestionChipColors(labelColor = EmeraldSuccess),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Documents Section
            item {
                AnimatedVisibility(
                    visible = isVisitStarted,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    OutlinedCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text("Visit Documents", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = { docLauncher.launch("*/*") }, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.Default.FilePresent, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Attach Documents", fontWeight = FontWeight.Bold)
                            }
                            if (attachedDocs.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                attachedDocs.forEach { uri ->
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp).fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha=0.3f), RoundedCornerShape(8.dp)).padding(8.dp)) {
                                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(com.globaljvp.util.FileUtils.getFileName(context, uri), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), maxLines = 1)
                                    }
                                }
                                if (uploadedDocUrls.size < attachedDocs.size) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = {
                                            isUploadingDocs = true
                                            viewModel.uploadMultipleFiles(context, attachedDocs) { urls ->
                                                uploadedDocUrls = urls
                                                isUploadingDocs = false
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().height(48.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                                        enabled = !isUploadingDocs,
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        if (isUploadingDocs) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onTertiary)
                                        else Text("Sync Documents", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Digital Validation Section
            item {
                AnimatedVisibility(
                    visible = isVisitStarted,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    var showSignature by remember { mutableStateOf(false) }
                    var signatureCaptured by remember { mutableStateOf(false) }
                    
                    OutlinedCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text("Client Validation", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            if (!signatureCaptured) {
                                if (!showSignature) {
                                    Button(onClick = { showSignature = true }, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp)) {
                                        Icon(Icons.Default.Gesture, null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Add Client Signature", fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    com.globaljvp.ui.components.SignatureCanvas(
                                        onSignatureCaptured = { 
                                            signatureCaptured = true
                                            showSignature = false
                                            viewModel.showFeedback("Signature Captured Locally")
                                        },
                                        onClear = { }
                                    )
                                }
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().background(EmeraldSuccess.copy(alpha=0.1f), RoundedCornerShape(12.dp)).padding(12.dp)) {
                                    Icon(Icons.Default.CheckCircle, null, tint = EmeraldSuccess)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Validation Complete", fontWeight = FontWeight.Bold, color = EmeraldSuccess)
                                    Spacer(modifier = Modifier.weight(1f))
                                    TextButton(onClick = { signatureCaptured = false }) { Text("Resign") }
                                }
                            }
                        }
                    }
                }
            }

            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxOf(1, gridColumns)) }) {
                var isSaving by remember { mutableStateOf(false) }
                Button(
                    onClick = { 
                        if (manualCompanyName.isNotBlank()) {
                            isSaving = true
                            viewModel.saveClientVisit(
                                company = manualCompanyName,
                                timeIn = visitSegments.firstOrNull()?.timeIn ?: "",
                                timeOut = visitSegments.lastOrNull()?.timeOut ?: "",
                                duration = duration, // This is ignored by ViewModel now, it recalculates from segments
                                deviceDetails = ocrResult,
                                photoUrl = uploadedPhotoUrls.joinToString(","),
                                documents = uploadedDocUrls.joinToString(","),
                                address = visitAddress,
                                latitude = visitLat,
                                longitude = visitLng,
                                clientPhone = clientPhone,
                                clientContact = clientContactName
                            ) { success, _ ->
                                isSaving = false
                                if (success) {
                                    viewModel.clearVisitSession()
                                    manualCompanyName = ""; timeOut = ""; duration = ""
                                    attachedPhotos = emptyList(); uploadedPhotoUrls = emptyList()
                                    attachedDocs = emptyList(); uploadedDocUrls = emptyList()
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(60.dp),
                    shape = RoundedCornerShape(16.dp),
                    enabled = manualCompanyName.isNotBlank() && !isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    if (isSaving) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                    else Text("COMPLETE & ARCHIVE VISIT", fontWeight = FontWeight.Black, fontSize = 16.sp)
                }
            }
        }
    }

    if (showMapPicker) {
        SimpleMapPicker(
            onLocationSelected = { lat, lng, addr ->
                viewModel.updateVisitDetails(
                    lat = lat.toString(),
                    lng = lng.toString(),
                    address = addr.ifBlank { visitAddress }
                )
                showMapPicker = false
            },
            onDismiss = { showMapPicker = false }
        )
    }

    if (selectedUrlForView != null) {
        DocumentViewerDialog(url = selectedUrlForView!!, onDismiss = { selectedUrlForView = null })
    }
}

@Composable
fun VisitHistoryCard(visit: com.globaljvp.data.model.ClientVisit) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = visit.company, 
                        style = MaterialTheme.typography.bodyMedium, 
                        fontWeight = FontWeight.ExtraBold, 
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Text(
                        text = "By ${visit.technician}", 
                        style = MaterialTheme.typography.labelSmall, 
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp
                    )
                }
                
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = visit.duration,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.secondary,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

