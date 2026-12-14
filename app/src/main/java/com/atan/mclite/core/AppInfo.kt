package com.atan.mclite.core

object AppInfo {
    const val APP_NAME: String = "MCLite"
    const val DEFAULT_LANGUAGE: String = "en"

    // M0 bootstrap marker retained for compatibility/tests.
    fun bootstrapStatus(): String = "BOOTSTRAP_OK"
}
