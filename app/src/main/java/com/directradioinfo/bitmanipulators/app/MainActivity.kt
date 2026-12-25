package com.directradioinfo.bitmanipulators.app

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.directradioinfo.bitmanipulators.app.databinding.ActivityFallbackBinding

class MainActivity : AppCompatActivity() {

    private var launched = false

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { _ ->
        launchRadioInfoOrShowFallback()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !UpdateNotifier.hasNotificationPermission(this) &&
            !UpdatePrefs.hasAskedNotificationPermission(this)
        ) {
            UpdatePrefs.markAskedNotificationPermission(this)
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }

        launchRadioInfoOrShowFallback()
    }

    private fun launchRadioInfoOrShowFallback() {
        if (launched) return
        launched = true

        UpdateCheckScheduler.enqueueImmediateIfDue(applicationContext)

        when (RadioInfoLauncher.launch(this)) {
            is LaunchResult.Success -> {
                finishAndRemoveTask()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
                } else {
                    @Suppress("DEPRECATION")
                    overridePendingTransition(0, 0)
                }
            }
            is LaunchResult.Failure -> {
                showFallbackUi()
            }
        }
    }

    private fun showFallbackUi() {
        enableEdgeToEdge()
        val binding = ActivityFallbackBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom,
            )
            insets
        }

        binding.btnRetry.setOnClickListener {
            launched = false
            launchRadioInfoOrShowFallback()
        }

        binding.btnOpenDialer.setOnClickListener {
            val clipboard = getSystemService(ClipboardManager::class.java)
            clipboard?.setPrimaryClip(ClipData.newPlainText("Radio Info Code", "*#*#4636#*#*"))
            Toast.makeText(this, R.string.toast_code_copied, Toast.LENGTH_SHORT).show()
            if (!RadioInfoLauncher.openDialerWithSecretCode(this)) {
                Toast.makeText(this, R.string.toast_dialer_unavailable, Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnNetworkSettings.setOnClickListener {
            if (!RadioInfoLauncher.openMobileNetworkSettings(this)) {
                Toast.makeText(this, R.string.toast_settings_unavailable, Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnCheckUpdates.setOnClickListener {
            startActivity(Intent(this, UpdateActivity::class.java))
        }
    }
}
