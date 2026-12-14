package com.exemplo.geminiwhatsapp

import android.app.Notification
import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class WhatsAppNotificationListener : NotificationListenerService() {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val processedKeys = LinkedHashSet<String>()

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val packageName = sbn.packageName
        if (packageName != "com.whatsapp" && packageName != "com.whatsapp.w4b") return

        val prefs = PrefsManager(this)
        if (!prefs.isBotEnabled || prefs.apiKey.isBlank()) return

        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return

        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val sender = extras.getString(Notification.EXTRA_TITLE) ?: return
        val messageText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: return

        if (prefs.ignoreGroups && sender.contains(":")) return

        val uniqueId = "${sbn.key}_${notification.`when`}_$messageText"
        if (processedKeys.contains(uniqueId)) return
        processedKeys.add(uniqueId)
        if (processedKeys.size > 100) processedKeys.remove(processedKeys.first())

        val replyAction = findReplyAction(notification) ?: return

        serviceScope.launch {
            val aiResponse = askGemini(prefs.apiKey, prefs.systemPrompt, sender, messageText)
            if (!aiResponse.isNullOrBlank()) {
                sendReply(replyAction, aiResponse)
                val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                prefs.lastLog = "[$time] De: $sender\nMsg: $messageText\nResp: $aiResponse"
            }
        }
    }

    private fun findReplyAction(notification: Notification): Notification.Action? {
        val actions = notification.actions ?: return null
        for (action in actions) {
            if (!action.remoteInputs.isNullOrEmpty()) {
                return action
            }
        }
        return null
    }

    private fun askGemini(apiKey: String, systemPrompt: String, sender: String, message: String): String? {
        return try {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey"
            val prompt = "Mensagem recebida de $sender: \"$message\""

            val jsonBody = JSONObject().apply {
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
                })
                put("contents", JSONArray().put(JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                }))
            }

            val body = jsonBody.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder().url(url).post(body).build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val responseData = response.body?.string() ?: return null
                val jsonResponse = JSONObject(responseData)
                jsonResponse
                    .getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                    .trim()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun sendReply(action: Notification.Action, replyText: String) {
        try {
            val remoteInputs = action.remoteInputs ?: return
            val intent = Intent()
            val bundle = Bundle()

            for (remoteInput in remoteInputs) {
                bundle.putCharSequence(remoteInput.resultKey, replyText)
            }

            RemoteInput.addResultsToIntent(remoteInputs, intent, bundle)
            action.actionIntent.send(this, 0, intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
