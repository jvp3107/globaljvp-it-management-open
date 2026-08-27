package com.globaljvp.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.ContactSupport
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.globaljvp.data.model.CompanyModel
import com.globaljvp.data.model.UserModel
import com.globaljvp.ui.MainViewModel
import com.globaljvp.ui.theme.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.Brush
import com.globaljvp.ui.components.SimpleMapPicker

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CorporateUsersScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val companies by viewModel.companies.collectAsState()
    val corporateUsers by viewModel.corporateUsers.collectAsState()
    val isRefreshing by viewModel.isLoadingUsers.collectAsState()
    val searchQuery by viewModel.corpUserSearchQuery.collectAsState()
    val filteredCompanies by viewModel.filteredCompanies.collectAsState()
    val selectedCompanyForEdit by viewModel.selectedCompanyForEdit.collectAsState()

    var expandedCompany by remember { mutableStateOf<String?>(null) }
    var userForEdit by remember { mutableStateOf<UserModel?>(null) }
    var showFabMenu by remember { mutableStateOf(false) }
    var isRegisterOpen by remember { mutableStateOf(false) }
    var isAddUserOpen by remember { mutableStateOf(false) }
    
    var showMapPickerForRegister by remember { mutableStateOf(false) }
    var showMapPickerForEdit by remember { mutableStateOf(false) }

    val companyUsersMap by viewModel.companyUsersMap.collectAsState()

    val screenWidth = LocalContext.current.resources.configuration.screenWidthDp
    val gridColumns = if (screenWidth > 900) 2 else 1

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            val isDark = isSystemInDarkTheme()
            val gradient = if (isDark) {
                listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surfaceVariant)
            } else {
                listOf(SoftBrown.copy(alpha=0.3f), SoftBeige.copy(alpha=0.2f))
            }
            Box(modifier = Modifier.fillMaxWidth().background(Brush.horizontalGradient(gradient)).padding(horizontal = 16.dp, vertical = 12.dp)) {
                Column {
                    Text("Enterprise Partners", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                    Text("Managed Organizations: ${companies.size}", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp)) {
            Column(modifier = Modifier.fillMaxSize()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setCorpUserSearchQuery(it) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    placeholder = { Text("Search Companies or Domains...", fontSize = 14.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)) },
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true
                )
                
                Spacer(modifier = Modifier.height(14.dp))

                androidx.compose.material3.pulltorefresh.PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = { viewModel.refreshDirectory() },
                    modifier = Modifier.fillMaxSize()
                ) {
                    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                        columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(gridColumns),
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 100.dp)
                    ) {
                        items(filteredCompanies, key = { it.name }) { company ->
                            CompanyCard(
                                company = company,
                                viewModel = viewModel,
                                onEditCompany = { viewModel.openEditCompanyDialog(company) },
                                onDeleteCompany = { viewModel.removeCompany(company.name) },
                                isExpanded = expandedCompany == company.name,
                                onExpandToggle = { expandedCompany = if (expandedCompany == company.name) null else company.name },
                                users = companyUsersMap[company.name] ?: emptyList(),
                                onUserClick = { userForEdit = it }
                            )
                        }
                    }
                }
            }

            if (viewModel.hasPermission("edit.directory")) {
                FloatingActionButton(
                    onClick = { showFabMenu = true },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 80.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Add, null)
                }
            }
        }
    }

    if (showFabMenu) {
        AlertDialog(
            onDismissRequest = { showFabMenu = false },
            confirmButton = { TextButton(onClick = { showFabMenu = false }) { Text("Close") } },
            title = { Text("Organization Management") },
            text = {
                Column {
                    ListItem(headlineContent = { Text("Register New Company") }, leadingContent = { Icon(Icons.Default.AddBusiness, null) }, modifier = Modifier.clickable { isRegisterOpen = true; showFabMenu = false })
                    ListItem(headlineContent = { Text("Provision New User") }, leadingContent = { Icon(Icons.Default.PersonAdd, null) }, modifier = Modifier.clickable { isAddUserOpen = true; showFabMenu = false })
                }
            }
        )
    }

    if (isRegisterOpen) {
        RegisterCompanyDialog(
            onDismiss = { isRegisterOpen = false },
            onSubmit = { n, a, d, p, c, w, nt, lat, lng -> 
                viewModel.registerCompany(n, a, d, p, c, w, nt, lat, lng)
                isRegisterOpen = false
            }
        )
    }

    if (isAddUserOpen) {
        AddCorporateUserDialog(
            onDismiss = { isAddUserOpen = false },
            onSubmit = { e, p, c, n, ph, r, m ->
                viewModel.createCorporateUser(e, p, c, n, ph, r, m)
                isAddUserOpen = false
            }
        )
    }

    if (selectedCompanyForEdit != null) {
        EditCompanyDialog(
            company = selectedCompanyForEdit!!,
            onDismiss = { viewModel.closeEditCompanyDialog() },
            onSave = { n, a, d, p, c, w, nt, lat, lng ->
                viewModel.updateCompany(n, a, d, p, c, w, nt, lat, lng)
            }
        )
    }
    
    if (userForEdit != null) {
        EditCorporateUserDialog(
            user = userForEdit!!,
            viewModel = viewModel,
            onDismiss = { userForEdit = null },
            onSave = { email, name, phone, role, company, manager ->
                viewModel.updateCorporateUserProfile(email, name, phone, role, company, manager)
                userForEdit = null
            },
            onDelete = { email ->
                viewModel.deleteUser(email, isCorporate = true)
                userForEdit = null
            }
        )
    }
}

