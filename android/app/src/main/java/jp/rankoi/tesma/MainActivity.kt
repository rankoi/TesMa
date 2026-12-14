package jp.rankoi.tesma

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import jp.rankoi.tesma.prefs.Prefs
import jp.rankoi.tesma.ui.AppRoot
import jp.rankoi.tesma.ui.AppViewModel
import jp.rankoi.tesma.ui.theme.TesMaTheme

class MainActivity : ComponentActivity() {

    private val viewModel: AppViewModel by viewModels()

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* 結果は不使用 */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()
        setContent {
            TesMaTheme {
                AppRoot(viewModel)
            }
        }
    }

    /** §7.2: Android 13+ は初回起動時に POST_NOTIFICATIONS 権限を要求。 */
    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < 33) return
        val prefs = Prefs(this)
        if (prefs.notificationPermissionAsked) return
        prefs.notificationPermissionAsked = true
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}