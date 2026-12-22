package com.example

import android.content.ActivityNotFoundException
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.appcheck.configureAppCheck
import com.example.domain.model.AppScreen
import com.example.ui.FishViewModel
import com.example.ui.screens.CatchesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.JournalScreen
import com.example.ui.screens.ResultScreen
import com.example.ui.theme.RastgeleFishingTheme
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashScreenView ->
                splashScreenView.remove()
            }
        }

        // Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            RastgeleFishingTheme {
                RastgeleFishingApp()
            }
        }
    }
}

@Composable
fun RastgeleFishingApp(
    viewModel: FishViewModel = viewModel()
) {
    val context = LocalContext.current

    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var pendingPhotoPath by rememberSaveable { mutableStateOf<String?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val path = pendingPhotoPath
        pendingPhotoPath = null
        if (path != null) {
            val file = File(path)
            if (success) {
                viewModel.analyzeCapturedFile(context, file)
            } else {
                file.delete()
            }
        }
    }

    fun launchNativeCamera() {
        val dir = File(context.cacheDir, "captured_fish").apply { mkdirs() }
        val photoFile = File.createTempFile("fish_", ".jpg", dir)
        val photoUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile
        )
        pendingPhotoPath = photoFile.absolutePath
        try {
            takePictureLauncher.launch(photoUri)
        } catch (_: ActivityNotFoundException) {
            pendingPhotoPath = null
            photoFile.delete()
            Toast.makeText(
                context,
                context.getString(R.string.camera_error_init),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    when (currentScreen) {
        AppScreen.Home -> {
            HomeScreen(
                onOpenCamera = ::launchNativeCamera,
                onImageSelected = { uri -> viewModel.analyzeSelectedUri(context, uri) },
                onOpenCatches = viewModel::openCatches,
                onOpenJournal = viewModel::openJournal
            )
        }

        AppScreen.Result -> {
            ResultScreen(
                uiState = uiState,
                onBack = viewModel::navigateHome,
                onRetakePhoto = ::launchNativeCamera,
                onImageSelected = { uri -> viewModel.analyzeSelectedUri(context, uri) },
                onRetry = { viewModel.retryLastAnalysis(context) }
            )
        }

        AppScreen.Catches -> {
            CatchesScreen(
                onBack = viewModel::navigateHome
            )
        }

        AppScreen.Journal -> {
            JournalScreen(
                onBack = viewModel::navigateHome
            )
        }
    }
}
