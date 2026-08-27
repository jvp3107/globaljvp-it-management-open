package com.globaljvp.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.globaljvp.data.model.AdminRole
import com.globaljvp.data.model.AdminUser
import com.globaljvp.data.model.ApiKeyConfig
import com.globaljvp.data.model.CompanyModel
import com.globaljvp.data.model.MetricHistoryPoint
import com.globaljvp.data.model.PlatformSettings
import com.globaljvp.data.model.ServerNode
import com.globaljvp.data.model.SystemAlert
import com.globaljvp.data.model.Ticket
import com.globaljvp.data.model.UserModel
import com.globaljvp.data.model.WebhookConfig
import com.globaljvp.data.repository.ItOpsRepository
import com.globaljvp.data.session.SessionManager
import com.globaljvp.ui.theme.AmberWarning
import com.globaljvp.ui.theme.CrimsonDanger
import com.globaljvp.ui.theme.EmeraldSuccess
import androidx.compose.ui.graphics.Color
import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.ui.graphics.vector.ImageVector
import android.net.Uri
import com.globaljvp.data.network.ApiClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.LocalDateTime
import java.time.Duration
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppNavTab(val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    DASHBOARD("Dashboard", androidx.compose.material.icons.Icons.Default.Dashboard),
    CLIENT_VISIT("Client Visit", androidx.compose.material.icons.Icons.Default.AddLocationAlt),
    CORPORATE_USERS("Directory", androidx.compose.material.icons.Icons.Default.SupervisorAccount),
    IT_STAFF("IT Staff", androidx.compose.material.icons.Icons.Default.AdminPanelSettings),
    TICKETS("Incident Queue", androidx.compose.material.icons.Icons.AutoMirrored.Filled.Assignment),
    ASSET_CONFIG("Asset Config", androidx.compose.material.icons.Icons.Default.Computer),
    SETTINGS("Governance", androidx.compose.material.icons.Icons.Default.Settings)
}

enum class ThemeMode { SYSTEM, LIGHT, DARK }

