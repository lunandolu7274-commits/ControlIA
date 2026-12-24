package com.iaapp

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.io.File

class MainActivity : AppCompatActivity() {
    private val escolherFoto =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) salvarFoto(uri)
        }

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

        val foto = Button(this)
        foto.text = "Escolher foto"
        foto.setOnClickListener { escolherFoto.launch("image/*") }

        val voz = Button(this)
        voz.text = "Trocar voz"
        voz.setOnClickListener {
            dados.edit().putInt("voz", dados.getInt("voz", 0) + 1).apply()
            stopService(Intent(this, FloatingService::class.java))
            Toast.makeText(this, "Toque em ligar pra ouvir", Toast.LENGTH_SHORT).show()
        }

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
        tela.addView(foto)
        tela.addView(voz)
        tela.addView(ligar)
        tela.addView(desligar)
        setContentView(tela)
    }

    private fun salvarFoto(uri: Uri) {
        val opcoes = BitmapFactory.Options()
        opcoes.inSampleSize = 4
        val imagem = contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opcoes)
        } ?: return
        File(filesDir, "foto.png").outputStream().use {
            imagem.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        stopService(Intent(this, FloatingService::class.java))
        Toast.makeText(this, "Foto salva", Toast.LENGTH_SHORT).show()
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
