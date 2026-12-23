package com.iaapp

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.text.Normalizer

class AcaoService : AccessibilityService() {
    companion object {
        var instancia: AcaoService? = null
    }

    override fun onServiceConnected() {
        instancia = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onDestroy() {
        instancia = null
        super.onDestroy()
    }

    fun rolar(paraBaixo: Boolean) {
        val tela = resources.displayMetrics
        val x = tela.widthPixels / 2f
        val alto = tela.heightPixels * 0.25f
        val baixo = tela.heightPixels * 0.75f
        val caminho = Path()
        caminho.moveTo(x, if (paraBaixo) baixo else alto)
        caminho.lineTo(x, if (paraBaixo) alto else baixo)
        gesto(caminho, 300)
    }

    private fun gesto(caminho: Path, tempo: Long) {
        val traco = GestureDescription.StrokeDescription(caminho, 0, tempo)
        dispatchGesture(GestureDescription.Builder().addStroke(traco).build(), null, null)
    }

    private fun simples(s: CharSequence?): String =
        Normalizer.normalize(s ?: "", Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase()

    fun tocar(nome: String): Boolean {
        val raiz = rootInActiveWindow ?: return false
        val alvo = procurar(raiz, simples(nome)) ?: return false
        var no: AccessibilityNodeInfo? = alvo
        while (no != null) {
            if (no.isClickable && no.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
            no = no.parent
        }
        val area = Rect()
        alvo.getBoundsInScreen(area)
        val caminho = Path()
        caminho.moveTo(area.exactCenterX(), area.exactCenterY())
        gesto(caminho, 50)
        return true
    }

    private fun procurar(no: AccessibilityNodeInfo, nome: String): AccessibilityNodeInfo? {
        if (no.isVisibleToUser &&
            (simples(no.text).contains(nome) || simples(no.contentDescription).contains(nome))
        ) return no
        for (i in 0 until no.childCount) {
            val filho = no.getChild(i) ?: continue
            val achado = procurar(filho, nome)
            if (achado != null) return achado
        }
        return null
    }
}
