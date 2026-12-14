package com.atan.mclite

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.atan.mclite.core.AppInfo

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val status = findViewById<TextView>(R.id.statusText)
        status.text = buildString {
            appendLine("MCLite")
            appendLine("Version: ${BuildConfig.VERSION_NAME}")
            appendLine("Package: ${BuildConfig.APPLICATION_ID}")
            appendLine("Status: ${AppInfo.bootstrapStatus()}")
            appendLine()
            append("M0 foundation initialized. UI/engine features are implemented incrementally in milestones.")
        }
    }
}
