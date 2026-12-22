package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.CatchRepository
import com.example.domain.model.CaughtFish
import com.example.ui.CatchesUiState
import com.example.ui.CatchesViewModel
import com.example.ui.theme.ClassicTopBarBlue
import com.example.ui.theme.FieldBoxBorder
import com.example.ui.theme.SystemDefaultCaptionStyle
import com.example.util.ImageUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatchesScreen(
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val catchesViewModel: CatchesViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                CatchesViewModel(
                    repository = CatchRepository(app)
                )
            }
        }
    )
    val uiState by catchesViewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = Color.White,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.catches_title),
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
                        modifier = Modifier.testTag("catches_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ClassicTopBarBlue,
                    navigationIconContentColor = Color.White,
                    titleContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            CatchesBody(uiState = uiState)
        }
    }
}

@Composable
private fun CatchesBody(uiState: CatchesUiState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (uiState) {
            CatchesUiState.Loading -> {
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

            is CatchesUiState.Error -> {
                Surface(
                    shape = RectangleShape,
                    color = Color.White,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = uiState.message,
                        style = SystemDefaultCaptionStyle,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            is CatchesUiState.Success -> {
                val catches = uiState.catches
                if (catches.isEmpty()) {
                    Surface(
                        shape = RectangleShape,
                        color = Color.White,
                        border = BorderStroke(1.dp, FieldBoxBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.catches_empty),
                            style = SystemDefaultCaptionStyle,
                            color = Color.Black,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    catches.forEach { fish ->
                        CatchItemRow(item = fish)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                val trLocale = remember { Locale.forLanguageTag("tr-TR") }
                val totalCount = catches.size
                val speciesCount = remember(catches) {
                    catches
                        .map { it.speciesName.trim().lowercase(trLocale) }
                        .filter { it.isNotEmpty() }
                        .distinct()
                        .size
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.catches_total_count, totalCount),
                        style = SystemDefaultCaptionStyle,
                        color = Color.Black,
                        modifier = Modifier.testTag("catches_total_count_text")
                    )
                    Text(
                        text = stringResource(R.string.catches_species_count, speciesCount),
                        style = SystemDefaultCaptionStyle,
                        color = Color.Black,
                        modifier = Modifier.testTag("catches_species_count_text")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun CatchItemRow(item: CaughtFish) {
    val decodedBitmap = remember(item.id, item.thumbnailBase64) {
        ImageUtils.decodeBase64Bitmap(item.thumbnailBase64)
    }
    val dateTimeText = remember(item.createdAtMillis) {
        formatCatchTimestamp(item.createdAtMillis)
    }

    Surface(
        shape = RectangleShape,
        color = Color.White,
        border = BorderStroke(1.dp, FieldBoxBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("catch_item_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (decodedBitmap != null) {
                Image(
                    bitmap = remember(decodedBitmap) { decodedBitmap.asImageBitmap() },
                    contentDescription = stringResource(R.string.cd_caught_fish_photo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(96.dp)
                        .height(68.dp)
                )
            } else {
                Surface(
                    shape = RectangleShape,
                    color = Color.White,
                    border = BorderStroke(1.dp, FieldBoxBorder),
                    modifier = Modifier
                        .width(96.dp)
                        .height(68.dp)
                ) {}
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (item.speciesName.isNotBlank()) {
                    Text(
                        text = item.speciesName,
                        style = SystemDefaultCaptionStyle,
                        color = Color.Black
                    )
                }
                Text(
                    text = dateTimeText,
                    style = SystemDefaultCaptionStyle,
                    color = Color.Black
                )
            }
        }
    }
}

private fun formatCatchTimestamp(timestampMillis: Long): String {
    val formatter = SimpleDateFormat("dd.MM.yyyy / HH:mm", Locale.forLanguageTag("tr-TR"))
    return formatter.format(Date(timestampMillis))
}
