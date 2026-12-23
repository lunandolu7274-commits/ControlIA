package com.iaapp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tela = LinearLayout(this)
        tela.orientation = LinearLayout.VERTICAL
        tela.setPadding(48, 96, 48, 48)

        val ligar = Button(this)
        ligar.text = "Ligar IA"
        ligar.setOnClickListener { ligarIA() }

        val desligar = Button(this)
        desligar.text = "Desligar IA"
        desligar.setOnClickListener {
            stopService(Intent(this, FloatingService::class.java))
        }

        tela.addView(ligar)
        tela.addView(desligar)
        setContentView(tela)
    }

    private fun ligarIA() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1)
        } else if (!Settings.canDrawOverlays(this)) {
            startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            )
        } else {
            ContextCompat.startForegroundService(this, Intent(this, FloatingService::class.java))
        }
    }
}
