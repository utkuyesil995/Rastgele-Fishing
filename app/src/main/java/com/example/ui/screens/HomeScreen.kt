package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.theme.ClassicGrayButton
import com.example.ui.theme.ClassicTopBarBlue
import com.example.ui.theme.FeatureCardTitleStyle
import com.example.ui.theme.FieldBoxBorder
import com.example.ui.theme.SystemDefaultCaptionStyle

private const val HERO_LEVREK_PRIMARY_URL =
    "https://www.demonsunglasses.com/cdn/shop/articles/sea-bass-fishing-complete-guide-tips-and-advice_1bbe0964-1888-4b69-a57a-bf37806b7ca1.jpg?v=1789390745"
private const val HERO_LEVREK_FALLBACK_URL =
    "https://commons.wikimedia.org/wiki/Special:FilePath/Dicentrarchus_labrax_LoroParqueTenerife_seabass_IMG_4959.JPG?width=1024"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenCamera: () -> Unit,
    onImageSelected: (Uri) -> Unit,
    onOpenCatches: () -> Unit,
    onOpenJournal: () -> Unit
) {
    val context = LocalContext.current

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let(onImageSelected)
    }

    Scaffold(
        containerColor = Color.White,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.app_name),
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ClassicTopBarBlue,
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
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Hero Card with real Levrek photo
                var heroUrlIndex by remember { mutableIntStateOf(0) }
                val heroUrl = if (heroUrlIndex == 0) {
                    HERO_LEVREK_PRIMARY_URL
                } else {
                    HERO_LEVREK_FALLBACK_URL
                }

                // Hero Levrek photo with caption directly on white background
                Column(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(heroUrl)
                            .addHeader("User-Agent", "RastgeleFishingAndroidApp/1.0")
                            .crossfade(true)
                            .build(),
                        contentDescription = stringResource(R.string.cd_hero_banner),
                        contentScale = ContentScale.Crop,
                        onError = {
                            if (heroUrlIndex == 0) {
                                heroUrlIndex = 1
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    )
                    Text(
                        text = stringResource(R.string.hero_caption_ai_detected_camera),
                        style = SystemDefaultCaptionStyle,
                        color = Color.Black,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
                    )
                }

                // Primary Actions
                val actionButtonTextStyle = SystemDefaultCaptionStyle
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = onOpenCamera,
                            shape = RectangleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp),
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
                                .testTag("open_camera_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_camera_short),
                                style = actionButtonTextStyle,
                                color = Color.Black,
                                maxLines = 1
                            )
                        }

                        Button(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RectangleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp),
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
                                .testTag("pick_gallery_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_gallery_short),
                                style = actionButtonTextStyle,
                                color = Color.Black,
                                maxLines = 1
                            )
                        }
                    }

                    Button(
                        onClick = onOpenCatches,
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
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("my_catches_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_my_catches),
                            style = actionButtonTextStyle,
                            color = Color.Black,
                            maxLines = 1
                        )
                    }

                    Button(
                        onClick = onOpenJournal,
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
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("fish_journal_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_fish_journal),
                            style = actionButtonTextStyle,
                            color = Color.Black,
                            maxLines = 1
                        )
                    }
                }

                // 4 Vertically Stacked Rectangular Boxes with descriptions
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StackedFieldBox(
                        label = stringResource(R.string.feature_species_title),
                        description = stringResource(R.string.feature_species_desc)
                    )
                    StackedFieldBox(
                        label = stringResource(R.string.feature_length_title),
                        description = stringResource(R.string.feature_length_desc)
                    )
                    StackedFieldBox(
                        label = stringResource(R.string.feature_habitat_title),
                        description = stringResource(R.string.feature_habitat_desc)
                    )
                    StackedFieldBox(
                        label = stringResource(R.string.feature_tackle_title),
                        description = stringResource(R.string.feature_tackle_desc)
                    )
                }
            }
        }
    }
}

@Composable
private fun StackedFieldBox(
    label: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White,
        shape = RectangleShape,
        border = BorderStroke(1.dp, FieldBoxBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = FeatureCardTitleStyle,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = FeatureCardTitleStyle,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