@Composable
fun CompanyCard(
    company: CompanyModel,
    viewModel: MainViewModel,
    onEditCompany: () -> Unit,
    onDeleteCompany: () -> Unit,
    isExpanded: Boolean,
    onExpandToggle: () -> Unit,
    users: List<UserModel>,
    onUserClick: (UserModel) -> Unit
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth().clickable { onExpandToggle() },
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                    Text(company.name.take(1).uppercase(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer, fontSize = 14.sp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(company.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text(company.domain, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                }
                Icon(if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null, modifier = Modifier.size(20.dp))
            }

            if (isExpanded) {
                Spacer(modifier = Modifier.height(16.dp))
                
                // RESTORED: Full Company Details
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DetailLine(Icons.Default.LocationOn, company.address)
                    DetailLine(Icons.Default.Phone, company.phone)
                    DetailLine(Icons.Default.Language, company.website)
                    DetailLine(Icons.AutoMirrored.Filled.ContactSupport, "IT Contact: ${company.itContact}")
                }
                
                Spacer(modifier = Modifier.height(12.dp))
                Text("Assigned Users (${users.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                
                users.forEach { user ->
                    ListItem(
                        headlineContent = { Text(user.name, fontWeight = FontWeight.Medium) },
                        supportingContent = { Text(user.role) },
                        leadingContent = { Icon(Icons.Default.Person, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.clickable { onUserClick(user) }
                    )
                }
                
                Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                    if (viewModel.hasPermission("edit.directory")) {
                        TextButton(onClick = onEditCompany) { Text("Profiles & Edit") }
                    }
                    if (viewModel.hasPermission("delete.directory")) {
                        TextButton(onClick = onDeleteCompany, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text("Remove") }
                    }
                }
            }
        }
    }
}

@Composable
fun DetailLine(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    if (text.isBlank()) return
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, modifier = Modifier.size(14.dp), tint = SlateMuted)
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterCompanyDialog(onDismiss: () -> Unit, onSubmit: (String, String, String, String, String, String, String, Double?, Double?) -> Unit) {
    var name by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var domain by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var itContact by remember { mutableStateOf("") }
    var website by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var lat by remember { mutableStateOf<Double?>(null) }
    var lng by remember { mutableStateOf<Double?>(null) }
    
    var showMapPicker by remember { mutableStateOf(false) }

    if (showMapPicker) {
        SimpleMapPicker(
            onLocationSelected = { lt, lg, addr ->
                lat = lt; lng = lg
                if (addr.isNotBlank()) address = addr
                showMapPicker = false
            },
            onDismiss = { showMapPicker = false }
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.widthIn(max = 800.dp).fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Register Enterprise Partner", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Company Name *") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = domain, onValueChange = { domain = it }, label = { Text("Corporate Domain") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("HQ Address") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    IconButton(onClick = { showMapPicker = true }) { Icon(Icons.Default.LocationOn, null, tint = MaterialTheme.colorScheme.primary) }
                }

                OutlinedTextField(value = itContact, onValueChange = { itContact = it }, label = { Text("IT Contact Person") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Contact Phone") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = website, onValueChange = { website = it }, label = { Text("Official Website") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes / Service Level") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(onClick = { onSubmit(name, address, domain, phone, itContact, website, notes, lat, lng) }, enabled = name.isNotBlank()) { Text("Register") }
                }
            }
        }
    }
}

