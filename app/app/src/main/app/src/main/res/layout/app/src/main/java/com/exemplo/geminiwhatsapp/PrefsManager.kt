package com.exemplo.geminiwhatsapp

import android.content.Context

class PrefsManager(context: Context) {
    private val prefs = context.getSharedPreferences("gemini_wa_prefs", Context.MODE_PRIVATE)

    var apiKey: String
        get() = prefs.getString("api_key", "") ?: ""
        set(value) = prefs.edit().putString("api_key", value.trim()).apply()

    var systemPrompt: String
        get() = prefs.getString(
            "system_prompt",
            "Você é um assistente pessoal respondendo mensagens no WhatsApp. Seja educado, claro, natural e responda em português com respostas curtas."
        ) ?: ""
        set(value) = prefs.edit().putString("system_prompt", value.trim()).apply()

    var isBotEnabled: Boolean
        get() = prefs.getBoolean("bot_enabled", false)
        set(value) = prefs.edit().putBoolean("bot_enabled", value).apply()

    var ignoreGroups: Boolean
        get() = prefs.getBoolean("ignore_groups", true)
        set(value) = prefs.edit().putBoolean("ignore_groups", value).apply()

    var lastLog: String
        get() = prefs.getString("last_log", "Nenhuma mensagem respondida ainda.") ?: ""
        set(value) = prefs.edit().putString("last_log", value).apply()
}
