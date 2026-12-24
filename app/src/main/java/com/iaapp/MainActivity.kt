package com.iaapp

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dados = getSharedPreferences("ia", Context.MODE_PRIVATE)
        val tela = LinearLayout(this)
        tela.orientation = LinearLayout.VERTICAL
        tela.setPadding(48, 96, 48, 48)

        val chave = EditText(this)
        chave.hint = "Chave do Gemini"
        chave.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        chave.setText(dados.getString("chave", ""))

        val regras = EditText(this)
        regras.hint = "Suas regras"
        regras.setText(dados.getString("regras", "Me chame de mestre."))

        val ligar = Button(this)
        ligar.text = "Salvar e ligar IA"
        ligar.setOnClickListener {
            dados.edit()
                .putString("chave", chave.text.toString().trim())
                .putString("regras", regras.text.toString())
                .apply()
            ligarIA()
        }

        val desligar = Button(this)
        desligar.text = "Desligar IA"
        desligar.setOnClickListener {
            stopService(Intent(this, FloatingService::class.java))
        }

        tela.addView(chave)
        tela.addView(regras)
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
