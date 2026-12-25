package ru.neurorodion.altsvyaz.net

import ru.neurorodion.altsvyaz.BuildConfig

object Config {
    const val API_BASE = "https://bot-1798146787-6207-neurorodion-dev.bothost.tech"
    const val HAS_PRO_TAB = BuildConfig.HAS_PRO_TAB
    val RUSTORE_BUILD: Boolean get() = !BuildConfig.HAS_PRO_TAB
}
