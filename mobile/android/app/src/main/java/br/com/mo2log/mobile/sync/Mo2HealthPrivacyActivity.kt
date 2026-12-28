package br.com.mo2log.mobile.sync

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import br.com.mo2log.mobile.ui.Mo2Colors
import br.com.mo2log.mobile.ui.Mo2Components
import br.com.mo2log.mobile.ui.Mo2Theme
import kotlin.math.roundToInt

/** Aberta pelo Conexao Saude quando a pessoa pergunta por que o app quer ler as corridas. */
class Mo2HealthPrivacyActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        Mo2Theme.apply(this)
        super.onCreate(savedInstanceState)
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        val side = dp(24)
        box.setPadding(side, side, side, side)
        box.addView(text("Suas corridas no Mo² LOG", 26f, Mo2Colors.TextPrimary))
        listOf(
            "O app lê do Conexão Saúde só as corridas: data, horário, distância e duração, além do nome da atividade e do app que gravou. Nada é escrito lá.",
            "Elas servem para marcar o treino planejado como feito e para o histórico, a previsão da prova e as sugestões do coach.",
            "As corridas importadas ficam neste celular e na pasta do app no seu Google Drive. Ninguém mais recebe esses dados e eles não são usados para anúncios.",
            "Para parar, retire a permissão no Conexão Saúde. Para apagar uma corrida importada, exclua no Histórico.",
        ).forEach { paragraph -> box.addView(text(paragraph, 16f, Mo2Colors.TextSecondary)) }
        val link = Mo2Components.actionButton(this, "Ler a política completa", Mo2Colors.Primary, Mo2Colors.OnPrimary)
        link.setOnClickListener {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(POLICY_URL)))
            } catch (_: ActivityNotFoundException) {
                link.text = POLICY_URL
            }
        }
        box.addView(link)
        val scroll = ScrollView(this)
        scroll.setBackgroundColor(Mo2Colors.Background)
        scroll.addView(box)
        scroll.setOnApplyWindowInsetsListener { view: View, insets ->
            @Suppress("DEPRECATION")
            view.setPadding(insets.systemWindowInsetLeft, insets.systemWindowInsetTop, insets.systemWindowInsetRight, insets.systemWindowInsetBottom)
            insets
        }
        setContentView(scroll)
    }

    private fun text(value: String, size: Float, color: Int) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        setPadding(0, 0, 0, dp(16))
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()

    companion object {
        const val POLICY_URL = "https://gabrielsilvarocha.github.io/MoMo-Log/privacidade.html"
    }
}
