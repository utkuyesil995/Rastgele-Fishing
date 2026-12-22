package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.JournalRepository
import com.example.domain.model.JournalEntry
import com.example.ui.JournalUiState
import com.example.ui.JournalViewModel
import com.example.ui.theme.ClassicDialogAccentPink
import com.example.ui.theme.ClassicDialogTextDark
import com.example.ui.theme.ClassicGrayButton
import com.example.ui.theme.ClassicTopBarBlue
import com.example.ui.theme.FieldBoxBorder
import com.example.ui.theme.SystemDefaultCaptionStyle
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class JournalDateSection(
    val headerLabel: String,
    val rows: List<List<JournalEntry>>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val journalViewModel: JournalViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                JournalViewModel(repository = JournalRepository(app))
            }
        }
    )
    val uiState by journalViewModel.uiState.collectAsStateWithLifecycle()

    var selectedEntry by remember { mutableStateOf<JournalEntry?>(null) }
    var pendingMediaPath by rememberSaveable { mutableStateOf<String?>(null) }
    var showInfoDialog by remember { mutableStateOf(false) }

    BackHandler {
        if (selectedEntry != null) {
            selectedEntry = null
        } else {
            onBack()
        }
    }

    val takePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val path = pendingMediaPath
        pendingMediaPath = null
        if (path != null) {
            val file = File(path)
            if (success) {
                journalViewModel.saveCapturedFile(file, isVideo = false)
            } else {
                file.delete()
            }
        }
    }

    val captureVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { success ->
        val path = pendingMediaPath
        pendingMediaPath = null
        if (path != null) {
            val file = File(path)
            if (success) {
                journalViewModel.saveCapturedFile(file, isVideo = true)
            } else {
                file.delete()
            }
        }
    }

    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let(journalViewModel::savePickedUri)
    }

    fun launchCapture(isVideo: Boolean) {
        val file = journalViewModel.createCaptureFile(isVideo)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        pendingMediaPath = file.absolutePath
        try {
            if (isVideo) {
                captureVideoLauncher.launch(uri)
            } else {
                takePhotoLauncher.launch(uri)
            }
        } catch (_: ActivityNotFoundException) {
            pendingMediaPath = null
            file.delete()
            Toast.makeText(
                context,
                context.getString(R.string.camera_error_init),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val activeViewerEntry = selectedEntry
    if (activeViewerEntry != null) {
        JournalMediaViewer(
            entry = activeViewerEntry,
            onBack = { selectedEntry = null },
            onDelete = {
                journalViewModel.deleteEntry(activeViewerEntry)
                selectedEntry = null
            }
        )
        return
    }

    Scaffold(
        containerColor = Color.White,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.journal_title),
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Medium,
                            fontSize = 20.sp,
                            lineHeight = 24.sp,
                            letterSpacing = 0.15.sp
                        ),
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("journal_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showInfoDialog = true },
                        modifier = Modifier.testTag("journal_more_options_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = stringResource(R.string.cd_journal_more_options),
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ClassicTopBarBlue,
                    navigationIconContentColor = Color.White,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
            ) {
                // Action Row matching app theme
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    JournalActionButton(
                        label = stringResource(R.string.journal_add_photo),
                        icon = Icons.Filled.CameraAlt,
                        onClick = { launchCapture(isVideo = false) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("journal_add_photo_button")
                    )
                    JournalActionButton(
                        label = stringResource(R.string.journal_add_video),
                        icon = Icons.Filled.Videocam,
                        onClick = { launchCapture(isVideo = true) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("journal_add_video_button")
                    )
                    JournalActionButton(
                        label = stringResource(R.string.journal_add_gallery),
                        icon = Icons.Filled.PhotoLibrary,
                        onClick = {
                            pickMediaLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("journal_add_gallery_button")
                    )
                }

                when (val state = uiState) {
                    JournalUiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = Color.Black,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    is JournalUiState.Error -> {
                        Surface(
                            shape = RectangleShape,
                            color = Color.White,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = state.message,
                                style = SystemDefaultCaptionStyle,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }

                    is JournalUiState.Success -> {
                        if (state.entries.isEmpty()) {
                            Surface(
                                shape = RectangleShape,
                                color = Color.White,
                                border = BorderStroke(1.dp, FieldBoxBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.journal_empty),
                                    style = SystemDefaultCaptionStyle,
                                    color = Color.Black,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        } else {
                            val todayLabel = stringResource(R.string.journal_today)
                            val yesterdayLabel = stringResource(R.string.journal_yesterday)
                            val sections = remember(state.entries, todayLabel, yesterdayLabel) {
                                groupEntriesByDate(state.entries, todayLabel, yesterdayLabel)
                            }

                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.White),
                                contentPadding = PaddingValues(bottom = 24.dp)
                            ) {
                                sections.forEach { section ->
                                    item(key = "header_${section.headerLabel}") {
                                        Text(
                                            text = section.headerLabel,
                                            style = TextStyle(
                                                fontFamily = FontFamily.SansSerif,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 19.sp,
                                                lineHeight = 24.sp
                                            ),
                                            color = Color.Black,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 8.dp)
                                        )
                                    }
                                    items(
                                        items = section.rows,
                                        key = { row -> "row_${row.first().id}" }
                                    ) { rowEntries ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 2.dp),
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            for (col in 0 until 3) {
                                                val entry = rowEntries.getOrNull(col)
                                                if (entry != null) {
                                                    JournalGridTile(
                                                        entry = entry,
                                                        onClick = { selectedEntry = entry },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                } else {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showInfoDialog) {
        JournalInfoDialog(onDismiss = { showInfoDialog = false })
    }
}

@Composable
private fun JournalActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        shape = RectangleShape,
        contentPadding = PaddingValues(horizontal = 6.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = ClassicGrayButton,
            contentColor = Color.Black
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 2.dp,
            pressedElevation = 1.dp
        ),
        modifier = modifier.height(50.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = SystemDefaultCaptionStyle.copy(fontSize = 14.sp),
            color = Color.Black,
            maxLines = 1
        )
    }
}

@Composable
private fun JournalGridTile(
    entry: JournalEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val previewPath = if (entry.isVideo) entry.thumbnailPath else entry.mediaPath

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .background(Color(0xFFEEEEEE))
            .clickable(onClick = onClick)
            .testTag("journal_grid_tile")
    ) {
        if (previewPath != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(File(previewPath))
                    .crossfade(true)
                    .build(),
                contentDescription = stringResource(R.string.cd_journal_media),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (entry.isVideo) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = stringResource(R.string.cd_journal_video_badge),
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
                if (entry.durationMs > 0L) {
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = formatVideoDuration(entry.durationMs),
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = Color.White
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JournalMediaViewer(
    entry: JournalEntry,
    onBack: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val dateLabel = remember(entry.createdAtMillis) {
        SimpleDateFormat("dd.MM.yyyy / HH:mm", Locale.forLanguageTag("tr-TR"))
            .format(Date(entry.createdAtMillis))
    }

    Scaffold(
        containerColor = Color.White,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = dateLabel,
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Medium,
                            fontSize = 18.sp,
                            lineHeight = 22.sp
                        ),
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("journal_viewer_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("journal_viewer_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.journal_delete),
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ClassicTopBarBlue,
                    navigationIconContentColor = Color.White,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            if (entry.isVideo) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            val controller = MediaController(ctx)
                            controller.setAnchorView(this)
                            setMediaController(controller)
                            setVideoPath(entry.mediaPath)
                            setOnPreparedListener { mp ->
                                mp.isLooping = false
                                start()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(File(entry.mediaPath))
                        .crossfade(true)
                        .build(),
                    contentDescription = stringResource(R.string.cd_journal_media),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

private fun groupEntriesByDate(
    entries: List<JournalEntry>,
    todayLabel: String,
    yesterdayLabel: String
): List<JournalDateSection> {
    val trLocale = Locale.forLanguageTag("tr-TR")
    val dayMonthFormatter = SimpleDateFormat("d MMM", trLocale)
    val fullDateFormatter = SimpleDateFormat("d MMM yyyy", trLocale)

    val nowCal = Calendar.getInstance()
    val todayYear = nowCal.get(Calendar.YEAR)
    val todayDay = nowCal.get(Calendar.DAY_OF_YEAR)

    val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val yesterdayYear = yesterdayCal.get(Calendar.YEAR)
    val yesterdayDay = yesterdayCal.get(Calendar.DAY_OF_YEAR)

    val grouped = linkedMapOf<String, MutableList<JournalEntry>>()
    val entryCal = Calendar.getInstance()

    for (entry in entries) {
        entryCal.timeInMillis = entry.createdAtMillis
        val year = entryCal.get(Calendar.YEAR)
        val day = entryCal.get(Calendar.DAY_OF_YEAR)
        val label = when {
            year == todayYear && day == todayDay -> todayLabel
            year == yesterdayYear && day == yesterdayDay -> yesterdayLabel
            year == todayYear -> dayMonthFormatter.format(Date(entry.createdAtMillis))
            else -> fullDateFormatter.format(Date(entry.createdAtMillis))
        }
        grouped.getOrPut(label) { mutableListOf() }.add(entry)
    }

    return grouped.map { (label, list) ->
        JournalDateSection(
            headerLabel = label,
            rows = list.chunked(3)
        )
    }
}

private fun formatVideoDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}

@Composable
private fun JournalInfoDialog(
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(3.dp),
            color = Color.White,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("journal_info_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 22.dp)
            ) {
                Text(
                    text = stringResource(R.string.journal_info_title),
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Medium,
                        fontSize = 20.sp,
                        lineHeight = 26.sp
                    ),
                    color = ClassicDialogTextDark
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.journal_info_message),
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Normal,
                        fontSize = 15.sp,
                        lineHeight = 22.sp
                    ),
                    color = ClassicDialogTextDark
                )
                Spacer(modifier = Modifier.height(28.dp))
                TextButton(
                    onClick = onDismiss,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("journal_info_got_it_button")
                ) {
                    Text(
                        text = stringResource(R.string.journal_info_got_it),
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            letterSpacing = 0.5.sp
                        ),
                        color = ClassicDialogAccentPink
                    )
                }
            }
        }
    }
}
