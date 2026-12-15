package com.exemplo.geminiwhatsapp

import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.exemplo.geminiwhatsapp.R
import com.google.android.material.switchmaterial.SwitchMaterial

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: PrefsManager
    private lateinit var tvPermissionStatus: TextView
    private lateinit var tvLastLog: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = PrefsManager(this)

        tvPermissionStatus = findViewById(R.id.tvPermissionStatus)
        tvLastLog = findViewById(R.id.tvLastLog)
        val btnOpenSettings = findViewById<Button>(R.id.btnOpenSettings)
        val switchBotEnabled = findViewById<SwitchMaterial>(R.id.switchBotEnabled)
        val switchIgnoreGroups = findViewById<SwitchMaterial>(R.id.switchIgnoreGroups)
        val etApiKey = findViewById<EditText>(R.id.etApiKey)
        val etSystemPrompt = findViewById<EditText>(R.id.etSystemPrompt)
        val btnSave = findViewById<Button>(R.id.btnSave)

        etApiKey.setText(prefs.apiKey)
        etSystemPrompt.setText(prefs.systemPrompt)
        switchBotEnabled.isChecked = prefs.isBotEnabled
        switchIgnoreGroups.isChecked = prefs.ignoreGroups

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