@OptIn(FlowPreview::class)
class MainViewModel(
    private val repository: ItOpsRepository = ItOpsRepository()
) : ViewModel() {

    private var sessionManager: SessionManager? = null
    private val _isSessionRestored = MutableStateFlow(false)
    val isSessionRestored: StateFlow<Boolean> = _isSessionRestored.asStateFlow()

    val isDatabaseConnected: StateFlow<Boolean> = repository.isDatabaseConnected

    fun initSession(context: Context) {
        if (sessionManager != null) return
        sessionManager = SessionManager(context)
        viewModelScope.launch {
            sessionManager?.userSession?.collect { session ->
                val email = session["email"] as? String
                val name = session["name"] as? String
                val roleStr = session["role"] as? String
                val company = session["company"] as? String
                val token = session["token"] as? String
                val isLoggedOut = session["is_logged_out"] as? Boolean ?: false

                if (email != null && name != null && roleStr != null && company != null && token != null) {
                    if (repository.currentUser.value == null) {
                        val parsedRole = try {
                            AdminRole.valueOf(roleStr)
                        } catch (e: Exception) {
                            AdminRole.IT_SUPPORT
                        }
                        repository.restoreSession(AdminUser(
                            id = "RESTORED",
                            email = email,
                            name = name,
                            role = parsedRole,
                            company = company,
                            token = token,
                            is2FaVerified = true
                        ))
                    }
                } else if (!isLoggedOut && repository.currentUser.value == null) {
                    // Fresh Installation: Auto-login with default credentials
                    // Verify database link first
                    testDatabaseConnection()
                    // Dispatch Login Sequence
                    login("vaibhav@globaljvp.com", "Jinu@#3107")
                }

                val vCompany = session["visit_company"] as? String
                val vTimeIn = session["visit_time_in"] as? String
                val vSegments = session["visit_segments"] as? String
                val vStarted = session["is_visit_started"] as? Boolean ?: false
                
                // Extra fields
                _visitAddress.value = session["visit_address"] as? String ?: ""
                _visitLat.value = session["visit_lat"] as? String ?: ""
                _visitLng.value = session["visit_lng"] as? String ?: ""
                _visitPhone.value = session["visit_phone"] as? String ?: ""
                _visitContact.value = session["visit_contact"] as? String ?: ""
                _visitOcr.value = session["visit_ocr"] as? String ?: ""

                val savedTheme = session["theme_mode"] as? String
                if (savedTheme != null) {
                    try {
                        _themeMode.value = ThemeMode.valueOf(savedTheme)
                    } catch (e: Exception) {
                        _themeMode.value = ThemeMode.LIGHT
                    }
                }

                if (vStarted) {
                    _isVisitStarted.value = true
                    _visitCompanyName.value = vCompany ?: ""
                    _visitTimeIn.value = vTimeIn ?: ""
                    if (vSegments != null) {
                        try {
                            val array = org.json.JSONArray(vSegments)
                            val list = mutableListOf<com.globaljvp.data.model.VisitSegment>()
                            for (i in 0 until array.length()) {
                                val obj = array.getJSONObject(i)
                                list.add(com.globaljvp.data.model.VisitSegment(
                                    timeIn = obj.getString("timeIn"),
                                    timeOut = obj.getString("timeOut"),
                                    durationMs = obj.getLong("durationMs")
                                ))
                            }
                            _visitSegments.value = list
                        } catch (e: Exception) {}
                    }
                }

                _isSessionRestored.value = true
            }
        }
        
        // FORCED RESTORE: Ensure UI is never stuck on splash
        viewModelScope.launch {
            kotlinx.coroutines.delay(3000) 
            if (!_isSessionRestored.value) {
                _isSessionRestored.value = true
                android.util.Log.e("GJVP_BOOT", "Emergency session restoration triggered due to DataStore timeout")
            }
        }
    }

    // Current Navigation Tab
    private val _currentTab = MutableStateFlow(AppNavTab.DASHBOARD)
    val currentTab: StateFlow<AppNavTab> = _currentTab.asStateFlow()

    // Auth & Role
    val currentUser: StateFlow<AdminUser?> = repository.currentUser

    // UI Theme Mode (Default to LIGHT for Enterprise Feel)
    private val _themeMode = MutableStateFlow(ThemeMode.LIGHT)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    // Corporate Users & IT Staff Directory
    val corporateUsers: StateFlow<List<UserModel>> = repository.corporateUsers
    val itStaffUsers: StateFlow<List<UserModel>> = repository.itStaffUsers
    val registeredCompanies: StateFlow<List<String>> = repository.registeredCompanies
    val companies: StateFlow<List<CompanyModel>> = repository.companies


    val platformSettings: StateFlow<PlatformSettings> = repository.platformSettings
    val isLoadingUsers: StateFlow<Boolean> = repository.isLoadingUsers
    val actionStatusMessage: StateFlow<String?> = repository.actionStatusMessage

    // Corporate User Search and Filtering
    private val _corpUserSearchQuery = MutableStateFlow("")
    val corpUserSearchQuery: StateFlow<String> = _corpUserSearchQuery.asStateFlow()

    private val _corpCompanyFilter = MutableStateFlow("ALL")
    val corpCompanyFilter: StateFlow<String> = _corpCompanyFilter.asStateFlow()

    private val _corpRoleFilter = MutableStateFlow("ALL") // "ALL", "Approver", "Client"
    val corpRoleFilter: StateFlow<String> = _corpRoleFilter.asStateFlow()

    val filteredCompanies = kotlinx.coroutines.flow.combine(
        companies,
        _corpUserSearchQuery.debounce(300L)
    ) { list, query ->
        if (query.isBlank()) {
            list
        } else {
            list.filter {
                it.name.contains(query, ignoreCase = true) ||
                (it.address ?: "").contains(query, ignoreCase = true) ||
                (it.domain ?: "").contains(query, ignoreCase = true)
            }
        }
    }.stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.Lazily, emptyList())


    val filteredCorporateUsers = kotlinx.coroutines.flow.combine(
        corporateUsers,
        _corpUserSearchQuery.debounce(300L),
        _corpCompanyFilter,
        _corpRoleFilter
    ) { users, query, company, role ->
        users.filter { user ->
            val matchesQuery = query.isBlank() ||
                    user.name.contains(query, ignoreCase = true) ||
                    user.email.contains(query, ignoreCase = true) ||
                    user.phone.contains(query, ignoreCase = true) ||
                    user.manager.contains(query, ignoreCase = true) ||
                    user.company.contains(query, ignoreCase = true)

            val matchesCompany = company == "ALL" || user.company.equals(company, ignoreCase = true)
            val matchesRole = role == "ALL" || user.role.equals(role, ignoreCase = true)

            matchesQuery && matchesCompany && matchesRole
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // IT Staff Search and Filtering
    private val _itStaffSearchQuery = MutableStateFlow("")
    val itStaffSearchQuery: StateFlow<String> = _itStaffSearchQuery.asStateFlow()

    val filteredItStaffUsers = kotlinx.coroutines.flow.combine(
        itStaffUsers,
        _itStaffSearchQuery.debounce(300L)
    ) { staff, query ->
        staff.filter { user ->
            query.isBlank() ||
                    user.name.contains(query, ignoreCase = true) ||
                    user.email.contains(query, ignoreCase = true) ||
                    user.role.contains(query, ignoreCase = true) ||
                    user.company.contains(query, ignoreCase = true)
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Modal / Dialog States for User Management
    private val _isAddCorporateUserOpen = MutableStateFlow(false)
    val isAddCorporateUserOpen: StateFlow<Boolean> = _isAddCorporateUserOpen.asStateFlow()

    private val _isAddItStaffOpen = MutableStateFlow(false)
    val isAddItStaffOpen: StateFlow<Boolean> = _isAddItStaffOpen.asStateFlow()

    private val _selectedUserForEdit = MutableStateFlow<UserModel?>(null)
    val selectedUserForEdit: StateFlow<UserModel?> = _selectedUserForEdit.asStateFlow()

    private val _isRegisterCompanyOpen = MutableStateFlow(false)
    val isRegisterCompanyOpen: StateFlow<Boolean> = _isRegisterCompanyOpen.asStateFlow()

    // Infrastructure & Alert Data
    val metricsHistory: StateFlow<List<MetricHistoryPoint>> = repository.metricsHistory
    val serverNodes: StateFlow<List<ServerNode>> = repository.serverNodes
    val activeAlerts: StateFlow<List<SystemAlert>> = repository.activeAlerts
    // Ticket State
    val tickets: StateFlow<List<Ticket>> = repository.tickets
    val isLoadingTickets: StateFlow<Boolean> = repository.isLoadingTickets

    // Ticket Filters
    private val _ticketStatusFilter = MutableStateFlow("ALL")
    val ticketStatusFilter: StateFlow<String> = _ticketStatusFilter.asStateFlow()
    
    private val _ticketPriorityFilter = MutableStateFlow("ALL")
    val ticketPriorityFilter: StateFlow<String> = _ticketPriorityFilter.asStateFlow()
    
    private val _ticketDateFilter = MutableStateFlow("ALL")
    val ticketDateFilter: StateFlow<String> = _ticketDateFilter.asStateFlow()

    var currentTicketPage = 1
    var isLastTicketPage = false

    private val _ticketSearchQuery = MutableStateFlow("")
    val ticketSearchQuery: StateFlow<String> = _ticketSearchQuery.asStateFlow()

    val filteredTickets = kotlinx.coroutines.flow.combine(
        tickets,
        _ticketStatusFilter,
        _ticketPriorityFilter,
        _ticketDateFilter,
        _ticketSearchQuery.debounce(300L)
    ) { ticketList, status, priority, dateFilter, query ->
        ticketList.filter { t ->
            val matchesStatus = if (status.equals("ALL", ignoreCase = true)) {
                true
            } else if (status.equals("Open", ignoreCase = true)) {
                !t.status.equals("Resolved", ignoreCase = true) && !t.status.equals("Closed", ignoreCase = true) && !t.status.equals("In Progress", ignoreCase = true)
            } else if (status.equals("Resolved", ignoreCase = true)) {
                t.status.equals("Resolved", ignoreCase = true) || t.status.equals("Closed", ignoreCase = true)
            } else {
                t.status.equals(status, ignoreCase = true)
            }
            val matchesPriority = priority.equals("ALL", ignoreCase = true) || t.priority.equals(priority, ignoreCase = true)
            val matchesQuery = query.isEmpty() ||
                    t.subject.contains(query, ignoreCase = true) ||
                    t.name.contains(query, ignoreCase = true) ||
                    t.company.contains(query, ignoreCase = true) ||
                    t.category.contains(query, ignoreCase = true) ||
                    t.id.contains(query, ignoreCase = true)
            
            val matchesDate = if (dateFilter.equals("ALL", ignoreCase = true)) true else {
                try {
                    // Normalize the input date (e.g., "2026-08-20", "2026-08-20 14:30")
                    val dateOnly = t.date.take(10) // Grab just YYYY-MM-DD
                    val ticketDate = java.time.LocalDate.parse(dateOnly)
                    val today = java.time.LocalDate.now()
                    
                    when {
                        dateFilter.equals("Today", ignoreCase = true) -> ticketDate.isEqual(today)
                        dateFilter.equals("Past 7 Days", ignoreCase = true) -> ticketDate.isAfter(today.minusDays(7)) || ticketDate.isEqual(today.minusDays(7))
                        dateFilter.equals("Past 30 Days", ignoreCase = true) -> ticketDate.isAfter(today.minusDays(30)) || ticketDate.isEqual(today.minusDays(30))
                        else -> true
                    }
                } catch (e: Exception) {
                    // Fallback to basic string matching if parsing fails
                    val todayStr = java.time.LocalDate.now().toString()
                    if (dateFilter.equals("Today", ignoreCase = true)) {
                        t.date.contains(todayStr)
                    } else {
                        true
                    }
                }
            }
            
            matchesStatus && matchesPriority && matchesQuery && matchesDate
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // PERFORMANCE PACK: Indexed Corporate Data
    val companyUsersMap = filteredCorporateUsers.map { users ->
        users.groupBy { it.company }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Lazily, emptyMap())

    val dashboardStats = tickets.map { tList ->
        val open = tList.filter { it.status == "Open" || it.status == "In Progress" }
        val critical = open.count { it.priority.equals("Urgent", true) || it.priority.equals("Critical", true) }
        val high = open.count { it.priority.equals("High", true) }
        val medium = open.count { it.priority.equals("Medium", true) }
        val low = open.count { it.priority.equals("Low", true) || it.priority.equals("Normal", true) }
        
        mapOf(
            "open_list" to open,
            "critical" to critical,
            "high" to high,
            "medium" to medium,
            "low" to low
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Lazily, emptyMap())

    // Node Details Dialog Selection
    private val _selectedNodeForDetail = MutableStateFlow<ServerNode?>(null)
    val selectedNodeForDetail: StateFlow<ServerNode?> = _selectedNodeForDetail.asStateFlow()

    // Alert Details Dialog Selection
    private val _selectedAlertForMitigation = MutableStateFlow<SystemAlert?>(null)
    val selectedAlertForMitigation: StateFlow<SystemAlert?> = _selectedAlertForMitigation.asStateFlow()

    // Remote Support Session Dialog
    private val _remoteSupportTicket = MutableStateFlow<Ticket?>(null)
    val remoteSupportTicket: StateFlow<Ticket?> = _remoteSupportTicket.asStateFlow()

    // Toast / Feedback message
    private val _feedbackSnackbar = MutableStateFlow<String?>(null)
    val feedbackSnackbar: StateFlow<String?> = _feedbackSnackbar.asStateFlow()

    // Battery & Performance Optimization
    private val _isPowerSaveMode = MutableStateFlow(false)
    val isPowerSaveMode: StateFlow<Boolean> = _isPowerSaveMode.asStateFlow()

    private val _currentLocation = MutableStateFlow<android.location.Location?>(null)
    val currentLocation: StateFlow<android.location.Location?> = _currentLocation.asStateFlow()

    // Persistent Visit Session
    private val _isVisitStarted = MutableStateFlow(false)
    val isVisitStarted: StateFlow<Boolean> = _isVisitStarted.asStateFlow()

    private val _visitTimeIn = MutableStateFlow("")
    val visitTimeIn: StateFlow<String> = _visitTimeIn.asStateFlow()

    private val _visitCompanyName = MutableStateFlow("")
    val visitCompanyName: StateFlow<String> = _visitCompanyName.asStateFlow()

    private val _visitSegments = MutableStateFlow<List<com.globaljvp.data.model.VisitSegment>>(emptyList())
    val visitSegments: StateFlow<List<com.globaljvp.data.model.VisitSegment>> = _visitSegments.asStateFlow()

    private val _visitAddress = MutableStateFlow("")
    val visitAddress: StateFlow<String> = _visitAddress.asStateFlow()

    private val _visitLat = MutableStateFlow("")
    val visitLat: StateFlow<String> = _visitLat.asStateFlow()

    private val _visitLng = MutableStateFlow("")
    val visitLng: StateFlow<String> = _visitLng.asStateFlow()

    private val _visitPhone = MutableStateFlow("")
    val visitPhone: StateFlow<String> = _visitPhone.asStateFlow()

    private val _visitContact = MutableStateFlow("")
    val visitContact: StateFlow<String> = _visitContact.asStateFlow()

    private val _visitOcr = MutableStateFlow("")
    val visitOcr: StateFlow<String> = _visitOcr.asStateFlow()

    init {
        // Initial fetch from Google Apps Script database
        repository.fetchDirectory()
        startAutoRefresh()
        repository.fetchSettings()

        @OptIn(FlowPreview::class)
        viewModelScope.launch {
            _ticketSearchQuery
                .debounce(500L)
                .distinctUntilChanged()
                .collect { query ->
                    currentTicketPage = 1
                    isLastTicketPage = false
                    repository.fetchTickets(silent = false, page = currentTicketPage, pageSize = 20, searchQuery = query) { _, _ -> }
                }
        }
    }

    fun selectTab(tab: AppNavTab) {
        _currentTab.value = tab
    }

    fun toggleTheme() {
        _themeMode.value = when (_themeMode.value) {
            ThemeMode.SYSTEM -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.SYSTEM
        }
        viewModelScope.launch {
            sessionManager?.saveThemeMode(_themeMode.value.name)
        }
    }

    
    fun verify2Fa(code: String) {
        val user = repository.currentUser.value
        if (user != null) {
            repository.verify2FaCode(user.email, code) { success, msg ->
                if (success) {
                    val verifiedUser = user.copy(is2FaVerified = true)
                    repository.restoreSession(verifiedUser)
                    viewModelScope.launch {
                        sessionManager?.saveSession(
                            email = verifiedUser.email,
                            name = verifiedUser.name,
                            role = verifiedUser.role.name,
                            company = verifiedUser.company,
                            token = verifiedUser.token
                        )
                    }
                    showFeedback("2FA Verified Successfully")
                } else {
                    showFeedback(msg)
                }
            }
        } else {
            showFeedback("Session expired. Please log in again.")
        }
    }

    fun login(email: String, pass: String) {
        repository.loginAdminUser(email, pass) { success, msg ->
            if (success) {
                val user = repository.currentUser.value
                if (user?.is2FaVerified == false) {
                    // Send 2FA code since they need verification
                    repository.generate2FaCode(email) { genSuccess, genMsg ->
                        if (genSuccess) {
                            showFeedback("2FA code sent to your device.")
                            // In a real environment, it's sent via email/SMS. 
                            // During simulation/testing, we might log it or show it in dev tools.
                            println("DEBUG: 2FA Code generated: $genMsg")
                        } else {
                            showFeedback("Failed to send 2FA code.")
                        }
                    }
                } else if (user?.is2FaVerified == true) {
                    // They bypassed 2FA
                    viewModelScope.launch {
                        sessionManager?.saveSession(
                            email = user.email,
                            name = user.name,
                            role = user.role.name,
                            company = user.company,
                            token = user.token
                        )
                    }
                    showFeedback("Logged in securely")
                }
            } else {
                showFeedback("Login Failed: $msg")
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            sessionManager?.clearSession()
            repository.logout()
            showFeedback("Logged out successfully")
        }
    }

    fun switchRole(role: AdminRole) {
        repository.switchRole(role)
        showFeedback("Switched Admin Session to: ${role.title}")
    }

    // ===================================
    // Corporate & IT User Management
    // ===================================

    fun setCorpUserSearchQuery(query: String) {
        _corpUserSearchQuery.value = query
    }

    fun setCorpCompanyFilter(company: String) {
        _corpCompanyFilter.value = company
    }

    fun setCorpRoleFilter(role: String) {
        _corpRoleFilter.value = role
    }

    fun setItStaffSearchQuery(query: String) {
        _itStaffSearchQuery.value = query
    }

    fun openAddCorporateUserDialog() {
        _isAddCorporateUserOpen.value = true
    }

    fun closeAddCorporateUserDialog() {
        _isAddCorporateUserOpen.value = false
    }

    fun openAddItStaffDialog() {
        _isAddItStaffOpen.value = true
    }

    fun closeAddItStaffDialog() {
        _isAddItStaffOpen.value = false
    }

    fun openEditUserDialog(user: UserModel) {
        _selectedUserForEdit.value = user
    }

    fun closeEditUserDialog() {
        _selectedUserForEdit.value = null
    }

    fun openRegisterCompanyDialog() {
        _isRegisterCompanyOpen.value = true
    }

    fun closeRegisterCompanyDialog() {
        _isRegisterCompanyOpen.value = false
    }

    fun refreshDirectory(silent: Boolean = false) {
        repository.fetchDirectory(silent = silent) { _, msg ->
            if (!silent) showFeedback(msg)
        }
    }

    fun createCorporateUser(
        email: String,
        password: String,
        company: String,
        name: String,
        phone: String,
        role: String,
        manager: String
    ) {
        if (email.isBlank() || name.isBlank()) {
            showFeedback("Please provide a valid Name and Email")
            return
        }
        repository.createCorporateUser(email, password, company, name, phone, role, manager) { _, msg ->
            showFeedback(msg)
            closeAddCorporateUserDialog()
        }
    }

    fun createItStaffUser(
        email: String,
        password: String,
        company: String,
        name: String,
        phone: String,
        role: String,
        manager: String
    ) {
        if (email.isBlank() || name.isBlank()) {
            showFeedback("Please provide a valid Name and Email")
            return
        }
        repository.createItStaffUser(email, password, company, name, phone, role, manager) { _, msg ->
            showFeedback(msg)
            closeAddItStaffDialog()
        }
    }

    fun resetCorporateUserPassword(email: String) {
        repository.resetUserPassword(email) { success, msg ->
            showFeedback(msg)
        }
    }

    fun resendUserInvitation(name: String, email: String) {
        repository.resendInvitation(name, email) { success, msg ->
            showFeedback(msg)
        }
    }

    fun updateCorporateUserProfile(
        email: String,
        name: String,
        phone: String,
        role: String,
        company: String,
        manager: String,
        newPassword: String = ""
    ) {
        repository.updateCorporateUserProfile(email, name, phone, role, company, manager, newPassword) { _, msg ->
            showFeedback(msg)
            closeEditUserDialog()
        }
    }


    fun updateItStaffProfile(
        email: String,
        name: String,
        phone: String,
        role: String,
        company: String,
        manager: String,
        newPassword: String = "",
        requires2fa: Boolean = false
    ) {
        repository.updateItStaffProfile(email, name, phone, role, company, manager, newPassword, requires2fa) { _, msg ->
            showFeedback(msg)
            closeEditUserDialog()
        }
    }

    fun updateMyProfile(
        name: String,
        phone: String
    ) {
        val user = currentUser.value ?: return
        repository.updateItStaffProfile(
            email = user.email,
            name = name,
            phone = phone,
            role = user.role.name,
            company = user.company,
            manager = "Self-Updated",
            newPassword = ""
        ) { success, msg ->
            showFeedback(msg)
            if (success) {
                // Update local session as well
                repository.restoreSession(user.copy(name = name))
                viewModelScope.launch {
                    sessionManager?.saveSession(
                        email = user.email,
                        name = name,
                        role = user.role.name,
                        company = user.company,
                        token = user.token
                    )
                }
            }
        }
    }

    fun deleteUser(email: String, isCorporate: Boolean) {
        repository.deleteUser(email, isCorporate) { _, msg ->
            showFeedback(msg)
            if (_selectedUserForEdit.value?.email == email) {
                closeEditUserDialog()
            }
        }
    }

    fun removeCompany(companyName: String) {
        repository.removeCompany(companyName) { _, msg ->
            showFeedback(msg)
        }
    }

    fun registerCompany(
        name: String,
        address: String,
        domain: String,
        phone: String,
        itContact: String = "",
        website: String = "",
        notes: String = ""
    ) {
        repository.registerCompany(name, address, domain, phone, itContact, website, notes) { _, msg ->
            showFeedback(msg)
            closeRegisterCompanyDialog()
        }
    }

    fun savePlatformSettings(
        botToken: String,
        chatId: String,
        enableTelegram: Boolean,
        enableEmail: Boolean,
        scriptUrl: String,
        passwordUrl: String = ""
    ) {
        repository.saveSettings(
            botToken = botToken,
            chatId = chatId,
            enableTelegram = enableTelegram,
            enableEmail = enableEmail,
            scriptUrl = scriptUrl,
            passwordUrl = passwordUrl
        ) { _, msg ->
            showFeedback(msg)
        }
    }

    fun testDatabaseConnection(customUrl: String? = null) {
        showFeedback("Testing connection to Google Apps Script database...")
        repository.testDatabaseConnection(customUrl) { success, msg ->
            showFeedback(msg)
        }
    }

    // ===================================
    // Ticket Operations
    // ===================================

    fun setTicketStatusFilter(status: String) {
        _ticketStatusFilter.value = status
        refreshTickets()
    }

    fun setTicketSearchQuery(query: String) {
        _ticketSearchQuery.value = query
    }
    
    fun setTicketPriorityFilter(priority: String) {
        _ticketPriorityFilter.value = priority
        refreshTickets()
    }
    
    fun setTicketDateFilter(dateFilter: String) {
        _ticketDateFilter.value = dateFilter
        refreshTickets()
    }


    private var chatSyncJob: kotlinx.coroutines.Job? = null

    fun startLiveChatSync() {
        if (chatSyncJob?.isActive == true) return
        chatSyncJob = viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(5000)
                repository.fetchTickets(silent = true) { _, _ -> } // Silent background fetch for live chat
            }
        }
    }

    fun stopLiveChatSync() {
        chatSyncJob?.cancel()
        chatSyncJob = null
    }

    fun loadMoreTickets() {
        if (isLastTicketPage || repository.isLoadingTickets.value) return
        currentTicketPage++
        repository.fetchTickets(silent = true, page = currentTicketPage, pageSize = 20, searchQuery = _ticketSearchQuery.value) { success, msg ->
            // Assume we've hit the end if less than pageSize items are returned, 
            // but since we don't return the exact count, we'll just let it over-fetch or rely on the backend.
        }
    }

    fun refreshTickets(silent: Boolean = false) {
        repository.fetchTickets { success, msg ->
            if (!silent) showFeedback(msg)
        }
    }

    fun resolveTicket(ticketId: String, resolutionNotes: String) {
        repository.resolveTicket(ticketId, resolutionNotes) { success, msg ->
            showFeedback(msg)
        }
    }

    fun updateTicketStatus(ticketId: String, newStatus: String, resolveNote: String = "") {
        repository.updateTicketStatus(ticketId, newStatus, resolveNote) { success, msg ->
            showFeedback(msg)
        }
    }

    fun assignTicket(ticketId: String, staffName: String) {
        repository.assignTicket(ticketId, staffName) { success, msg ->
            showFeedback(msg)
        }
    }

    fun assignTicketToMe(ticketId: String) {
        val currentAdmin = currentUser.value?.name ?: "IT Admin"
        assignTicket(ticketId, currentAdmin)
    }

    private val _isGeneratingAiResponse = MutableStateFlow(false)
    val isGeneratingAiResponse: StateFlow<Boolean> = _isGeneratingAiResponse.asStateFlow()

    fun sendTicketMessage(
        ticketId: String,
        message: String,
        isAi: Boolean = false,
        onComplete: (() -> Unit)? = null
    ) {
        val admin = currentUser.value
        val senderName = if (isAi) "Gemini ITSM AI" else (admin?.name ?: "IT Support")
        val senderRole = if (isAi) "AI Specialist" else (admin?.role?.title ?: "Support Engineer")
        val isStaff = !isAi

        repository.addTicketChatMessage(
            ticketId = ticketId,
            messageText = message,
            senderName = senderName,
            senderRole = senderRole,
            isStaff = isStaff,
            isAi = isAi
        ) { success, feedback ->
            onComplete?.invoke()
        }
    }

    
    private val _chatSummary = MutableStateFlow<String?>(null)
    val chatSummary: StateFlow<String?> = _chatSummary.asStateFlow()

    fun summarizeIncidentChat(ticket: Ticket) {
        viewModelScope.launch {
            _chatSummary.value = "Generating summary..."
            val result = com.globaljvp.data.ai.GeminiIncidentAssistant.summarizeChatHistory(ticket.chatHistory)
            _chatSummary.value = result.getOrElse { "Failed to generate summary: ${it.message}" }
        }
    }
    
    fun clearChatSummary() {
        _chatSummary.value = null
    }

    fun askGeminiForIncident(
        ticket: Ticket,
        userPrompt: String,
        conversationHistory: List<Pair<String, String>>
    ) {
        viewModelScope.launch {
            _isGeneratingAiResponse.value = true
            sendTicketMessage(ticket.id, "[GEMINI_PROMPT] $userPrompt", isAi = false)
            val result = com.globaljvp.data.ai.GeminiIncidentAssistant.chatWithIncidentBot(
                ticket = ticket,
                conversationHistory = conversationHistory,
                userPrompt = userPrompt
            )
            val aiReply = result.getOrElse {
                com.globaljvp.data.ai.GeminiIncidentAssistant.generateLocalDiagnosticSuggestion(ticket, userPrompt)
            }
            sendTicketMessage(ticket.id, aiReply, isAi = true)
            _isGeneratingAiResponse.value = false
        }
    }

    /**
     * NEW FUNCTION: Predictive Resource Allocation (Workload Intelligence)
     * Analyzes ticket volume and priority across the team to predict bottleneck risks.
     */
    fun calculateTeamWorkloadIndex(): Map<String, Float> {
        val allTickets = tickets.value
        val openTickets = allTickets.filter { it.status == "Open" || it.status == "In Progress" }
        
        return openTickets.groupBy { it.assignedTo }.mapValues { (_, tcks) ->
            tcks.sumOf { 
                when (it.priority.lowercase()) {
                    "critical" -> 5
                    "high" -> 3
                    "medium" -> 2
                    else -> 1
                }
            }.toFloat() / 10f 
        }
    }

    /**
     * NEW FUNCTION: Client Health Sentinel
     * Uses incident frequency and visit duration patterns to score client satisfaction risk.
     */
    fun getClientHealthStatus(companyName: String): String {
        val clientTickets = tickets.value.filter { it.company.equals(companyName, true) }
        val unresolved = clientTickets.count { it.status == "Open" || it.status == "In Progress" }
        val critical = clientTickets.count { it.priority.lowercase() == "critical" }
        
        return when {
            critical > 0 || unresolved > 5 -> "CRITICAL RISK"
            unresolved > 2 -> "ATTENTION REQUIRED"
            clientTickets.isEmpty() -> "NO DATA"
            else -> "OPTIMAL"
        }
    }

    private val _suggestedResolutions = MutableStateFlow<List<String>>(emptyList())
    val suggestedResolutions: StateFlow<List<String>> = _suggestedResolutions.asStateFlow()

    fun fetchKnowledgeBaseInsights(targetTicket: Ticket) {
        viewModelScope.launch {
            _suggestedResolutions.value = emptyList()
            val history = tickets.value.filter { 
                (it.status.equals("Resolved", true) || it.status.equals("Closed", true)) &&
                it.id != targetTicket.id
            }
            val matches = history.filter {
                it.category.equals(targetTicket.category, true) ||
                it.subject.contains(targetTicket.subject.take(10), true) ||
                targetTicket.description.contains(it.category, true)
            }.take(3)
            _suggestedResolutions.value = matches.mapNotNull { if (it.resolveDescription.isNotBlank()) it.resolveDescription else null }.distinct()
        }
    }

    /**
     * SLA Breach Predictor
     * Calculates time remaining for high priority incidents.
     */
    fun getSlaTimeRemaining(ticket: Ticket): String {
        if (ticket.status.lowercase() in listOf("resolved", "closed")) return "COMPLIANT"
        val hoursLimit = when(ticket.priority.lowercase()) {
            "critical", "urgent" -> 4L
            "high" -> 8L
            "medium" -> 24L
            else -> 48L
        }
        return try {
            val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            val openTime = LocalDateTime.parse(ticket.date, formatter)
            val deadline = openTime.plusHours(hoursLimit)
            val remaining = Duration.between(LocalDateTime.now(), deadline)
            if (remaining.isNegative) "BREACHED"
            else "${remaining.toHours()}h ${remaining.toMinutes() % 60}m"
        } catch (e: Exception) { "CALCULATING..." }
    }

    private val _shiftNotes = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val shiftNotes: StateFlow<List<Pair<String, String>>> = _shiftNotes.asStateFlow()

    fun addShiftHandoverNote(note: String) {
        val timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
        val user = currentUser.value?.name ?: "IT Staff"
        _shiftNotes.value = listOf("$user: $note" to timestamp) + _shiftNotes.value
    }

    fun testDatabaseConnection(customUrl: String? = null, onResult: (Boolean, String, String) -> Unit) {
        repository.testDatabaseConnection(customUrl, onResult)
    }


    // ===================================
    // Infrastructure & Alert Actions
    // ===================================

    fun rebootNode(nodeId: String) {
        repository.rebootNode(nodeId)
        showFeedback("Rebooting server node $nodeId...")
    }

    fun scalePods(nodeId: String, delta: Int) {
        repository.scalePods(nodeId, delta)
        val action = if (delta > 0) "+$delta" else "$delta"
        showFeedback("Scaled pod replicas ($action) on $nodeId")
    }

    fun acknowledgeAlert(alertId: String) {
        repository.acknowledgeAlert(alertId)
        showFeedback("Incident alert $alertId acknowledged")
    }

    fun triggerPlaybook(alertId: String, playbookName: String) {
        repository.executeMitigationPlaybook(alertId, playbookName)
        showFeedback("Executed mitigation playbook: '$playbookName'")
        _selectedAlertForMitigation.value = null
    }

    fun toggleWebhook(id: String, enabled: Boolean) {
        repository.toggleWebhook(id, enabled)
        showFeedback("Webhook status updated")
    }

    fun testWebhook(id: String) {
        repository.testWebhook(id) { _, msg ->
            showFeedback(msg)
        }
    }

    fun createApiKey(name: String, role: String) {
        val key = repository.generateNewApiKey(name, role)
        showFeedback("Generated API Key '${key.name}'")
    }

    fun revokeApiKey(id: String) {
        repository.revokeApiKey(id)
        showFeedback("Revoked API Key $id")
    }

    fun openNodeDetail(node: ServerNode?) {
        _selectedNodeForDetail.value = node
    }

    fun openAlertMitigation(alert: SystemAlert?) {
        _selectedAlertForMitigation.value = alert
    }

    fun openRemoteSupport(ticket: Ticket?) {
        _remoteSupportTicket.value = ticket
    }

    fun showFeedback(msg: String) {
        _feedbackSnackbar.value = msg
    }

    fun clearFeedback() {
        _feedbackSnackbar.value = null
    }

    fun uploadClientVisitImage(bitmap: android.graphics.Bitmap, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val base64 = withContext(Dispatchers.Default) {
                com.globaljvp.util.ImageUtils.bitmapToBase64(bitmap)
            }
            val fileName = "Visit_Photo_${System.currentTimeMillis()}.jpg"
            repository.uploadFile(base64, fileName, "image/jpeg") { success, msg ->
                onResult(success, msg)
            }
        }
    }

    fun uploadMultipleFiles(context: Context, uris: List<Uri>, onResult: (List<String>) -> Unit) {
        viewModelScope.launch {
            val urls = mutableListOf<String>()
            uris.forEach { uri ->
                val base64 = withContext(Dispatchers.IO) {
                    com.globaljvp.util.FileUtils.uriToBase64(context, uri)
                }
                if (base64 != null) {
                    val fileName = com.globaljvp.util.FileUtils.getFileName(context, uri)
                    val mimeType = com.globaljvp.util.FileUtils.getMimeType(context, uri)
                    val result = ApiClient.uploadFile(
                        base64Data = base64,
                        fileName = fileName,
                        mimeType = mimeType,
                        role = currentUser.value?.role?.badge ?: "IT Staff",
                        company = currentUser.value?.company ?: "Internal Ops",
                        userName = currentUser.value?.name ?: "Unknown Admin",
                        isITStaff = true
                    )
                    if (result.first) urls.add(result.second)
                }
            }
            onResult(urls)
        }
    }

    val visits = repository.visits

    fun refreshVisits() {
        repository.fetchVisits()
    }

    fun saveClientVisit(
        company: String,
        timeIn: String,
        timeOut: String,
        duration: String,
        deviceDetails: String,
        photoUrl: String,
        documents: String,
        address: String = "",
        latitude: String = "",
        longitude: String = "",
        clientPhone: String = "",
        clientContact: String = "",
        onResult: (Boolean, String) -> Unit
    ) {
        val segments = _visitSegments.value
        val finalTimeIn = if (segments.isNotEmpty()) segments.first().timeIn else timeIn
        val finalTimeOut = if (segments.isNotEmpty()) segments.last().timeOut else timeOut
        
        val totalMs = segments.sumOf { it.durationMs }
        val finalDuration = if (totalMs > 0) {
            val hours = totalMs / (1000 * 60 * 60)
            val mins = (totalMs / (1000 * 60)) % 60
            "${hours}h ${mins}m"
        } else duration

        val log = segments.joinToString(", ") { "${it.timeIn}-${it.timeOut}" }

        val visit = com.globaljvp.data.model.ClientVisit(
            company = company,
            technician = currentUser.value?.name ?: "Unknown",
            date = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date()),
            timeIn = finalTimeIn,
            timeOut = finalTimeOut,
            duration = finalDuration,
            deviceDetails = deviceDetails,
            photoUrl = photoUrl,
            documents = documents,
            address = address,
            latitude = latitude,
            longitude = longitude,
            clientPhone = clientPhone,
            clientContact = clientContact,
            timeLog = log
        )
        repository.saveClientVisit(visit) { success, msg ->
            showFeedback(msg)
            onResult(success, msg)
        }
    }

    fun uploadFileFromUri(context: android.content.Context, uri: android.net.Uri, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val base64 = withContext(Dispatchers.IO) {
                com.globaljvp.util.FileUtils.uriToBase64(context, uri)
            }
            if (base64 == null) {
                showFeedback("Failed to read file")
                onResult(false, "Read error")
                return@launch
            }
            val fileName = com.globaljvp.util.FileUtils.getFileName(context, uri)
            val mimeType = com.globaljvp.util.FileUtils.getMimeType(context, uri)
            
            repository.uploadFile(base64, fileName, mimeType) { success, msg ->
                if (success) {
                    showFeedback("File uploaded: $fileName")
                } else {
                    showFeedback("Upload failed: $msg")
                }
                onResult(success, msg)
            }
        }
    }

    fun startVisitSession(companyName: String) {
        _isVisitStarted.value = true
        _visitCompanyName.value = companyName
        val now = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
        _visitTimeIn.value = now
        persistVisitSession()
    }

    fun endVisitSegment(timeOut: String, durationMs: Long) {
        val segment = com.globaljvp.data.model.VisitSegment(
            timeIn = _visitTimeIn.value,
            timeOut = timeOut,
            durationMs = durationMs
        )
        _visitSegments.value = _visitSegments.value + segment
        _isVisitStarted.value = false
        _visitTimeIn.value = ""
        persistVisitSession()
    }

    fun updateVisitDetails(
        address: String? = null,
        lat: String? = null,
        lng: String? = null,
        phone: String? = null,
        contact: String? = null,
        ocr: String? = null
    ) {
        address?.let { _visitAddress.value = it }
        lat?.let { _visitLat.value = it }
        lng?.let { _visitLng.value = it }
        phone?.let { _visitPhone.value = it }
        contact?.let { _visitContact.value = it }
        ocr?.let { _visitOcr.value = it }
        persistVisitSession()
    }

    fun clearVisitSession() {
        _isVisitStarted.value = false
        _visitCompanyName.value = ""
        _visitTimeIn.value = ""
        _visitSegments.value = emptyList()
        _visitAddress.value = ""
        _visitLat.value = ""
        _visitLng.value = ""
        _visitPhone.value = ""
        _visitContact.value = ""
        _visitOcr.value = ""
        viewModelScope.launch {
            sessionManager?.clearVisitSession()
        }
    }

    private fun persistVisitSession() {
        viewModelScope.launch {
            val segmentsJson = org.json.JSONArray().apply {
                _visitSegments.value.forEach { seg ->
                    put(org.json.JSONObject().apply {
                        put("timeIn", seg.timeIn)
                        put("timeOut", seg.timeOut)
                        put("durationMs", seg.durationMs)
                    })
                }
            }.toString()
            sessionManager?.saveVisitSession(
                company = _visitCompanyName.value,
                timeIn = _visitTimeIn.value,
                segmentsJson = segmentsJson,
                isStarted = _isVisitStarted.value,
                address = _visitAddress.value,
                lat = _visitLat.value,
                lng = _visitLng.value,
                phone = _visitPhone.value,
                contact = _visitContact.value,
                ocr = _visitOcr.value
            )
        }
    }

    private val _selectedCompanyForEdit = kotlinx.coroutines.flow.MutableStateFlow<com.globaljvp.data.model.CompanyModel?>(null)
    val selectedCompanyForEdit: kotlinx.coroutines.flow.StateFlow<com.globaljvp.data.model.CompanyModel?> = _selectedCompanyForEdit.asStateFlow()

    fun openEditCompanyDialog(company: com.globaljvp.data.model.CompanyModel) {
        _selectedCompanyForEdit.value = company
    }

    fun closeEditCompanyDialog() {
        _selectedCompanyForEdit.value = null
    }

    fun registerCompany(name: String, address: String, domain: String, phone: String, itContact: String, website: String, notes: String, lat: Double?, lng: Double?) {
        repository.registerCompany(name, address, domain, phone, itContact, website, notes, lat, lng) { success, msg ->
            showFeedback(msg)
        }
    }

    fun updateCompany(name: String, address: String, domain: String, phone: String, itContact: String, website: String, notes: String, lat: Double?, lng: Double?) {
        repository.updateCompany(name, address, domain, phone, itContact, website, notes, lat, lng, currentUser.value?.name ?: "Unknown") { success, msg ->
            showFeedback(msg)
            if (success) closeEditCompanyDialog()
        }
    }

    fun deleteTicket(id: String) {
        repository.deleteTicket(id) { success, msg ->
            showFeedback(msg)
        }
    }


    private fun startAutoRefresh() {
        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(15000L)
                repository.fetchDirectory(silent = true)
                repository.fetchTickets(silent = true)
                
                // NEW: Automatic Visit Auto-Termination (500m Radius)
                val currentLoc = _currentLocation.value
                if (currentLoc != null && _isVisitStarted.value && _visitLat.value.isNotBlank() && _visitLng.value.isNotBlank()) {
                    val targetLat = _visitLat.value.toDoubleOrNull() ?: 0.0
                    val targetLng = _visitLng.value.toDoubleOrNull() ?: 0.0
                    val isSafe = verifyLocationSecurity(targetLat, targetLng, thresholdMeters = 500.0)
                    
                    if (!isSafe) {
                        // User has left the site. Auto-archive the visit.
                        val now = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
                        
                        // Calculate final duration from segments + current open time
                        val segments = _visitSegments.value
                        val totalMs = segments.sumOf { it.durationMs }
                        val h = totalMs / (1000 * 60 * 60)
                        val m = (totalMs / (1000 * 60)) % 60
                        val finalDuration = "${h}h ${m}m"

                        saveClientVisit(
                            company = _visitCompanyName.value,
                            timeIn = segments.firstOrNull()?.timeIn ?: _visitTimeIn.value,
                            timeOut = now,
                            duration = finalDuration,
                            deviceDetails = "[AUTO-TERMINATED: LEFT RADIUS] ${_visitOcr.value}",
                            photoUrl = "",
                            documents = "",
                            address = _visitAddress.value,
                            latitude = _visitLat.value,
                            longitude = _visitLng.value,
                            clientPhone = _visitPhone.value,
                            clientContact = _visitContact.value
                        ) { success, _ ->
                            if (success) {
                                clearVisitSession()
                                showFeedback("Visit auto-ended: You left the client site.")
                            }
                        }
                    }
                }
            }
        }
    }

    fun startSystemMonitoring(context: Context) {
        // Battery monitoring
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
        _isPowerSaveMode.value = powerManager.isPowerSaveMode
        
        // Initial and periodic location monitoring
        refreshLocation(context)
        viewModelScope.launch(Dispatchers.IO) {
            while(true) {
                kotlinx.coroutines.delay(30000) // Update every 30s
                refreshLocation(context)
            }
        }
    }

    fun refreshLocation(context: Context) {
        val fusedLocationClient = com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(context)
        try {
            fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null) {
                    _currentLocation.value = loc
                }
            }.addOnFailureListener {
                // Ignore failure, use last known if available
            }
        } catch (e: SecurityException) {
            // Permission not granted
        }
    }

    fun verifyLocationSecurity(targetLat: Double, targetLng: Double, thresholdMeters: Double = 500.0): Boolean {
        val current = _currentLocation.value ?: return false
        val results = FloatArray(1)
        android.location.Location.distanceBetween(
            current.latitude, current.longitude,
            targetLat, targetLng,
            results
        )
        return results[0] <= thresholdMeters
    }

    fun findNearestCompany(thresholdMeters: Double = 500.0): com.globaljvp.data.model.CompanyModel? {
        val current = _currentLocation.value ?: return null
        return companies.value.filter { !it.latitude.isNullOrBlank() && !it.longitude.isNullOrBlank() }
            .minByOrNull { company ->
                val lat = company.latitude?.toDoubleOrNull() ?: 0.0
                val lng = company.longitude?.toDoubleOrNull() ?: 0.0
                val results = FloatArray(1)
                android.location.Location.distanceBetween(
                    current.latitude, current.longitude,
                    lat, lng,
                    results
                )
                results[0]
            }?.let { nearest ->
                val lat = nearest.latitude?.toDoubleOrNull() ?: 0.0
                val lng = nearest.longitude?.toDoubleOrNull() ?: 0.0
                val results = FloatArray(1)
                android.location.Location.distanceBetween(
                    current.latitude, current.longitude,
                    lat, lng,
                    results
                )
                if (results[0] <= thresholdMeters) nearest else null
            }
    }

    fun hasPermission(permission: String): Boolean {
        return currentUser.value?.role?.permissions?.contains(permission) ?: false
    }

}
