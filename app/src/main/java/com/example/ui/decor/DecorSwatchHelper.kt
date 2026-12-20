package com.example.ui.decor

import androidx.annotation.DrawableRes
import com.example.R
import java.text.NumberFormat
import java.util.Locale

@DrawableRes
fun decorSwatchDrawable(swatchKey: String): Int = when (swatchKey) {
    "marmorino" -> R.drawable.img_decor_marmorino_1797798443023
    "concreto" -> R.drawable.img_decor_concreto_1797798442010
    "cadoro" -> R.drawable.img_decor_cadoro_1797798442540
    "gypsum" -> R.drawable.img_decor_gypsum_1797798442908
    else -> R.drawable.img_decor_marmorino_1797798443023
}

fun formatMoney(amount: Double, currency: String): String {
    return if (currency == "USD") {
        "${String.format(Locale.US, "%,.2f", amount)} $"
    } else {
        "${NumberFormat.getNumberInstance(Locale.US).format(amount.toLong())} د.ع"
    }
}
