package com.globaljvp.ui.screens

import androidx.compose.material3.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.globaljvp.data.model.AdminUser
import com.globaljvp.ui.MainViewModel
import com.globaljvp.ui.theme.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import android.widget.Toast

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileDialog(
    user: AdminUser?,
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    if (user == null) return
    val context = LocalContext.current
    
    var editableName by remember { mutableStateOf(user.name) }
    var isEditing by remember { mutableStateOf(false) }

    var showPasswordChange by remember { mutableStateOf(false) }
    var newPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    
    var strengthScore by remember { mutableStateOf(0) }
    var strengthColor by remember { mutableStateOf(Color.Gray) }
    var strengthText by remember { mutableStateOf("") }
    
    LaunchedEffect(newPassword) {
        var score = 0
        if (newPassword.length >= 8) score++
        if (newPassword.any { it.isUpperCase() }) score++
        if (newPassword.any { it.isDigit() }) score++
        if (newPassword.any { !it.isLetterOrDigit() }) score++
        
        strengthScore = score
        when (score) {
            0, 1 -> { strengthColor = CrimsonDanger; strengthText = "Weak" }
            2, 3 -> { strengthColor = AmberWarning; strengthText = "Fair" }
            4 -> { strengthColor = EmeraldSuccess; strengthText = "Strong" }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background.copy(alpha = 0.6f)
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Surface(
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = 720.dp) // Professional centered layout for large displays
                        .fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Scaffold(
                        topBar = {
                            CenterAlignedTopAppBar(
                                title = { Text("MY PROFILE", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, letterSpacing = 1.sp) },
                                navigationIcon = {
                                    IconButton(onClick = onDismiss) {
                                        Icon(Icons.Default.Close, contentDescription = "Close")
                                    }
                                },
                                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    titleContentColor = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    ) { innerPadding ->
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .padding(horizontal = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                            contentPadding = PaddingValues(top = 16.dp, bottom = 40.dp)
                        ) {
                            // Identity Specification Section
                            item {
                                OutlinedCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(24.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                ) {
                                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text("Identity Specification", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                                            TextButton(onClick = { 
                                                if (isEditing) {
                                                    viewModel.updateMyProfile(editableName, "")
                                                    isEditing = false
                                                } else {
                                                    isEditing = true
                                                }
                                            }) {
                                                Text(if (isEditing) "SAVE" else "EDIT")
                                            }
                                        }

                                        if (isEditing) {
                                            OutlinedTextField(
                                                value = editableName,
                                                onValueChange = { editableName = it },
                                                label = { Text("Display Name") },
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(12.dp),
                                                leadingIcon = { Icon(Icons.Default.Person, null, modifier = Modifier.size(20.dp)) }
                                            )
                                        } else {
                                            ProfileInfoRow(Icons.Default.Person, "Full Name", user.name)
                                            ProfileInfoRow(Icons.Default.Email, "Work Email", user.email)
                                        }
                                    }
                                }
                            }

                            // Security Clearance Section
                            item {
                                OutlinedCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(24.dp),
                                    colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.1f))
                                ) {
                                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                        Text("Security Clearance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.secondary)
                                        
                                        ProfileInfoRow(Icons.Default.Badge, "Assigned Role", user.role.title, color = user.role.color)
                                        ProfileInfoRow(Icons.Default.Business, "Authorized Organization", user.company)
                                        
                                        Surface(
                                            color = if (user.is2FaVerified) EmeraldSuccess.copy(alpha = 0.1f) else MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = if (user.is2FaVerified) Icons.Default.VerifiedUser else Icons.Default.GppBad,
                                                    contentDescription = null,
                                                    tint = if (user.is2FaVerified) EmeraldSuccess else MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(10.dp))
                                                Text(
                                                    text = if (user.is2FaVerified) "2FA Security Verified" else "2FA Verification Required",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (user.is2FaVerified) EmeraldSuccess else MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Credentials Section
                            item {
                                OutlinedCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(24.dp)
                                ) {
                                    Column(modifier = Modifier.padding(20.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.VpnKey, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Text("Credentials", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                            }
                                            TextButton(onClick = { showPasswordChange = !showPasswordChange }) {
                                                Text(if (showPasswordChange) "CANCEL" else "CHANGE")
                                            }
                                        }
                                        
                                        if (showPasswordChange) {
                                            Spacer(modifier = Modifier.height(16.dp))
                                            OutlinedTextField(
                                                value = newPassword,
                                                onValueChange = { newPassword = it },
                                                label = { Text("New Secure Password") },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth(),
                                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                                shape = RoundedCornerShape(12.dp),
                                                trailingIcon = {
                                                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                                        Icon(if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff, null)
                                                    }
                                                }
                                            )
                                            if (newPassword.isNotEmpty()) {
                                                Spacer(modifier = Modifier.height(12.dp))
                                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                                    Text("Strength: $strengthText", style = MaterialTheme.typography.labelSmall, color = strengthColor, modifier = Modifier.weight(1f))
                                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Box(modifier = Modifier.height(4.dp).width(24.dp).clip(CircleShape).background(if (strengthScore >= 1) strengthColor else MaterialTheme.colorScheme.outlineVariant))
                                                        Box(modifier = Modifier.height(4.dp).width(24.dp).clip(CircleShape).background(if (strengthScore >= 2) strengthColor else MaterialTheme.colorScheme.outlineVariant))
                                                        Box(modifier = Modifier.height(4.dp).width(24.dp).clip(CircleShape).background(if (strengthScore >= 3) strengthColor else MaterialTheme.colorScheme.outlineVariant))
                                                        Box(modifier = Modifier.height(4.dp).width(24.dp).clip(CircleShape).background(if (strengthScore >= 4) strengthColor else MaterialTheme.colorScheme.outlineVariant))
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(16.dp))
                                                Button(
                                                    onClick = { 
                                                        viewModel.updateItStaffProfile(user.email, user.name, "", user.role.name, user.company, "Self-Update", newPassword)
                                                        showPasswordChange = false; newPassword = ""
                                                        Toast.makeText(context, "Password updated successfully", Toast.LENGTH_SHORT).show()
                                                    },
                                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                                    enabled = strengthScore >= 2,
                                                    shape = RoundedCornerShape(12.dp)
                                                ) {
                                                    Text("COMMIT NEW PASSWORD", fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Logout Button
                            item {
                                Button(
                                    onClick = { 
                                        viewModel.logout()
                                        onDismiss()
                                    },
                                    modifier = Modifier.fillMaxWidth().height(56.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ExitToApp, null)
                                    Spacer(Modifier.width(10.dp))
                                    Text("TERMINATE SESSION", fontWeight = FontWeight.Black, fontSize = 16.sp)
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
fun ProfileInfoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String, color: Color = MaterialTheme.colorScheme.onSurface) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(36.dp).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha=0.5f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = SlateMuted, fontWeight = FontWeight.Bold)
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = color)
        }
    }
}
