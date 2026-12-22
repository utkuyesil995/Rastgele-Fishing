package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.AnalysisUiState
import com.example.domain.model.FishAnalysis
import com.example.ui.theme.ClassicGrayButton
import com.example.ui.theme.ClassicTopBarBlue
import com.example.ui.theme.FieldBoxBorder
import com.example.ui.theme.SystemDefaultCaptionStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultScreen(
    uiState: AnalysisUiState,
    onBack: () -> Unit,
    onRetakePhoto: () -> Unit,
    onImageSelected: (Uri) -> Unit,
    onRetry: () -> Unit
) {
    BackHandler { onBack() }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let(onImageSelected)
    }

    val previewBitmap: Bitmap? = when (uiState) {
        is AnalysisUiState.Analyzing -> uiState.bitmap
        is AnalysisUiState.Success -> uiState.bitmap
        is AnalysisUiState.Error -> uiState.bitmap
        AnalysisUiState.Idle -> null
    }

    Scaffold(
        containerColor = Color.White,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.result_title),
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
                        modifier = Modifier.testTag("result_back_button")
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (previewBitmap != null) {
                    val imageBitmap = remember(previewBitmap) { previewBitmap.asImageBitmap() }
                    Card(
                        shape = RectangleShape,
                        border = BorderStroke(1.dp, FieldBoxBorder),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    ) {
                        Image(
                            bitmap = imageBitmap,
                            contentDescription = stringResource(R.string.cd_captured_fish),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                when (uiState) {
                    is AnalysisUiState.Analyzing -> {
                        AnalyzingCard()
                    }

                    is AnalysisUiState.Error -> {
                        ErrorCard(
                            message = uiState.message,
                            canRetry = uiState.bitmap != null,
                            onRetry = onRetry,
                            onRetakePhoto = onRetakePhoto
                        )
                    }

                    is AnalysisUiState.Success -> {
                        AnimatedVisibility(visible = true, enter = fadeIn()) {
                            if (uiState.result.isFish) {
                                FishResultContent(result = uiState.result)
                            } else {
                                NotAFishCard(
                                    note = uiState.result.summaryNote,
                                    onRetakePhoto = onRetakePhoto
                                )
                            }
                        }
                    }

                    AnalysisUiState.Idle -> Unit
                }

                if (uiState !is AnalysisUiState.Analyzing) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = onRetakePhoto,
                            shape = RectangleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ClassicGrayButton,
                                contentColor = Color.Black
                            ),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 2.dp,
                                pressedElevation = 1.dp
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("new_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.action_new_photo),
                                style = SystemDefaultCaptionStyle
                            )
                        }

                        Button(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RectangleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ClassicGrayButton,
                                contentColor = Color.Black
                            ),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 2.dp,
                                pressedElevation = 1.dp
                            ),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("result_gallery_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoLibrary,
                                contentDescription = stringResource(R.string.cd_gallery),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun AnalyzingCard() {
    Surface(
        shape = RectangleShape,
        color = Color.White,
        border = BorderStroke(1.dp, FieldBoxBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CircularProgressIndicator(
                color = Color.Black,
                strokeWidth = 3.5.dp,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = stringResource(R.string.analyzing_title),
                style = SystemDefaultCaptionStyle,
                color = Color.Black,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.analyzing_subtitle),
                style = SystemDefaultCaptionStyle,
                color = Color.Black,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ErrorCard(
    message: String,
    canRetry: Boolean,
    onRetry: () -> Unit,
    onRetakePhoto: () -> Unit
) {
    Surface(
        shape = RectangleShape,
        color = Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = message,
                style = SystemDefaultCaptionStyle,
                color = MaterialTheme.colorScheme.error
            )
            if (canRetry) {
                Button(
                    onClick = onRetry,
                    shape = RectangleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ClassicGrayButton,
                        contentColor = Color.Black
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 2.dp,
                        pressedElevation = 1.dp
                    ),
                    modifier = Modifier.testTag("retry_analysis_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_retry),
                        style = SystemDefaultCaptionStyle
                    )
                }
            } else {
                Button(
                    onClick = onRetakePhoto,
                    shape = RectangleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ClassicGrayButton,
                        contentColor = Color.Black
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 2.dp,
                        pressedElevation = 1.dp
                    )
                ) {
                    Text(
                        text = stringResource(R.string.action_new_photo),
                        style = SystemDefaultCaptionStyle
                    )
                }
            }
        }
    }
}

@Composable
private fun NotAFishCard(
    note: String,
    onRetakePhoto: () -> Unit
) {
    Surface(
        shape = RectangleShape,
        color = Color.White,
        border = BorderStroke(1.dp, FieldBoxBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.not_fish_title),
                style = SystemDefaultCaptionStyle,
                color = Color.Black
            )
            if (note.isNotBlank()) {
                Text(
                    text = note,
                    style = SystemDefaultCaptionStyle,
                    color = Color.Black
                )
            }
            Button(
                onClick = onRetakePhoto,
                shape = RectangleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ClassicGrayButton,
                    contentColor = Color.Black
                ),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 2.dp,
                    pressedElevation = 1.dp
                ),
                modifier = Modifier.testTag("not_fish_retake_button")
            ) {
                Text(
                    text = stringResource(R.string.action_new_photo),
                    style = SystemDefaultCaptionStyle
                )
            }
        }
    }
}

@Composable
private fun FishResultContent(result: FishAnalysis) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Species Card
        Surface(
            shape = RectangleShape,
            color = Color.White,
            border = BorderStroke(1.dp, FieldBoxBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.section_species),
                    style = SystemDefaultCaptionStyle,
                    color = Color.Black
                )

                Text(
                    text = result.speciesName,
                    style = SystemDefaultCaptionStyle,
                    color = Color.Black
                )

                if (result.scientificName.isNotBlank()) {
                    Text(
                        text = result.scientificName,
                        style = SystemDefaultCaptionStyle,
                        color = Color.Black
                    )
                }

                if (result.summaryNote.isNotBlank()) {
                    HorizontalDivider(
                        color = FieldBoxBorder.copy(alpha = 0.4f),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    Text(
                        text = result.summaryNote,
                        style = SystemDefaultCaptionStyle,
                        color = Color.Black
                    )
                }
            }
        }

        // 2. Estimated Length Card
        Surface(
            shape = RectangleShape,
            color = Color.White,
            border = BorderStroke(1.dp, FieldBoxBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.section_length),
                    style = SystemDefaultCaptionStyle,
                    color = Color.Black
                )
                Text(
                    text = result.estimatedLengthCm,
                    style = SystemDefaultCaptionStyle,
                    color = Color.Black
                )
                if (result.typicalLengthRange.isNotBlank()) {
                    Text(
                        text = result.typicalLengthRange,
                        style = SystemDefaultCaptionStyle,
                        color = Color.Black
                    )
                }
            }
        }

        // 3. Where to Catch Card
        BulletSectionCard(
            title = stringResource(R.string.section_habitat),
            items = result.whereToCatch
        )

        // 4. Tackle & Gear Card
        BulletSectionCard(
            title = stringResource(R.string.section_tackle),
            items = result.recommendedTackle
        )
    }
}

@Composable
private fun BulletSectionCard(
    title: String,
    items: List<String>
) {
    Surface(
        shape = RectangleShape,
        color = Color.White,
        border = BorderStroke(1.dp, FieldBoxBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = SystemDefaultCaptionStyle,
                color = Color.Black
            )

            items.forEach { entry ->
                Text(
                    text = "• $entry",
                    style = SystemDefaultCaptionStyle,
                    color = Color.Black
                )
            }
        }
    }
}
