package com.globaljvp.data.model

import androidx.compose.ui.graphics.Color
import com.globaljvp.ui.theme.AmberWarning
import com.globaljvp.ui.theme.CrimsonDanger
import com.globaljvp.ui.theme.CyanNeon
import com.globaljvp.ui.theme.EmeraldSuccess
import com.globaljvp.ui.theme.VioletCloud

enum class AdminRole(
    val title: String,
    val badge: String,
    val color: Color,
    val description: String,
    val permissions: List<String>
) {
    SUPER_ADMIN(
        title = "Super Administrator",
        badge = "ROOT",
        color = CrimsonDanger,
        description = "Unrestricted global access: Infrastructure scaling, security locks, API keys & audit governance.",
        permissions = listOf(
            "view.dashboard", "view.visit", "create.visit", "view.directory", "edit.directory", "delete.directory",
            "view.itstaff", "edit.itstaff", "delete.itstaff", "view.tickets", "edit.tickets", "assign.tickets", "delete.tickets",
            "view.settings", "edit.settings", "global.admin"
        )
    ),
    DEVOPS_LEAD(
        title = "DevOps Lead",
        badge = "DEVOPS",
        color = CyanNeon,
        description = "Cluster management, CI/CD pipeline triggers, container pod scaling, and system telemetry.",
        permissions = listOf(
            "view.dashboard", "view.visit", "view.directory", "view.tickets", "edit.tickets", "assign.tickets", "view.settings"
        )
    ),
    SYSADMIN(
        title = "System Administrator",
        badge = "SYSADMIN",
        color = VioletCloud,
        description = "Node diagnostics, server logs analysis, ticket resolution, and remote support dispatch.",
        permissions = listOf(
            "view.dashboard", "view.visit", "create.visit", "view.directory", "edit.directory", "view.tickets", "edit.tickets", "assign.tickets", "view.settings"
        )
    ),
    NETWORK_ADMIN(
        title = "Network & SRE Engineer",
        badge = "NET-SRE",
        color = EmeraldSuccess,
        description = "Traffic performance monitoring, CDN cache flush, latency routing, and packet metrics.",
        permissions = listOf(
            "view.dashboard", "view.tickets", "edit.tickets"
        )
    ),
    SECOPS(
        title = "Security Operations (SecOps)",
        badge = "SECOPS",
        color = AmberWarning,
        description = "Threat anomaly detection, unauthorized access mitigation, and incident investigation.",
        permissions = listOf(
            "view.dashboard", "view.tickets", "edit.tickets", "view.directory"
        )
    ),
    IT_SUPPORT_TIER2(
        title = "IT Support Tier-2",
        badge = "SUPPORT-L2",
        color = Color(0xFF64748B),
        description = "Advanced technical troubleshooting and ticket escalation management.",
        permissions = listOf(
            "view.dashboard",
            "view.visit",
            "create.visit",
            "view.directory",
            "view.tickets",
            "edit.tickets",
            "assign.tickets"
        )
    ),
    IT_SUPPORT(
        title = "IT Support",
        badge = "SUPPORT",
        color = Color(0xFF94A3B8),
        description = "Basic user support, ticket triage and general technical assistance.",
        permissions = listOf(
            "view.dashboard",
            "view.visit",
            "create.visit",
            "view.tickets",
            "edit.tickets"
        )
    )
}

data class AdminUser(
    val id: String = "ADM-9042",
    val email: String = "vaibhavpatel0987@gmail.com",
    val name: String = "Vaibhav Patel",
    val company: String = "Enterprise Global Cloud Ltd.",
    val role: AdminRole = AdminRole.SUPER_ADMIN,
    val token: String = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.adm_root_sec_ops_2026",
    val sessionExpiresInMin: Int = 480,
    val is2FaVerified: Boolean = false
)

enum class NodeStatus(val label: String, val color: Color) {
    HEALTHY("HEALTHY", EmeraldSuccess),
    WARNING("WARN LOAD", AmberWarning),
    CRITICAL("CRITICAL", CrimsonDanger),
    MAINTENANCE("MAINTENANCE", VioletCloud)
}

data class ServerNode(
    val id: String,
    val hostname: String,
    val region: String,
    val ipAddress: String,
    val status: NodeStatus,
    val cpuPercent: Float,
    val memPercent: Float,
    val diskPercent: Float,
    val uptimePercent: Float,
    val activeConnections: Int,
    val requestRate: Int, // req/sec
    val responseTimeMs: Int,
    val podsRunning: Int,
    val podsTotal: Int,
    val isCdnEdge: Boolean = false
)

enum class LogLevel(val label: String, val color: Color) {
    ALL("ALL", CyanNeon),
    INFO("INFO", CyanNeon),
    WARN("WARN", AmberWarning),
    ERROR("ERROR", CrimsonDanger),
    CRITICAL("FATAL", Color(0xFFFF0055)),
    AUDIT("AUDIT", VioletCloud)
}

data class LogEntry(
    val id: String,
    val timestamp: String,
    val level: LogLevel,
    val service: String,
    val nodeId: String,
    val message: String,
    val traceId: String = ""
)

enum class AlertSeverity(val label: String, val color: Color) {
    CRITICAL("CRITICAL", CrimsonDanger),
    HIGH("HIGH", Color(0xFFFF6B6B)),
    MEDIUM("MEDIUM", AmberWarning),
    LOW("LOW", CyanNeon)
}

data class SystemAlert(
    val id: String,
    val title: String,
    val description: String,
    val severity: AlertSeverity,
    val sourceService: String,
    val region: String,
    val timestamp: String,
    val metricTrigger: String,
    val thresholdValue: String,
    val currentValue: String,
    var isAcknowledged: Boolean = false,
    var isMitigated: Boolean = false,
    val suggestedMitigation: String = "Scale pods or reboot edge node"
)

data class MetricHistoryPoint(
    val timestampMs: Long,
    val labelTime: String,
    val ingressMbps: Float,
    val egressMbps: Float,
    val latencyP50Ms: Float,
    val latencyP99Ms: Float,
    val cpuPercent: Float,
    val memPercent: Float,
    val reqCount2xx: Int,
    val reqCount4xx: Int,
    val reqCount5xx: Int
)

data class WebhookConfig(
    val id: String,
    val name: String,
    val serviceType: String, // "Slack", "PagerDuty", "Datadog", "Spread ITSM"
    val endpointUrl: String,
    val isEnabled: Boolean,
    val lastTriggerTime: String,
    val deliveryStatus: String = "200 OK",
    val secretKey: String = "whsec_993a4bc09f12"
)

data class ApiKeyConfig(
    val id: String,
    val name: String,
    val keyPrefix: String,
    val fullKeyMasked: String,
    val roleAllowed: String,
    val rateLimitPerMin: Int,
    val createdDate: String,
    val isRevoked: Boolean = false
)
