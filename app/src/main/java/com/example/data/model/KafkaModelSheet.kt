package com.example.data.model

import androidx.annotation.DrawableRes
import com.example.R

data class KafkaExpressionAsset(
    val id: String,
    val label: String,
    @DrawableRes val drawableRes: Int,
)

data class KafkaPoseAsset(
    val id: String,
    val label: String,
    @DrawableRes val drawableRes: Int,
)

object KafkaModelSheet {
    const val CHARACTER_NAME = "Kafka"
    const val CHARACTER_AGE = "21"
    const val CHARACTER_HEIGHT = "168 cm"
    const val CHARACTER_ROLE = "Succubus"
    const val CHARACTER_RACE = "Demon"
    const val CHARACTER_THEME = "Dark Fantasy"
    const val CHARACTER_QUOTE = "「…また、来たの？」"
    const val CHARACTER_BIO =
        "Seorang succubus misterius yang memikat dengan pesona mematikan. Kafka selalu menyimpan rahasia di balik senyumnya."

    val expressions: List<KafkaExpressionAsset> = listOf(
        KafkaExpressionAsset("calm", "Tenang", R.drawable.avatar),
        KafkaExpressionAsset("smile", "Senyum", R.drawable.expr_smile),
        KafkaExpressionAsset("blush", "Tersipu", R.drawable.expr_blush),
        KafkaExpressionAsset("pout", "Serius", R.drawable.expr_pout),
        KafkaExpressionAsset("shock", "Terkejut", R.drawable.expr_shock),
        KafkaExpressionAsset("flustered", "Malu", R.drawable.expr_flustered),
    )

    val poses: List<KafkaPoseAsset> = listOf(
        KafkaPoseAsset("front", "Karakter Utama (UI)", R.drawable.home_karakter),
        KafkaPoseAsset("sheet_front", "Karakter Berdiri (Sheet)", R.drawable.model_home),
        KafkaPoseAsset("chibi", "Chibi Turnaround", R.drawable.kafka_chibi),
        KafkaPoseAsset("sheet", "Model Sheet Lengkap", R.drawable.model_sheet),
    )

    @DrawableRes
    fun expressionDrawable(expressionId: String): Int {
        return expressions.firstOrNull { it.id == expressionId }?.drawableRes ?: R.drawable.avatar
    }
}
