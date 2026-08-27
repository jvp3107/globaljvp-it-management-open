package com.globaljvp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportTicketReportDialog(
    companies: List<String>,
    onDismiss: () -> Unit,
    onExport: (String, String, String, String, String) -> Unit
) {
    var selectedCompany by remember { mutableStateOf("ALL") }
    var selectedDate by remember { mutableStateOf("ALL") }
    var customDateVal by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf("ALL") }
    var selectedPriority by remember { mutableStateOf("ALL") }
    var selectedFormat by remember { mutableStateOf("PDF") }
    
    val dates = listOf("ALL", "Today", "Last 7 Days", "Last 15 Days", "Last 30 Days", "Custom Date")
    val statuses = listOf("ALL", "Open", "In Progress", "Resolved", "Closed")
    val priorities = listOf("ALL", "Critical", "High", "Medium", "Low")
    val formats = listOf("PDF", "CSV")

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Enterprise Report Configuration", style = MaterialTheme.typography.titleLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                
                // Company Filter
                FilterDropdown("Client / Company", selectedCompany, companies + "ALL") { selectedCompany = it }
                
                // Date Filter
                FilterDropdown("Time Range", selectedDate, dates) { selectedDate = it }
                
                if (selectedDate == "Custom Date") {
                    OutlinedTextField(
                        value = customDateVal,
                        onValueChange = { customDateVal = it },
                        label = { Text("Enter Date (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp)
                    )
                }
                
                // Priority Filter
                FilterDropdown("Priority Level", selectedPriority, priorities) { selectedPriority = it }

                // Status Filter
                FilterDropdown("Incident Status", selectedStatus, statuses) { selectedStatus = it }

                // Format selection
                Text("Output Format", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    formats.forEach { f ->
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            RadioButton(selected = selectedFormat == f, onClick = { selectedFormat = f })
                            Text(f, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = { 
                            val finalDate = if (selectedDate == "Custom Date") "Custom: $customDateVal" else selectedDate
                            onExport(selectedCompany, finalDate, selectedStatus, selectedPriority, selectedFormat) 
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Generate Report")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterDropdown(label: String, selected: String, options: List<String>, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
            shape = RoundedCornerShape(8.dp)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { opt ->
                DropdownMenuItem(text = { Text(opt) }, onClick = { onSelect(opt); expanded = false })
            }
        }
    }
}
