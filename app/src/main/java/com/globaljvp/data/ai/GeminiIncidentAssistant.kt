package com.globaljvp.data.ai

import com.globaljvp.BuildConfig
import com.globaljvp.data.model.Ticket
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Gemini AI Incident Assistant for ITSM Ticket Troubleshooting and Analysis.
 * Implements multi-turn chat and specialized ITSM system instructions.
 */
object GeminiIncidentAssistant {

    private const val MODEL_NAME = "gemini-3.5-flash"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL_NAME:generateContent"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private const val SYSTEM_INSTRUCTION = """You are an expert ITSM Senior Incident Response Specialist and Systems Engineer.
You assist IT Support Engineers and Administrators in diagnosing system outages, network latency, database errors, user workstation issues, hardware failures, and software tickets.
When provided with an incident's category, priority, impact level, and description, analyze the root cause, provide structured diagnostic steps, draft professional resolution updates, and help resolve tickets effectively.
Maintain a helpful, technical, concise, and structured tone using bullet points and clear action steps."""

    /**
     * Sends a multi-turn conversation with ticket context to Gemini API.
     */
    suspend fun chatWithIncidentBot(
        ticket: Ticket,
        conversationHistory: List<Pair<String, String>>, // (role: "user" | "model", message)
        userPrompt: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            // Fallback smart local heuristic assistant if API key is not yet set in AI Studio secrets
            return@withContext Result.success(generateLocalDiagnosticSuggestion(ticket, userPrompt))
        }

        try {
            val url = "$BASE_URL?key=$apiKey"

            // Construct contents array with context + conversation history
            val contentsArray = JSONArray()

            // 1. Initial Ticket Context turn
            val ticketContext = """[INCIDENT TICKET CONTEXT]
Ticket ID: ${ticket.id}
Subject: ${ticket.subject}
Category: ${ticket.category}
Priority: ${ticket.priority} | Impact: ${ticket.impactLevel}
Asset / Device: ${ticket.asset} (${ticket.device})
Client: ${ticket.name} (${ticket.email}, ${ticket.company})
Description: ${ticket.description}
Current Status: ${ticket.status}
Assigned To: ${ticket.assignedTo}"""

            val firstUserPart = JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().apply {
                    put(JSONObject().apply { put("text", "$ticketContext\n\nPlease initialize context for this incident.") })
                })
            }
            contentsArray.put(firstUserPart)

            val firstModelPart = JSONObject().apply {
                put("role", "model")
                put("parts", JSONArray().apply {
                    put(JSONObject().apply {
                        put("text", "Understood. I have loaded the context for incident ${ticket.id} ('${ticket.subject}'). How can I assist you with this issue?")
                    })
                })
            }
            contentsArray.put(firstModelPart)

            // 2. Add previous conversation history
            conversationHistory.forEach { (role, message) ->
                val geminiRole = if (role.equals("model", ignoreCase = true) || role.equals("ai", ignoreCase = true)) "model" else "user"
                contentsArray.put(JSONObject().apply {
                    put("role", geminiRole)
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", message) })
                    })
                })
            }

            // 3. Add latest user prompt
            contentsArray.put(JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().apply {
                    put(JSONObject().apply { put("text", userPrompt) })
                })
            })

            // Build request payload
            val rootPayload = JSONObject().apply {
                put("contents", contentsArray)
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", SYSTEM_INSTRUCTION) })
                    })
                })
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.7)
                    put("topP", 0.95)
                    put("maxOutputTokens", 1024)
                })
            }

            val requestBody = rootPayload.toString().toRequestBody("application/json;charset=utf-8".toMediaType())
            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            val response = okHttpClient.newCall(request).execute()
            val responseString = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                return@withContext Result.success(
                    "⚠️ API Notice (${response.code}): ${extractErrorMessage(responseString)}\n\n" +
                            generateLocalDiagnosticSuggestion(ticket, userPrompt)
                )
            }

            val jsonResponse = JSONObject(responseString)
            val candidates = jsonResponse.optJSONArray("candidates")
            val firstCandidate = candidates?.optJSONObject(0)
            val content = firstCandidate?.optJSONObject("content")
            val parts = content?.optJSONArray("parts")
            val text = parts?.optJSONObject(0)?.optString("text")

            if (!text.isNullOrBlank()) {
                Result.success(text)
            } else {
                Result.success(generateLocalDiagnosticSuggestion(ticket, userPrompt))
            }
        } catch (e: Exception) {
            Result.success(
                "⚡ Offline Diagnostic Advisor:\n\n" + generateLocalDiagnosticSuggestion(ticket, userPrompt)
            )
        }
    }

    private fun extractErrorMessage(responseBody: String): String {
        return try {
            val json = JSONObject(responseBody)
            val error = json.optJSONObject("error")
            error?.optString("message") ?: "Unexpected server response"
        } catch (e: Exception) {
            "Network error"
        }
    }

    /**
     * High quality heuristic ITSM response generator for instant offline assistance.
     */
    fun generateLocalDiagnosticSuggestion(ticket: Ticket, prompt: String): String {
        val lowerPrompt = prompt.lowercase()
        return when {
            lowerPrompt.contains("root cause") || lowerPrompt.contains("analysis") -> {
                """🔍 Root Cause Analysis for ${ticket.id} (${ticket.category}):
• Impacted Scope: ${ticket.impactLevel} priority on asset ${ticket.asset.ifEmpty { "General Device" }}.
• Potential Vectors:
  1. Service daemon deadlock or unhandled connection timeout on port 443/8080.
  2. Storage saturation or corrupted cache on ${ticket.device.ifEmpty { "Client Workstation" }}.
  3. DNS resolution failure or SSL certificate expiration.
• Recommendation: Inspect recent syslog entries, verify ping latency to gateway, and restart service socket."""
            }
            lowerPrompt.contains("resolution") || lowerPrompt.contains("resolve") || lowerPrompt.contains("steps") -> {
                """🛠️ Recommended Resolution Steps:
1. Isolate the affected node / application instance (${ticket.asset}).
2. Clear local cache and verify DNS resolution (`ipconfig /flushdns` or `resolvectl flush-caches`).
3. Check CPU/RAM utilization and kill orphan worker processes.
4. If hardware related, perform diagnostic test and verify driver firmware.
5. Re-authenticate user credentials and test end-to-end connectivity."""
            }
            lowerPrompt.contains("draft") || lowerPrompt.contains("client") || lowerPrompt.contains("reply") -> {
                """📝 Draft Reply to ${ticket.name} (${ticket.company}):
"Hello ${ticket.name.split(" ").firstOrNull() ?: "there"},

Thank you for reporting this issue regarding '${ticket.subject}'. Our IT Operations team has triaged your ticket (Priority: ${ticket.priority}) and identified the root cause. We have applied the necessary service remediations to your ${ticket.device.ifEmpty { "system" }}.

Please verify if normal operations have resumed. If you notice any further discrepancies, feel free to reply directly to this ticket.

Best regards,
IT Operations & Support Team""""
            }
            else -> {
                """🤖 ITSM Incident Assistant (${ticket.id}):
I am tracking this incident regarding '${ticket.subject}'.
• Category: ${ticket.category}
• Priority: ${ticket.priority} (${ticket.impactLevel} Impact)
• Assigned To: ${ticket.assignedTo}

Suggested Next Actions:
1. Verify connectivity to ${ticket.asset.ifEmpty { "target asset" }}.
2. Confirm user session and replicate error logs.
3. Once completed, add resolution notes and click 'Resolve Ticket' to update Google Sheets."""
            }
        }
    }
    suspend fun summarizeChatHistory(chatHistory: String): Result<String> {
        return withContext(Dispatchers.IO) {
            try {
                val apiKey = BuildConfig.GEMINI_API_KEY
                if (apiKey.isEmpty() || apiKey == "YOUR_GEMINI_API_KEY") {
                    return@withContext Result.failure(Exception("Gemini API Key missing."))
                }

                val prompt = "Please provide a concise summary of the following incident chat history. Focus on the main issues discussed, actions taken, and the current status. Keep it brief and professional.\n\nChat History:\n$chatHistory"

                val jsonBody = JSONObject().apply {
                    put("contents", JSONArray().apply {
                        put(JSONObject().apply {
                            put("role", "user")
                            put("parts", JSONArray().apply {
                                put(JSONObject().apply { put("text", prompt) })
                            })
                        })
                    })
                }.toString()

                val request = Request.Builder()
                    .url("$BASE_URL?key=$apiKey")
                    .post(jsonBody.toRequestBody("application/json".toMediaType()))
                    .build()

                val response = okHttpClient.newCall(request).execute()
                if (!response.isSuccessful) return@withContext Result.failure(Exception("HTTP ${response.code}"))
                val body = response.body?.string() ?: return@withContext Result.failure(Exception("Empty body"))
                val json = JSONObject(body)
                val candidates = json.optJSONArray("candidates") ?: return@withContext Result.failure(Exception("No candidates"))
                val content = candidates.optJSONObject(0)?.optJSONObject("content")
                val text = content?.optJSONArray("parts")?.optJSONObject(0)?.optString("text")
                    ?: return@withContext Result.failure(Exception("Could not parse text"))
                Result.success(text)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
}
