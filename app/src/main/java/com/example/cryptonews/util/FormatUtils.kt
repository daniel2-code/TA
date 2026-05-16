package com.example.cryptonews.util

import java.text.DecimalFormat
import java.util.Locale

object FormatUtils {
    private const val USD_TO_IDR = 16000.0

    fun formatIdr(usdValue: Double): String {
        val idrValue = usdValue * USD_TO_IDR
        val formatter = DecimalFormat("#,###.##")
        return "Rp${formatter.format(idrValue)}"
    }

    fun formatUsd(value: Double): String {
        val formatter = DecimalFormat("#,###.##")
        return "$${formatter.format(value)}"
    }

    fun formatLargeNumberIdr(usdValue: Double): String {
        val value = usdValue * USD_TO_IDR
        return when {
            value >= 1_000_000_000_000_000 -> String.format("%.2f quadrillion", value / 1_000_000_000_000_000)
            value >= 1_000_000_000_000 -> String.format("%.2f trillion", value / 1_000_000_000_000)
            value >= 1_000_000_000 -> String.format("%.2f billion", value / 1_000_000_000)
            value >= 1_000_000 -> String.format("%.2f million", value / 1_000_000)
            else -> String.format("%,.2f", value)
        }
    }

    fun formatPercent(value: Double): String {
        return "${if (value >= 0) "+" else ""}${String.format("%.2f", value)}%"
    }
}
