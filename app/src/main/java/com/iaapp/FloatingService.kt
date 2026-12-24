package com.iaapp

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Outline
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ServiceCompat
import java.io.File
import java.util.Locale
import kotlin.math.abs

class FloatingService : Service() {
    private lateinit var janela: WindowManager
    private lateinit var botao: View
    private lateinit var voz: TextToSpeech
    private var ouvido: SpeechRecognizer? = null
    private val ui = Handler(Looper.getMainLooper())
    private var ligado = true
    private var falando = false
    private val comecar = Runnable { ouvir() }
    private val fechar = Runnable { ouvido?.stopListening() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val canal = NotificationChannel("ia", "IA App", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
        val aviso = Notification.Builder(this, "ia")
            .setContentTitle("IA ligada e ouvindo")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .build()
        val tipo = if (Build.VERSION.SDK_INT >= 30) ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else 0
        ServiceCompat.startForeground(this, 1, aviso, tipo)
        criarBotao()

        voz = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) prepararVoz()
        }
    }

    private fun prepararVoz() {
        voz.language = Locale("pt", "BR")
        val vozes = voz.voices
            ?.filter { it.locale.language == "pt" && it.locale.country == "BR" }
            ?.sortedBy { it.name }
        if (!vozes.isNullOrEmpty()) {
            val escolha = getSharedPreferences("ia", Context.MODE_PRIVATE).getInt("voz", 0)
            voz.voice = vozes[escolha % vozes.size]
        }
        voz.setSpeechRate(1.05f)
        voz.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onDone(id: String?) { acabouDeFalar() }
            @Deprecated("antigo")
            override fun onError(id: String?) { acabouDeFalar() }
        })
        falar("Oi, mestre. Estou ouvindo.")
    }

    private fun acabouDeFalar() {
        ui.post {
            falando = false
            agendar(500)
        }
    }

    private fun agendar(ms: Long) {
        ui.removeCallbacks(comecar)
        if (ligado && !falando) ui.postDelayed(comecar, ms)
    }

    private fun criarBotao() {
        janela = getSystemService(WindowManager::class.java)
        val arquivo = File(filesDir, "foto.png")
        val foto = if (arquivo.exists()) BitmapFactory.decodeFile(arquivo.path) else null
        botao = if (foto != null) {
            ImageView(this).apply {
                setImageBitmap(foto)
                scaleType = ImageView.ScaleType.CENTER_CROP
            }
        } else {
            TextView(this).apply {
                text = "🤖"
                textSize = 28f
                gravity = Gravity.CENTER
            }
        }
        val fundo = GradientDrawable()
        fundo.shape = GradientDrawable.OVAL
        fundo.setColor(Color.rgb(60, 60, 200))
        botao.background = fundo
        botao.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setOval(0, 0, view.width, view.height)
            }
        }
        botao.clipToOutline = true

        val lado = (60 * resources.displayMetrics.density).toInt()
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

        botao.setOnTouchListener { _, e ->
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
                        janela.updateViewLayout(botao, p)
                    }
                }
                MotionEvent.ACTION_UP -> if (!arrastou) alternar()
            }
            true
        }
        janela.addView(botao, p)
    }

    private fun alternar() {
        ligado = !ligado
        botao.alpha = if (ligado) 1f else 0.4f
        if (ligado) {
            agendar(200)
        } else {
            Cerebro.parar()
            ui.removeCallbacks(comecar)
            ui.removeCallbacks(fechar)
            ouvido?.destroy()
            ouvido = null
        }
    }

    private fun ouvir() {
        if (!ligado || falando) return
        ui.removeCallbacks(fechar)
        ouvido?.destroy()
        val novo = SpeechRecognizer.createSpeechRecognizer(this)
        ouvido = novo
        novo.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onEvent(eventType: Int, params: Bundle?) {}

            override fun onPartialResults(partialResults: Bundle?) {
                if (novo !== ouvido) return
                ui.removeCallbacks(fechar)
                ui.postDelayed(fechar, 1500)
            }

            override fun onError(error: Int) {
                if (novo !== ouvido) return
                ui.removeCallbacks(fechar)
                agendar(1000)
            }

            override fun onResults(results: Bundle?) {
                if (novo !== ouvido) return
                ui.removeCallbacks(fechar)
                val texto = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.trim() ?: ""
                agendar(600)
                if (texto.isEmpty()) return
                val t = texto.lowercase()
                if (t == "para" || t == "pare") {
                    Cerebro.parar()
                    falar("Parei, mestre.")
                } else if (!Cerebro.ocupado) {
                    Cerebro.executar(this@FloatingService, texto, this@FloatingService::falar)
                }
            }
        })
        val pedido = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        pedido.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        pedido.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
        pedido.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        novo.startListening(pedido)
    }

    private fun falar(frase: String) {
        if (frase.isEmpty()) return
        falando = true
        ui.removeCallbacks(comecar)
        ui.removeCallbacks(fechar)
        ouvido?.destroy()
        ouvido = null
        Toast.makeText(this, frase, Toast.LENGTH_LONG).show()
        if (voz.speak(frase, TextToSpeech.QUEUE_FLUSH, null, "ia") == TextToSpeech.ERROR) {
            acabouDeFalar()
        }
    }

    override fun onDestroy() {
        ligado = false
        Cerebro.parar()
        ui.removeCallbacksAndMessages(null)
        ouvido?.destroy()
        voz.shutdown()
        janela.removeView(botao)
        super.onDestroy()
    }
}
