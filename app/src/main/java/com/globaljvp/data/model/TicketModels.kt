package com.globaljvp.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class Ticket(
    @Json(name = "id") val id: String = "",
    @Json(name = "name") val name: String = "",
    @Json(name = "company") val company: String = "",
    @Json(name = "phone") val phone: String = "",
    @Json(name = "email") val email: String = "",
    @Json(name = "request_type") val requestType: String = "",
    @Json(name = "category") val category: String = "",
    @Json(name = "impact_level") val impactLevel: String = "Medium",
    @Json(name = "asset") val asset: String = "",
    @Json(name = "device") val device: String = "",
    @Json(name = "remote_support") val remoteSupport: String = "No",
    @Json(name = "priority") val priority: String = "Normal",
    @Json(name = "subject") val subject: String = "",
    @Json(name = "description") val description: String = "",
    @Json(name = "date") val date: String = "",
    @Json(name = "status") val status: String = "Open",
    @Json(name = "attachment") val attachment: String = "",
    @Json(name = "resolve_description") val resolveDescription: String = "",
    @Json(name = "assigned_to") val assignedTo: String = "Unassigned",
    @Json(name = "assigned_date") val assignedDate: String = "",
    @Json(name = "chat_history") val chatHistory: String = "",
    @Json(name = "remote_id") val remoteId: String = "",
    @Json(name = "remote_pass") val remotePass: String = ""
)

@JsonClass(generateAdapter = true)
data class TicketResponse(
    @Json(name = "status") val status: String? = null,
    @Json(name = "message") val message: String? = null,
    @Json(name = "tickets") val tickets: List<Ticket>? = null,
    @Json(name = "data") val data: List<Ticket>? = null
)

@JsonClass(generateAdapter = true)
data class UserResponse(
    @Json(name = "status") val status: String? = null,
    @Json(name = "message") val message: String? = null,
    @Json(name = "email") val email: String? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "role") val role: String? = null,
    @Json(name = "company") val company: String? = null
)

@JsonClass(generateAdapter = true)
data class ActionResponse(
    @Json(name = "status") val status: String? = null,
    @Json(name = "message") val message: String? = null
)

@JsonClass(generateAdapter = true)
data class IncidentChatMessage(
    @Json(name = "id") val id: String = java.util.UUID.randomUUID().toString(),
    @Json(name = "sender_name") val senderName: String = "IT Staff",
    @Json(name = "sender_role") val senderRole: String = "Support Engineer",
    @Json(name = "message") val message: String = "",
    @Json(name = "timestamp") val timestamp: String = "",
    @Json(name = "is_staff") val isStaff: Boolean = true,
    @Json(name = "is_ai") val isAi: Boolean = false
) {
    companion object {
        fun parseChatHistory(raw: String, fallbackClientName: String, fallbackDate: String): List<IncidentChatMessage> {
            if (raw.isBlank()) {
                return listOf(
                    IncidentChatMessage(
                        id = "init_0",
                        senderName = fallbackClientName.ifBlank { "Client" },
                        senderRole = "Incident Reporter",
                        message = "Incident opened and logged in ITSM queue. Awaiting triage and diagnostics.",
                        timestamp = fallbackDate.ifBlank { "Initial" },
                        isStaff = false,
                        isAi = false
                    )
                )
            }

            // Try parsing JSON array
            return try {
                val array = org.json.JSONArray(raw)
                val list = mutableListOf<IncidentChatMessage>()
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    list.add(
                        IncidentChatMessage(
                            id = obj.optString("id", java.util.UUID.randomUUID().toString()),
                            senderName = obj.optString("sender_name", obj.optString("sender", "IT Staff")),
                            senderRole = obj.optString("sender_role", "Support"),
                            message = obj.optString("message", ""),
                            timestamp = obj.optString("timestamp", obj.optString("time", "")),
                            isStaff = obj.optBoolean("is_staff", obj.optString("sender") != "Client"),
                            isAi = obj.optBoolean("is_ai", false)
                        )
                    )
                }
                list
            } catch (e: Exception) {
                // Fallback: parse line-by-line format e.g. [2026-08-20] Alice: issue description
                val lines = raw.split("\n").filter { it.isNotBlank() }
                if (lines.isEmpty()) {
                    listOf(
                        IncidentChatMessage(
                            id = "init_0",
                            senderName = fallbackClientName.ifBlank { "Client" },
                            senderRole = "Incident Reporter",
                            message = raw,
                            timestamp = fallbackDate,
                            isStaff = false,
                            isAi = false
                        )
                    )
                } else {
                    lines.mapIndexed { idx, line ->
                        val isAiMsg = line.startsWith("[AI]") || line.contains("Gemini") || line.contains("Assistant")
                        val isStaffMsg = line.startsWith("[Staff]") || line.startsWith("[Admin]") || !line.startsWith("[Client]")
                        val cleanMsg = line.replace(Regex("^\\[.*?\\]\\s*"), "")
                        IncidentChatMessage(
                            id = "line_$idx",
                            senderName = if (isAiMsg) "Gemini ITSM AI" else if (isStaffMsg) "IT Staff" else fallbackClientName,
                            senderRole = if (isAiMsg) "AI Specialist" else if (isStaffMsg) "IT Admin" else "Client",
                            message = cleanMsg,
                            timestamp = fallbackDate,
                            isStaff = isStaffMsg,
                            isAi = isAiMsg
                        )
                    }
                }
            }
        }

        fun encodeChatHistory(messages: List<IncidentChatMessage>): String {
            val array = org.json.JSONArray()
            messages.forEach { msg ->
                array.put(org.json.JSONObject().apply {
                    put("id", msg.id)
                    put("sender_name", msg.senderName)
                    put("sender_role", msg.senderRole)
                    put("message", msg.message)
                    put("timestamp", msg.timestamp)
                    put("is_staff", msg.isStaff)
                    put("is_ai", msg.isAi)
                    // Web portal compatibility fields
                    put("sender", msg.senderName)
                    put("time", msg.timestamp)
                })
            }
            return array.toString()
        }
    }
}

