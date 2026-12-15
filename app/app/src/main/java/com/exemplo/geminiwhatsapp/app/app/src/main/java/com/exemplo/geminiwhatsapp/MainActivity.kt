package com.exemplo.geminiwhatsapp

import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.text.TextUtils
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.switchmaterial.SwitchMaterial

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: PrefsManager
    private lateinit var tvPermissionStatus: TextView
    private lateinit var tvLastLog: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        prefs = PrefsManager(this)

        val pad = (16 * resources.displayMetrics.density).toInt()
        val smallPad = (12 * resources.displayMetrics.density).toInt()

        val scrollView = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        tvPermissionStatus = TextView(this).apply {
            setPadding(smallPad, smallPad, smallPad, smallPad)
            text = "Status: Verificando permissão..."
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setBackgroundColor(Color.parseColor("#EEEEEE"))
        }
        root.addView(tvPermissionStatus, marginBottom(12))

        val btnOpenSettings = Button(this).apply {
            text = "1. Liberar Acesso às Notificações"
        }
        root.addView(btnOpenSettings, marginBottom(16))

        val switchBotEnabled = SwitchMaterial(this).apply {
            text = "Ativar Resposta Automática"
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            isChecked = prefs.isBotEnabled
        }
        root.addView(switchBotEnabled, marginBottom(8))

        val switchIgnoreGroups = SwitchMaterial(this).apply {
            text = "Ignorar mensagens de grupos"
            isChecked = prefs.ignoreGroups
        }
        root.addView(switchIgnoreGroups, marginBottom(16))

        val lblApiKey = TextView(this).apply {
            text = "Chave da API (Google AI Studio):"
            setTypeface(null, Typeface.BOLD)
        }
        root.addView(lblApiKey)

        val etApiKey = EditText(this).apply {
            hint = "AIzaSy..."
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setText(prefs.apiKey)
        }
        root.addView(etApiKey, marginBottom(16))

        val lblPrompt = TextView(this).apply {
            text = "Instruções de Atendimento (Prompt):"
            setTypeface(null, Typeface.BOLD)
        }
        root.addView(lblPrompt)

        val etSystemPrompt = EditText(this).apply {
            height = (150 * resources.displayMetrics.density).toInt()
            gravity = Gravity.TOP or Gravity.START
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            hint = "Ex: Você é meu assistente no WhatsApp..."
            setText(prefs.systemPrompt)
        }
        root.addView(etSystemPrompt, marginBottom(16))

        val btnSave = Button(this).apply {
            text = "Salvar Configurações"
        }
        root.addView(btnSave)

        tvLastLog = TextView(this).apply {
            setPadding(smallPad, smallPad, smallPad, smallPad)
            setBackgroundColor(Color.parseColor("#F5F5F5"))
            text = "Última atividade: Nenhuma mensagem respondida ainda."
            textSize = 13f
        }
        val logParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = (20 * resources.displayMetrics.density).toInt()
        }
        root.addView(tvLastLog, logParams)

        scrollView.addView(root)
        setContentView(scrollView)

        switchBotEnabled.setOnCheckedChangeListener { _, isChecked ->
            prefs.isBotEnabled = isChecked
        }

        switchIgnoreGroups.setOnCheckedChangeListener { _, isChecked ->
            prefs.ignoreGroups = isChecked
        }

        btnOpenSettings.setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        btnSave.setOnClickListener {
            prefs.apiKey = etApiKey.text.toString()
            prefs.systemPrompt = etSystemPrompt.text.toString()
            Toast.makeText(this, "Configurações salvas!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun marginBottom(dp: Int): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = (dp * resources.displayMetrics.density).toInt()
        }
    }

    override fun onResume() {
        super.onResume()
        updateStatusUI()
    }

    private fun updateStatusUI() {
        if (isNotificationServiceEnabled()) {
            tvPermissionStatus.text = "Permissão de Notificação: ATIVA"
            tvPermissionStatus.setTextColor(Color.parseColor("#1B5E20"))
        } else {
            tvPermissionStatus.text = "Permissão de Notificação: DESATIVADA (Clique abaixo)"
            tvPermissionStatus.setTextColor(Color.parseColor("#B71C1C"))
        }
        tvLastLog.text = "Última atividade:\n${prefs.lastLog}"
    }

    private fun isNotificationServiceEnabled(): Boolean {
        val pkgName = packageName
        val flat = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
        if (!TextUtils.isEmpty(flat)) {
            val names = flat.split(":")
            for (name in names) {
                val cn = ComponentName.unflattenFromString(name)
                if (cn != null && TextUtils.equals(pkgName, cn.packageName)) {
                    return true
                }
            }
        }
        return false
    }
}
