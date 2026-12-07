package com.example.tugasweek12.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.example.tugasweek12.R

class WelcomeActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_welcome)

        val openMainAction = {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }

        findViewById<Button>(R.id.btnStartExplore).setOnClickListener { openMainAction() }
        findViewById<Button>(R.id.btnSkipWelcome).setOnClickListener { openMainAction() }
    }
}
