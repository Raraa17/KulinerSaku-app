package com.example.tugasweek12.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.tugasweek12.R
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

class WelcomeActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_welcome)

        val rootView = findViewById<View>(R.id.welcomeRoot)
        val headerView = findViewById<View>(R.id.layoutWelcomeHeader)
        val density = resources.displayMetrics.density
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            headerView.setPadding(
                (20 * density).toInt(),
                bars.top + (24 * density).toInt(),
                (20 * density).toInt(),
                (40 * density).toInt()
            )
            view.setPadding(0, 0, 0, bars.bottom)
            insets
        }

        val prefs = getSharedPreferences("lokarasa_session", MODE_PRIVATE)
        val tilLoginName = findViewById<TextInputLayout>(R.id.tilLoginName)
        val etLoginName = findViewById<TextInputEditText>(R.id.etLoginName)

        val savedName = prefs.getString("name", "") ?: ""
        val isGuest = prefs.getBoolean("guest", true)
        if (savedName.isNotBlank() && !isGuest) {
            etLoginName.setText(savedName)
        }

        val openMainAction = { name: String, guest: Boolean ->
            prefs.edit()
                .putString("name", name)
                .putBoolean("guest", guest)
                .apply()
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }

        findViewById<Button>(R.id.btnStartExplore).setOnClickListener {
            val rawName = etLoginName.text?.toString()?.trim().orEmpty()
            if (rawName.isBlank()) {
                tilLoginName.error = "Isi Nama / Email / NIM, atau pilih Masuk Tamu"
            } else {
                tilLoginName.error = null
                openMainAction(rawName, false)
            }
        }

        findViewById<Button>(R.id.btnSkipWelcome).setOnClickListener {
            tilLoginName.error = null
            openMainAction("Tamu Loka Rasa", true)
        }
    }
}
