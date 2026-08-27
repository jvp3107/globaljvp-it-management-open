package com.globaljvp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.globaljvp.ui.MainViewModel
import com.globaljvp.ui.theme.*
import com.globaljvp.util.PdfHelper
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetConfigScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    var clientName by remember { mutableStateOf("") }
    var deviceModel by remember { mutableStateOf("") }
    var assetTag by remember { mutableStateOf("") }
    var remarks by remember { mutableStateOf("") }

    // Professional Asset Checklist
    val checkpointList = remember {
        listOf(
            "OS Installation & Genuine Activation",
            "Latest Security Patches & Updates",
            "OEM Drivers (Chipset, Graphics, Audio)",
            "Microsoft Office 365 / Desktop Apps",
            "Corporate Antivirus / Endpoint Security",
            "Outlook & Corporate Email Sync",
            "Cloud Storage Sync (OneDrive/Drive)",
            "Browser Extensions & Work Profiles",
            "VPN & Remote Connectivity Config",
            "Network Domain Join (Active Directory)",
            "Local Printer & Network Scanner Mapping",
            "Data Migration & User Profile Restoration",
            "Asset Tagging & Internal Asset Logging",
            "Hardware Stress Test & Thermals Check",
            "BIOS/UEFI Security & Password Lock",
            "Hardware Diagnostic Full Report",
            "System Performance Tuning (Startup/Svcs)",
            "Bloatware Removal & OS Optimization",
            "Remote Management Agent Deployment",
            "Disk Encryption (BitLocker/FileVault)",
            "Webcam, Mic & Speaker Verification",
            "Physical Damage / Cosmetic Inspection",
            "Warranty Period & Support Check",
            "Keyboard & Trackpad functional Check",
            "Peripheral Ports Verification (USB/HDMI)",
            "Battery Health & Charging Performance",
            "User Profile Backup & Restoration",
            "Firmware / BIOS Update to Latest",
            "BitLocker Recovery Key Exported",
            "Software License Compliance Audit",
            "Final Cleanup & Peripheral Handover"
        )
    }

    // State map for checkpoint status: ID to "Yes", "No", or "N/A"
    val checkpointStates = remember { mutableStateMapOf<String, String>().apply {
        checkpointList.forEach { put(it, "No") }
    } }

    // Peripherals with Checkboxes
    val peripheralOptions = listOf(
        "Monitor (Primary)", "Monitor (Secondary)", "Dual Monitor Stand",
        "Docking Station / Port Replicator", "Keyboard (Wireless/Wired)", "Mouse (Wireless/Wired)",
        "Web Camera (HD/4K)", "Headset (Noise Canceling)", "Speaker System (2.1/5.1)",
        "UPS / Battery Backup (600VA+)", "Surge Protector / Power Strip",
        "Laptop Bag / Backpack", "Sleeve / Protective Case",
        "External HDD / SSD (Backup)", "USB Hub / Type-C Adapter",
        "Privacy Screen Filter", "Kensington Security Lock",
        "Printer (Local USB)", "Printer (Network/Wi-Fi)", "Scanner (Document)",
        "Wireless Presenter / Clicker", "Graphic Tablet / Stylus",
        "Microphone (Desktop/Boom)", "Laptop Stand / Riser"
    )
    val selectedPeripherals = remember { mutableStateMapOf<String, Boolean>().apply {
        peripheralOptions.forEach { put(it, false) }
    } }

    val scanner = remember { GmsBarcodeScanning.getClient(context) }

    fun resetForm() {
        clientName = ""; deviceModel = ""; assetTag = ""; remarks = ""
        checkpointList.forEach { checkpointStates[it] = "No" }
        peripheralOptions.forEach { selectedPeripherals[it] = false }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(SoftBrown.copy(alpha = 0.4f), BaristaCream)))
                    .padding(16.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Asset Config Suite", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                        Text("System Configuration Spread International FZE", style = MaterialTheme.typography.labelSmall, color = EspressoDark, fontWeight = FontWeight.ExtraBold)
                    }
                    IconButton(onClick = { resetForm() }) {
                        Icon(Icons.Default.Refresh, "Reset Form", tint = EspressoDark)
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 120.dp)
        ) {
            item { Spacer(modifier = Modifier.height(8.dp)) }

            // Identification Card
            item {
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MochaMedium.copy(alpha = 0.2f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("IDENTIFICATION", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = EspressoDark)
                        OutlinedTextField(value = clientName, onValueChange = { clientName = it }, label = { Text("Client Entity Name") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                        OutlinedTextField(value = deviceModel, onValueChange = { deviceModel = it }, label = { Text("Hardware Model") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                        
                        OutlinedTextField(
                            value = assetTag,
                            onValueChange = { assetTag = it },
                            label = { Text("Serial / Asset Tag ID") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            trailingIcon = {
                                IconButton(onClick = {
                                    scanner.startScan()
                                        .addOnSuccessListener { barcode ->
                                            assetTag = barcode.rawValue ?: ""
                                        }
                                }) {
                                    Icon(Icons.Default.QrCodeScanner, null, tint = EspressoDark)
                                }
                            }
                        )
                    }
                }
            }

            // Peripherals Card (Checkbox Selection)
            item {
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MochaMedium.copy(alpha = 0.1f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("INCLUDED PERIPHERALS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = EspressoDark)
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        peripheralOptions.chunked(2).forEach { rowItems ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                rowItems.forEach { option ->
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { selectedPeripherals[option] = !(selectedPeripherals[option] ?: false) }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = selectedPeripherals[option] ?: false,
                                            onCheckedChange = { selectedPeripherals[option] = it },
                                            colors = CheckboxDefaults.colors(checkedColor = EspressoDark)
                                        )
                                        Text(option, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Checklist Card
            item {
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MochaMedium.copy(alpha = 0.2f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("TECHNICAL COMPLIANCE CHECKLIST", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = EspressoDark)
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        checkpointList.forEach { checkpoint ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(checkpoint, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf("Yes", "No").forEach { option ->
                                        val isSelected = checkpointStates[checkpoint] == option
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { checkpointStates[checkpoint] = option },
                                            label = { Text(option, fontSize = 10.sp) },
                                            shape = RoundedCornerShape(8.dp),
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = if (option == "Yes") EmeraldSuccess.copy(alpha = 0.2f) else CrimsonDanger.copy(alpha = 0.1f),
                                                selectedLabelColor = if (option == "Yes") EmeraldSuccess else CrimsonDanger
                                            )
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(top = 2.dp), thickness = 0.5.dp, color = MochaMedium.copy(alpha = 0.1f))
                        }
                    }
                }
            }

            // Remarks Card
            item {
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MochaMedium.copy(alpha = 0.2f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ENGINEER REMARKS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = EspressoDark)
                        OutlinedTextField(value = remarks, onValueChange = { remarks = it }, placeholder = { Text("Observations during provisioning...") }, modifier = Modifier.fillMaxWidth(), minLines = 3, shape = RoundedCornerShape(12.dp))
                    }
                }
            }

            // Handover Signature Card
            item {
                var showSignature by remember { mutableStateOf(false) }
                var signatureCaptured by remember { mutableStateOf(false) }
                
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MochaMedium.copy(alpha = 0.2f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("CLIENT ACCEPTANCE", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = EspressoDark)
                        Spacer(modifier = Modifier.height(10.dp))
                        
                        if (!signatureCaptured) {
                            if (!showSignature) {
                                Button(onClick = { showSignature = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = MochaMedium)) {
                                    Icon(Icons.Default.Gesture, null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Sign to Accept Provisioning")
                                }
                            } else {
                                com.globaljvp.ui.components.SignatureCanvas(
                                    onSignatureCaptured = { 
                                        signatureCaptured = true
                                        showSignature = false
                                    },
                                    onClear = { }
                                )
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, null, tint = EmeraldSuccess)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Digital Signature Verified", fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.weight(1f))
                                TextButton(onClick = { signatureCaptured = false }) { Text("Resign", color = Color.Red) }
                            }
                        }
                    }
                }
            }

            // Print Action
            item {
                Button(
                    onClick = {
                        PdfHelper.generateAssetConfigReport(
                            context = context,
                            clientName = clientName,
                            deviceModel = deviceModel,
                            assetTag = assetTag,
                            checkpoints = checkpointList.map { it to (checkpointStates[it] ?: "No") },
                            remarks = remarks,
                            peripherals = selectedPeripherals.filter { it.value }.keys.map { it to "Included" }.toList()
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    enabled = clientName.isNotBlank() && assetTag.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = EspressoDark)
                ) {
                    Icon(Icons.Default.Print, null)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("FINALIZE & EXPORT COMPLIANCE REPORT", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