@Composable
fun EditCompanyDialog(company: CompanyModel, onDismiss: () -> Unit, onSave: (String, String, String, String, String, String, String, Double?, Double?) -> Unit) {
    var name by remember { mutableStateOf(company.name) }
    var address by remember { mutableStateOf(company.address) }
    var domain by remember { mutableStateOf(company.domain) }
    var phone by remember { mutableStateOf(company.phone) }
    var itContact by remember { mutableStateOf(company.itContact) }
    var website by remember { mutableStateOf(company.website) }
    var notes by remember { mutableStateOf(company.notes) }
    var lat by remember { mutableStateOf(company.latitude?.toDoubleOrNull()) }
    var lng by remember { mutableStateOf(company.longitude?.toDoubleOrNull()) }
    
    var showMapPicker by remember { mutableStateOf(false) }

    if (showMapPicker) {
        SimpleMapPicker(
            onLocationSelected = { lt, lg, addr ->
                lat = lt; lng = lg
                if (addr.isNotBlank()) address = addr
                showMapPicker = false
            },
            onDismiss = { showMapPicker = false }
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.widthIn(max = 800.dp).fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Update Company Profile", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), readOnly = true)
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    IconButton(onClick = { showMapPicker = true }) { Icon(Icons.Default.LocationOn, null, tint = MaterialTheme.colorScheme.primary) }
                }

                OutlinedTextField(value = domain, onValueChange = { domain = it }, label = { Text("Domain") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = itContact, onValueChange = { itContact = it }, label = { Text("IT Contact") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = website, onValueChange = { website = it }, label = { Text("Website") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(onClick = { onSave(name, address, domain, phone, itContact, website, notes, lat, lng) }) { Text("Save Changes") }
                }
            }
        }
    }
}

@Composable
fun AddCorporateUserDialog(onDismiss: () -> Unit, onSubmit: (String, String, String, String, String, String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var company by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("Client") }
    var manager by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.widthIn(max = 800.dp).fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Provision Corporate User", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Work Email") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = company, onValueChange = { company = it }, label = { Text("Organization") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = manager, onValueChange = { manager = it }, label = { Text("Reporting Manager") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(onClick = { onSubmit(email, "PASS", company, name, phone, role, manager) }, enabled = name.isNotBlank() && email.isNotBlank()) { Text("Provision") }
                }
            }
        }
    }
}

@Composable
fun EditCorporateUserDialog(
    user: UserModel,
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String) -> Unit,
    onDelete: (String) -> Unit
) {
    var name by remember { mutableStateOf(user.name) }
    var phone by remember { mutableStateOf(user.phone) }
    var role by remember { mutableStateOf(user.role) }
    var company by remember { mutableStateOf(user.company) }
    var manager by remember { mutableStateOf(user.manager) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.widthIn(max = 800.dp).fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Edit Corporate User", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text("Role") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = manager, onValueChange = { manager = it }, label = { Text("Manager") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Button(
                    onClick = { viewModel.resetCorporateUserPassword(user.email) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer)
                ) {
                    Icon(Icons.Default.LockReset, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Auto-Generate Reset Link")
                }
                
                Button(
                    onClick = { viewModel.resendUserInvitation(user.name, user.email) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
                ) {
                    Icon(Icons.Default.Email, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Resend Welcome Email")
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { onDelete(user.email) }, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text("Delete") }
                    Spacer(Modifier.weight(1f) )
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(onClick = { onSave(user.email, name, phone, role, company, manager) }) { Text("Save") }
                }
            }
        }
    }
}
