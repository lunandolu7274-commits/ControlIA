package com.iaapp

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import java.text.Normalizer

private fun limpar(s: String): String =
    Normalizer.normalize(s, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase()
        .replace(Regex("[^a-z0-9]"), "")

fun responder(contexto: Context, texto: String): String {
    val t = texto.lowercase().trim()
    val toque = Regex("^(toca|toque|clica|clique) (em |nos |nas |no |na )?(.+)$").find(t)
    val rola = Regex("^(rola|role|desce|desça|próximo|sobe|suba|volta|volte)").find(t)
    if (toque != null || rola != null) {
        val tela = AcaoService.instancia
            ?: return "Ative a acessibilidade, mestre."
        if (toque != null) {
            return if (tela.tocar(toque.groupValues[3])) "Feito, mestre." else "Não achei, mestre."
        }
        when (rola!!.value) {
            "volta", "volte" -> tela.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            "sobe", "suba" -> tela.rolar(false)
            else -> tela.rolar(true)
        }
        return "Feito, mestre."
    }

    val achado = Regex("^(abre|abra|abrir)\\s+(os |as |o |a )?(.+)$")
        .find(t) ?: return "Sim, mestre. Você disse: $texto"
    val nomeFalado = achado.groupValues[3]
    val pedido = limpar(nomeFalado)
    if (pedido.isEmpty()) return "Qual app, mestre?"

    val pm = contexto.packageManager
    val busca = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val apps = pm.queryIntentActivities(busca, 0)
    val nomes = apps.map { it to limpar(it.loadLabel(pm).toString()) }
    val app = (nomes.firstOrNull { it.second == pedido }
        ?: nomes.firstOrNull { it.second.contains(pedido) })?.first

    if (app == null) {
        val tocou = AcaoService.instancia?.tocar(nomeFalado) == true
        return if (tocou) "Feito, mestre." else "Não achei, mestre."
    }

    val abrir = pm.getLaunchIntentForPackage(app.activityInfo.packageName)
        ?: return "Não consigo abrir esse app, mestre."
    abrir.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    contexto.startActivity(abrir)
    return "Abrindo, mestre."
}
