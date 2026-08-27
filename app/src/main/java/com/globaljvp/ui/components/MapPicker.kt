package com.globaljvp.ui.components

import android.location.Address
import android.location.Geocoder
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.globaljvp.ui.theme.BaristaCream
import com.globaljvp.ui.theme.EspressoDark
import com.globaljvp.ui.theme.SlateMuted
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun SimpleMapPicker(
    onLocationSelected: (Double, Double, String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    val defaultPos = LatLng(25.2048, 55.2708)
    
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(defaultPos, 12f)
    }
    
    var markerPos by remember { mutableStateOf(defaultPos) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var searchResults by remember { mutableStateOf<List<Address>>(emptyList()) }
    
    // Caching the selected address string to avoid redundant reverse lookups
    var selectedAddressString by remember { mutableStateOf("") }

    val mapProperties by remember { mutableStateOf(MapProperties(isMyLocationEnabled = false)) }
    val uiSettings by remember { mutableStateOf(MapUiSettings(zoomControlsEnabled = true, myLocationButtonEnabled = false)) }

    val performSearch = {
        if (searchQuery.isNotBlank() && !isSearching) {
            isSearching = true
            scope.launch(Dispatchers.IO) {
                try {
                    if (!Geocoder.isPresent()) {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "Search service unavailable. Google Play Services required.", Toast.LENGTH_LONG).show()
                        }
                    } else {
                        val geocoder = Geocoder(context, Locale.getDefault())
                        @Suppress("DEPRECATION")
                        val addresses = try { 
                            geocoder.getFromLocationName(searchQuery, 5) 
                        } catch(e: Exception) { null }
                        
                        withContext(Dispatchers.Main) {
                            if (addresses != null && addresses.isNotEmpty()) {
                                searchResults = addresses
                                // Animate to first result automatically
                                val first = addresses[0]
                                val newLatLng = LatLng(first.latitude, first.longitude)
                                markerPos = newLatLng
                                selectedAddressString = (0..first.maxAddressLineIndex).joinToString(", ") { first.getAddressLine(it) }
                                cameraPositionState.animate(
                                    CameraUpdateFactory.newLatLngZoom(newLatLng, 16f),
                                    1000
                                )
                            } else {
                                val errorMsg = if (addresses == null) "Network error during search" else "Location not found: '$searchQuery'"
                                Toast.makeText(context, errorMsg, Toast.LENGTH_LONG).show()
                                searchResults = emptyList()
                            }
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Search Error: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                    }
                } finally {
                    withContext(Dispatchers.Main) { isSearching = false }
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.9f),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header with Search
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        "Site Location Finder",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { 
                            searchQuery = it 
                            if (it.isBlank()) {
                                searchResults = emptyList()
                                selectedAddressString = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search city, area or street...") },
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.primary) },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { 
                                        searchQuery = ""
                                        searchResults = emptyList()
                                        selectedAddressString = ""
                                    }) {
                                        Icon(Icons.Default.Clear, null, modifier = Modifier.size(20.dp))
                                    }
                                }
                                if (isSearching) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                } else {
                                    IconButton(onClick = performSearch) {
                                        Icon(Icons.Default.Search, null)
                                    }
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { performSearch() }),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )
                    
                    // Search Results List Overlay
                    if (searchResults.isNotEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp).heightIn(max = 200.dp),
                            shape = RoundedCornerShape(12.dp),
                            elevation = CardDefaults.cardElevation(4.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            LazyColumn {
                                items(searchResults) { addr ->
                                    val fullAddr = (0..addr.maxAddressLineIndex).joinToString(", ") { addr.getAddressLine(it) }
                                    ListItem(
                                        headlineContent = { Text(fullAddr, fontSize = 12.sp, maxLines = 2) },
                                        modifier = Modifier.clickable {
                                            val newPos = LatLng(addr.latitude, addr.longitude)
                                            markerPos = newPos
                                            selectedAddressString = fullAddr
                                            scope.launch {
                                                cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(newPos, 17f))
                                            }
                                            searchResults = emptyList() 
                                        }
                                    )
                                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                }

                // Map Content
                Box(modifier = Modifier.weight(1f).padding(horizontal = 16.dp)) {
                    GoogleMap(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(24.dp)),
                        cameraPositionState = cameraPositionState,
                        onMapClick = { 
                            markerPos = it
                            selectedAddressString = "" // Reset cached address on manual tap
                            searchResults = emptyList() 
                        },
                        properties = mapProperties,
                        uiSettings = uiSettings
                    ) {
                        Marker(
                            state = MarkerState(position = markerPos),
                            title = "Technical Target Site",
                            snippet = "Confirm coordinates for audit"
                        )
                    }
                    
                    FloatingActionButton(
                        onClick = {
                            scope.launch {
                                cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(markerPos, 16f))
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .size(40.dp),
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = EspressoDark,
                        shape = CircleShape,
                        elevation = FloatingActionButtonDefaults.elevation(2.dp)
                    ) {
                        Icon(Icons.Default.MyLocation, null, modifier = Modifier.size(20.dp))
                    }
                }

                // Footer Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "Coordinates",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted
                        )
                        Text(
                            "${String.format(Locale.US, "%.5f", markerPos.latitude)}, ${String.format(Locale.US, "%.5f", markerPos.longitude)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row {
                        TextButton(onClick = onDismiss) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        
                        var isConfirming by remember { mutableStateOf(false) }
                        Button(
                            onClick = {
                                if (selectedAddressString.isNotBlank()) {
                                    // Use cached address if available
                                    onLocationSelected(markerPos.latitude, markerPos.longitude, selectedAddressString)
                                } else {
                                    // Fallback to reverse geocoding if manually tapped
                                    isConfirming = true
                                    scope.launch(Dispatchers.IO) {
                                        val geocoder = Geocoder(context, Locale.getDefault())
                                        @Suppress("DEPRECATION")
                                        val addressList = try {
                                            geocoder.getFromLocation(markerPos.latitude, markerPos.longitude, 1)
                                        } catch (e: Exception) { null }
                                        
                                        val addressString = if (addressList != null && addressList.isNotEmpty()) {
                                            val addr = addressList[0]
                                            (0..addr.maxAddressLineIndex).joinToString(", ") { addr.getAddressLine(it) }
                                        } else {
                                            ""
                                        }
                                        
                                        withContext(Dispatchers.Main) {
                                            onLocationSelected(markerPos.latitude, markerPos.longitude, addressString)
                                            isConfirming = false
                                        }
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            enabled = !isConfirming
                        ) {
                            if (isConfirming) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                            else Text("Confirm Site")
                        }
                    }
                }
            }
        }
    }
}
