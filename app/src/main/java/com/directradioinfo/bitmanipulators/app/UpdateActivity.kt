package com.directradioinfo.bitmanipulators.app

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.directradioinfo.bitmanipulators.app.databinding.ActivityUpdateBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class UpdateActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_VERSION = "extra_version"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_NOTES = "extra_notes"
        const val EXTRA_HTML_URL = "extra_html_url"
        const val EXTRA_DOWNLOAD_URL = "extra_download_url"
    }

    private lateinit var binding: ActivityUpdateBinding
    private val uiScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var activeDownloadUrl: String? = null

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        updateNotificationBanner()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityUpdateBinding.inflate(layoutInflater)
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

        binding.tvInstalledVersion.text = getString(
            R.string.label_installed_version,
            BuildConfig.VERSION_NAME,
        )

        binding.btnCheckAgain.setOnClickListener { checkForUpdates() }

        binding.btnDownload.setOnClickListener {
            val url = activeDownloadUrl ?: return@setOnClickListener
            openUrl(url)
        }

        binding.btnOpenRadioInfo.setOnClickListener {
            when (RadioInfoLauncher.launch(this)) {
                is LaunchResult.Success -> finish()
                is LaunchResult.Failure -> {
                    Toast.makeText(this, R.string.toast_radio_info_blocked, Toast.LENGTH_LONG).show()
                }
            }
        }

        binding.btnEnableNotifications.setOnClickListener {
            requestOrOpenNotificationSettings()
        }

        updateNotificationBanner()

        val extraVersion = intent.getStringExtra(EXTRA_VERSION)
        if (!extraVersion.isNullOrBlank()) {
            val release = ReleaseInfo(
                version = extraVersion,
                title = intent.getStringExtra(EXTRA_TITLE) ?: "v$extraVersion",
                notes = intent.getStringExtra(EXTRA_NOTES).orEmpty(),
                htmlUrl = intent.getStringExtra(EXTRA_HTML_URL).orEmpty(),
                downloadUrl = intent.getStringExtra(EXTRA_DOWNLOAD_URL)
                    ?: intent.getStringExtra(EXTRA_HTML_URL).orEmpty(),
            )
            showUpdateAvailable(release)
        } else {
            checkForUpdates()
        }
    }

    override fun onResume() {
        super.onResume()
        updateNotificationBanner()
    }

    override fun onDestroy() {
        uiScope.cancel()
        super.onDestroy()
    }

    private fun updateNotificationBanner() {
        val enabled = UpdateNotifier.hasNotificationPermission(this)
        binding.cardNotifications.visibility = if (enabled) View.GONE else View.VISIBLE
    }

    private fun requestOrOpenNotificationSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !UpdateNotifier.hasNotificationPermission(this)
        ) {
            val shouldShowRationale = ActivityCompat.shouldShowRequestPermissionRationale(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            )
            if (shouldShowRationale || !UpdatePrefs.hasAskedNotificationPermission(this)) {
                UpdatePrefs.markAskedNotificationPermission(this)
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }

        val settingsIntent = Intent().apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                action = Settings.ACTION_APP_NOTIFICATION_SETTINGS
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            } else {
                action = Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                data = Uri.fromParts("package", packageName, null)
            }
        }
        try {
            startActivity(settingsIntent)
        } catch (_: Throwable) {
            Toast.makeText(this, R.string.toast_settings_unavailable, Toast.LENGTH_SHORT).show()
        }
    }

    private fun checkForUpdates() {
        binding.progressUpdate.visibility = View.VISIBLE
        binding.btnDownload.visibility = View.GONE
        binding.btnCheckAgain.isEnabled = false
        binding.tvStatusTitle.text = getString(R.string.status_checking_updates)
        binding.tvStatusDetails.text = getString(R.string.status_checking_updates_desc)

        uiScope.launch {
            val result = withContext(Dispatchers.IO) {
                UpdateChecker.checkLatestRelease()
            }
            UpdatePrefs.setLastCheckMs(applicationContext, System.currentTimeMillis())
            binding.progressUpdate.visibility = View.GONE
            binding.btnCheckAgain.isEnabled = true

            when (result) {
                is UpdateCheckResult.UpdateAvailable -> showUpdateAvailable(result.release)
                is UpdateCheckResult.UpToDate -> {
                    activeDownloadUrl = null
                    binding.btnDownload.visibility = View.GONE
                    binding.tvStatusTitle.text = getString(R.string.status_up_to_date)
                    binding.tvStatusDetails.text = if (result.latestVersion != null) {
                        getString(R.string.status_up_to_date_with_version, result.latestVersion)
                    } else {
                        getString(R.string.status_no_releases_yet)
                    }
                }
                is UpdateCheckResult.Error -> {
                    activeDownloadUrl = null
                    binding.btnDownload.visibility = View.GONE
                    binding.tvStatusTitle.text = getString(R.string.status_check_failed)
                    binding.tvStatusDetails.text = result.message
                }
            }
        }
    }

    private fun showUpdateAvailable(release: ReleaseInfo) {
        activeDownloadUrl = release.downloadUrl.ifBlank { release.htmlUrl }
        binding.progressUpdate.visibility = View.GONE
        binding.btnCheckAgain.isEnabled = true
        binding.btnDownload.visibility = View.VISIBLE
        binding.tvStatusTitle.text = getString(R.string.status_update_available, release.version)
        binding.tvStatusDetails.text = if (release.notes.isNotBlank()) {
            release.notes
        } else {
            getString(R.string.status_update_available_desc, release.title)
        }
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Throwable) {
            Toast.makeText(this, R.string.toast_browser_unavailable, Toast.LENGTH_SHORT).show()
        }
    }
}
