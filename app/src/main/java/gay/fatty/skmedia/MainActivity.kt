package gay.fatty.skmedia

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gay.fatty.skmedia.ui.PermissionScreen
import gay.fatty.skmedia.ui.SkMediaRoot
import gay.fatty.skmedia.ui.SkMediaViewModel
import gay.fatty.skmedia.ui.theme.SkMediaTheme
import gay.fatty.skmedia.util.StoragePermission

class MainActivity : ComponentActivity() {
    private val viewModel: SkMediaViewModel by viewModels()

    private val legacyPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { viewModel.onResume() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SkMediaTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                if (state.permissionGranted) {
                    SkMediaRoot(viewModel)
                } else {
                    PermissionScreen(onRequest = ::requestStorageAccess, onRecheck = viewModel::onResume)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResume()
    }

    private fun requestStorageAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!StoragePermission.openAllFilesSettings(this)) viewModel.onResume()
        } else {
            legacyPermissionLauncher.launch(StoragePermission.legacyPermissions())
        }
    }
}
