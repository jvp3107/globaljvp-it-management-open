package com.globaljvp.ui.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@Composable
fun DocumentViewerDialog(
    uri: Uri? = null,
    url: String? = null,
    onDismiss: () -> Unit
) {
    val displayName = uri?.lastPathSegment ?: url?.substringAfterLast("/") ?: "Attachment"
    val isImage = (uri?.toString() ?: url ?: "").let { 
        it.contains(".jpg", true) || it.contains(".png", true) || it.contains(".jpeg", true) || it.contains("image", true)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Attachment Viewer") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("File: $displayName", style = MaterialTheme.typography.labelSmall)
                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(400.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.DarkGray),
                    contentAlignment = Alignment.Center
                ) {
                    if (isImage) {
                        AsyncImage(
                            model = uri ?: url,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(64.dp), tint = Color.White)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No Preview Available for this file type", color = Color.White, style = MaterialTheme.typography.bodySmall)
                            Text(displayName, color = Color.Gray, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
