package com.iaapp

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ServiceCompat
import java.util.Locale
import kotlin.math.abs

class FloatingService : Service() {
    private lateinit var janela: WindowManager
    private lateinit var quadrado: TextView
    private lateinit var voz: TextToSpeech
    private var ouvido: SpeechRecognizer? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val canal = NotificationChannel("ia", "IA App", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
        val aviso = Notification.Builder(this, "ia")
            .setContentTitle("IA ligada")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .build()
        val tipo = if (Build.VERSION.SDK_INT >= 30) ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else 0
        ServiceCompat.startForeground(this, 1, aviso, tipo)

        voz = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) voz.language = Locale("pt", "BR")
        }
        criarQuadrado()
    }

    private fun criarQuadrado() {
        janela = getSystemService(WindowManager::class.java)
        quadrado = TextView(this)
        quadrado.text = "IA"
        quadrado.textSize = 18f
        quadrado.setTextColor(Color.WHITE)
        quadrado.setBackgroundColor(Color.rgb(60, 60, 200))
        quadrado.gravity = Gravity.CENTER

        val lado = (56 * resources.displayMetrics.density).toInt()
        val p = WindowManager.LayoutParams(
            lado, lado,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        p.gravity = Gravity.TOP or Gravity.START
        p.x = 20
        p.y = 300

        var inicioX = 0
        var inicioY = 0
        var dedoX = 0f
        var dedoY = 0f
        var arrastou = false

        quadrado.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    inicioX = p.x
                    inicioY = p.y
                    dedoX = e.rawX
                    dedoY = e.rawY
                    arrastou = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - dedoX
                    val dy = e.rawY - dedoY
                    if (abs(dx) > 15 || abs(dy) > 15) arrastou = true
                    if (arrastou) {
                        p.x = inicioX + dx.toInt()
                        p.y = inicioY + dy.toInt()
                        janela.updateViewLayout(quadrado, p)
                    }
                }
                MotionEvent.ACTION_UP -> if (!arrastou) ouvir()
            }
            true
        }
        janela.addView(quadrado, p)
    }

    private fun ouvir() {
        ouvido?.destroy()
        val novo = SpeechRecognizer.createSpeechRecognizer(this)
        ouvido = novo
        novo.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { quadrado.text = "..." }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}

            override fun onError(error: Int) {
                quadrado.text = "IA"
                falar("Não entendi, mestre. Erro $error")
            }

            override fun onResults(results: Bundle?) {
                quadrado.text = "IA"
                val texto = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull() ?: return
                Cerebro.executar(this@FloatingService, texto, this@FloatingService::falar)
            }
        })
        val pedido = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        pedido.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        pedido.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
        novo.startListening(pedido)
    }

    private fun falar(frase: String) {
        Toast.makeText(this, frase, Toast.LENGTH_LONG).show()
        voz.speak(frase, TextToSpeech.QUEUE_FLUSH, null, "ia")
    }

    override fun onDestroy() {
        ouvido?.destroy()
        voz.shutdown()
        janela.removeView(quadrado)
        super.onDestroy()
    }
}
