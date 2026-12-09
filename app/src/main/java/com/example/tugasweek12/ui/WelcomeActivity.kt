package com.example.tugasweek12.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.tugasweek12.R

class WelcomeActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_welcome)

        val rootView = findViewById<View>(R.id.welcomeRoot)
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(0, bars.top, 0, bars.bottom)
            insets
        }

        val prefs = getSharedPreferences("lokarasa_session", MODE_PRIVATE)
        val openMainAction = { name: String, guest: Boolean ->
            prefs.edit().putString("name", name).putBoolean("guest", guest).apply()
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }

        findViewById<Button>(R.id.btnStartExplore).setOnClickListener {
            val input = EditText(this).apply { hint = "Nama, email, atau NIM"; setSingleLine(true) }
            MaterialAlertDialogBuilder(this).setTitle("Masuk ke LokaRasa").setMessage("Masukkan nama untuk sesi lokal.")
                .setView(input).setNegativeButton("Batal", null).setPositiveButton("Masuk") { _, _ ->
                    val name = input.text.toString().trim()
                    if (name.isBlank()) Toast.makeText(this, "Isi nama atau pilih langsung jelajah.", Toast.LENGTH_SHORT).show()
                    else openMainAction(name, false)
                }.show()
        }
        findViewById<Button>(R.id.btnSkipWelcome).apply { text = "Langsung Jelajah" }.setOnClickListener { openMainAction("Tamu", true) }
    }
}
