package com.personalhub.blocker

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 64, 48, 48)
        }

        val title = TextView(this).apply {
            text = "Personal Hub — Permanent Blocker"
            textSize = 20f
        }
        statusText = TextView(this).apply {
            textSize = 14f
            setPadding(0, 24, 0, 32)
        }

        val adminBtn = Button(this).apply {
            text = "1. Enable Anti-Uninstall (Device Admin)"
            setOnClickListener {
                val comp = ComponentName(this@MainActivity, BlockerDeviceAdminReceiver::class.java)
                val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                    putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, comp)
                    putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Prevents uninstalling the blocker.")
                }
                startActivity(intent)
            }
        }

        val accessBtn = Button(this).apply {
            text = "2. Enable Accessibility Blocker"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        val bankingBtn = Button(this).apply {
            text = "3. Banking Break (2 mins)"
            setOnClickListener {
                val svc = BlockerAccessibilityService.instance
                if (svc != null) {
                    KeepAliveService.startBankingBreak(this@MainActivity)
                    svc.takeBankingBreak()
                    Toast.makeText(
                        this@MainActivity,
                        "2-min Banking Break started! Open your banking app now.",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    Toast.makeText(
                        this@MainActivity,
                        "Blocker is already paused — open your banking app!",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        layout.addView(title)
        layout.addView(statusText)
        layout.addView(adminBtn)
        layout.addView(accessBtn)
        layout.addView(bankingBtn)
        setContentView(layout)
        refreshUI()
    }

    override fun onResume() {
        super.onResume()
        KeepAliveService.ensureRunning(this)
        refreshUI()
    }

    private fun refreshUI() {
        val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val comp = ComponentName(this, BlockerDeviceAdminReceiver::class.java)
        val adminActive = dpm.isAdminActive(comp)

        statusText.text = buildString {
            append("Permanently Blocking (Apps + Browsers):\n")
            append("• Facebook & Instagram\n")
            append("• YouTube Shorts (normal YouTube stays working)\n")
            append("• Twitter / X & TikTok\n\n")
            append("Anti-Uninstall (Device Admin): ")
            append(if (adminActive) "ACTIVE (Locked)" else "Not enabled yet — tap Step 1")
        }
    }
}
