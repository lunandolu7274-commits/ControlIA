package com.iaapp

import android.content.Context
import android.content.Intent
import java.text.Normalizer

private fun limpar(s: String): String =
    Normalizer.normalize(s, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase()
        .replace(Regex("[^a-z0-9]"), "")

fun responder(contexto: Context, texto: String): String {
    val achado = Regex("^\\s*(abre|abra|abrir)\\s+(o |a )?(.+)$", RegexOption.IGNORE_CASE)
        .find(texto) ?: return "Sim, mestre. Você disse: $texto"
    val pedido = limpar(achado.groupValues[3])
    if (pedido.isEmpty()) return "Qual app, mestre?"

    val pm = contexto.packageManager
    val busca = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val apps = pm.queryIntentActivities(busca, 0)
    val nomes = apps.map { it to limpar(it.loadLabel(pm).toString()) }
    val app = (nomes.firstOrNull { it.second == pedido }
        ?: nomes.firstOrNull { it.second.contains(pedido) })?.first
        ?: return "Não achei esse app, mestre."

    val abrir = pm.getLaunchIntentForPackage(app.activityInfo.packageName)
        ?: return "Não consigo abrir esse app, mestre."
    abrir.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    contexto.startActivity(abrir)
    return "Abrindo, mestre."
}
