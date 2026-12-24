package com.iaapp

import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

object Cerebro {
    private val principal = Handler(Looper.getMainLooper())
    private var rodada = 0

    fun executar(contexto: Context, pedido: String, falar: (String) -> Unit) {
        rodada++
        val t = pedido.lowercase().trim()
        if (t == "para" || t == "pare") {
            falar("Parei, mestre.")
            return
        }
        val curto = Regex("^(abre|abra|abrir|rola|role|desce|sobe|volta|toca|clica) ?.*")
        if (curto.matches(t) && !t.contains(" e ") && !t.contains(" até ")) {
            falar(responder(contexto, pedido))
            return
        }
        falar("Vou fazer, mestre.")
        passo(contexto, pedido, falar, rodada, 1, "")
    }

    private fun passo(c: Context, pedido: String, falar: (String) -> Unit, minha: Int, n: Int, feito: String) {
        if (minha != rodada) return
        if (n > 10) {
            falar("Cheguei no limite de passos, mestre.")
            return
        }
        val tela = AcaoService.instancia
        if (tela == null) {
            falar("Ative a acessibilidade, mestre.")
            return
        }
        tela.foto { imagem ->
            if (imagem == null) {
                falar("Não consegui ver a tela, mestre.")
            } else {
                Thread {
                    try {
                        val r = perguntar(c, pedido, feito, imagem)
                        principal.post {
                            if (minha == rodada) agir(c, pedido, falar, minha, n, feito, r, imagem)
                        }
                    } catch (e: Exception) {
                        principal.post { falar("Deu erro, mestre. " + e.message) }
                    }
                }.start()
            }
        }
    }

    private fun agir(c: Context, pedido: String, falar: (String) -> Unit, minha: Int, n: Int,
                     feito: String, r: JSONObject, imagem: Bitmap) {
        val tela = AcaoService.instancia ?: return
        val acao = r.optString("acao")
        val fala = r.optString("fala")
        when (acao) {
            "toque" -> tela.tocarEm(
                (r.optDouble("x", 500.0) / 1000 * imagem.width).toFloat(),
                (r.optDouble("y", 500.0) / 1000 * imagem.height).toFloat()
            )
            "rolar_baixo" -> tela.rolar(true)
            "rolar_cima" -> tela.rolar(false)
            "voltar" -> tela.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK)
            "abrir" -> responder(c, "abre " + r.optString("app"))
            else -> {
                falar("Terminei, mestre. " + fala)
                return
            }
        }
        val historico = feito + "
