package com.example

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import java.io.ByteArrayOutputStream
import java.io.IOException
import android.util.Base64
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen() {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()

    // Original Image URI
    var originalUri by remember { mutableStateOf<Uri?>(null) }
    // Low-res bitmaps for quick preview
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var adjustedPreview by remember { mutableStateOf<Bitmap?>(null) }

    // Image details
    var originalWidth by remember { mutableIntStateOf(0) }
    var originalHeight by remember { mutableIntStateOf(0) }
    var originalFileSizeKb by remember { mutableIntStateOf(0) }

    // Navigation and UI Tabs
    var currentTab by remember { mutableStateOf("adjust") } // "adjust", "filters", "download"
    var adjustCategory by remember { mutableStateOf("Tone") } // "Tone", "Color", "Detail"
    var selectedCategory by remember { mutableStateOf("Kodak") }
    
    // AI Editing states
    var aiPrompt by remember { mutableStateOf("") }
    var aiStatusText by remember { mutableStateOf("") }
    var isAiLoading by remember { mutableStateOf(false) }

    // Sliders / Filters state
    var filterState by remember { mutableStateOf(FilterState()) }
    var showCompareOriginal by remember { mutableStateOf(false) }

    // Export options
    var exportResolution by remember { mutableStateOf("orig") } // "hd", "4k", "orig"
    var isExporting by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableStateOf(0f) }

    // Dialog state
    var showAboutDialog by remember { mutableStateOf(false) }

    // Automatically trigger processing when sliders change
    var processingJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(filterState, previewBitmap) {
        val src = previewBitmap ?: return@LaunchedEffect
        processingJob?.cancel()
        processingJob = coroutineScope.launch(Dispatchers.Default) {
            val result = ImageProcessor.processBitmap(
                src = src,
                brightness = filterState.brightness,
                contrast = filterState.contrast,
                highlights = filterState.highlights,
                shadows = filterState.shadows,
                saturation = filterState.saturation,
                warmth = filterState.warmth,
                hue = filterState.hue,
                vibrance = filterState.vibrance,
                clarity = filterState.clarity,
                sharpen = filterState.sharpen,
                vignette = filterState.vignette,
                grain = filterState.grain
            )
            withContext(Dispatchers.Main) {
                adjustedPreview = result
            }
        }
    }

    // Picker launcher
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            originalUri = uri
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    // Get sizes and metadata
                    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(uri).use { stream ->
                        BitmapFactory.decodeStream(stream, null, options)
                    }
                    originalWidth = options.outWidth
                    originalHeight = options.outHeight

                    context.contentResolver.openInputStream(uri).use { stream ->
                        val bytes = stream?.readBytes()
                        originalFileSizeKb = (bytes?.size ?: 0) / 1024
                    }

                    // Decode sampled image for editing (max 600px dimension)
                    val sampled = decodeSampledBitmap(context, uri, 600)
                    withContext(Dispatchers.Main) {
                        previewBitmap = sampled
                        adjustedPreview = sampled
                        filterState = FilterState() // Reset sliders on new image
                        Toast.makeText(context, "Photo loaded successfully!", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Failed to load image", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(ComposeColor(0xFF4F8EF7), ComposeColor(0xFF8B5CF6))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FilterHdr,
                                contentDescription = "Logo Icon",
                                tint = ComposeColor.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Studio Photo",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                },
                actions = {
                    if (previewBitmap != null) {
                        IconButton(
                            onClick = {
                                filterState = FilterState()
                                Toast.makeText(context, "Settings reset", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.testTag("reset_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reset Settings")
                        }
                    }
                    IconButton(onClick = { showAboutDialog = true }) {
                        Icon(Icons.Outlined.Info, contentDescription = "About Developer")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.testTag("bottom_navigation")
            ) {
                NavigationBarItem(
                    selected = currentTab == "adjust",
                    onClick = { currentTab = "adjust" },
                    icon = { Icon(Icons.Filled.Tune, contentDescription = "Adjust") },
                    label = { Text("Adjust") }
                )
                NavigationBarItem(
                    selected = currentTab == "filters",
                    onClick = { currentTab = "filters" },
                    icon = { Icon(Icons.Filled.PhotoFilter, contentDescription = "Filters") },
                    label = { Text("Filters") }
                )
                NavigationBarItem(
                    selected = currentTab == "ai_edit",
                    onClick = { currentTab = "ai_edit" },
                    icon = { Icon(Icons.Filled.AutoAwesome, contentDescription = "AI Edit") },
                    label = { Text("Opsi edit dengan AI", maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 10.sp) }
                )
                NavigationBarItem(
                    selected = currentTab == "download",
                    onClick = { currentTab = "download" },
                    icon = { Icon(Icons.Filled.Download, contentDescription = "Download") },
                    label = { Text("Download") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Workspace / Canvas area (Takes remaining height)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (previewBitmap == null) {
                        // Empty State / Image Upload Card
                        Card(
                            modifier = Modifier
                                .fillMaxWidth(0.9f)
                                .clickable {
                                    imagePickerLauncher.launch(
                                        PickVisualMediaRequest(
                                            ActivityResultContracts.PickVisualMedia.ImageOnly
                                        )
                                    )
                                }
                                .testTag("upload_card"),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .background(
                                            MaterialTheme.colorScheme.secondaryContainer,
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AddPhotoAlternate,
                                        contentDescription = "Upload Photo",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Choose a Photo to Edit",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "JPEG, PNG, WEBP, GIF · Max 20MB",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(24.dp))
                                Button(
                                    onClick = {
                                        imagePickerLauncher.launch(
                                            PickVisualMediaRequest(
                                                ActivityResultContracts.PickVisualMedia.ImageOnly
                                            )
                                        )
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("choose_photo_button")
                                ) {
                                    Icon(Icons.Filled.CloudUpload, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Choose Photo")
                                }
                            }
                        }
                    } else {
                        // Image Editor Preview
                        val displayImg = if (showCompareOriginal) previewBitmap else adjustedPreview
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .background(ComposeColor.Black)
                                    .pointerInput(Unit) {
                                        detectTapGestures(
                                            onPress = {
                                                showCompareOriginal = true
                                                tryAwaitRelease()
                                                showCompareOriginal = false
                                            }
                                        )
                                    }
                                    .testTag("image_preview_canvas"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (displayImg != null) {
                                    Image(
                                        bitmap = displayImg.asImageBitmap(),
                                        contentDescription = "Photo Preview",
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    // "Hold to Compare" Indicator
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = 12.dp)
                                            .background(
                                                ComposeColor.Black.copy(alpha = 0.6f),
                                                RoundedCornerShape(16.dp)
                                            )
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = if (showCompareOriginal) "Showing Original (Before)" else "Hold Image to Compare",
                                            color = ComposeColor.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                } else {
                                    CircularProgressIndicator()
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            // Status bar info
                            Text(
                                text = "${originalWidth}×${originalHeight}px · ${originalFileSizeKb} KB",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Lower control panel (Sliders, Presets, Download Resolutes)
                if (previewBitmap != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant))
                            .height(240.dp)
                    ) {
                        when (currentTab) {
                            "adjust" -> {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    // Categories (Tone, Color, Detail)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf("Tone", "Color", "Detail").forEach { cat ->
                                            val isSelected = adjustCategory == cat
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { adjustCategory = cat },
                                                label = { Text(cat) }
                                            )
                                        }
                                    }

                                    // Sliders Container
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                            .verticalScroll(rememberScrollState())
                                            .padding(horizontal = 16.dp, vertical = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        when (adjustCategory) {
                                            "Tone" -> {
                                                AdjustmentSlider(
                                                    name = "Brightness",
                                                    value = filterState.brightness,
                                                    range = -60f..60f,
                                                    onValueChange = { filterState = filterState.copy(brightness = it) }
                                                )
                                                AdjustmentSlider(
                                                    name = "Contrast",
                                                    value = filterState.contrast,
                                                    range = -50f..80f,
                                                    onValueChange = { filterState = filterState.copy(contrast = it) }
                                                )
                                                AdjustmentSlider(
                                                    name = "Highlights",
                                                    value = filterState.highlights,
                                                    range = -50f..50f,
                                                    onValueChange = { filterState = filterState.copy(highlights = it) }
                                                )
                                                AdjustmentSlider(
                                                    name = "Shadows",
                                                    value = filterState.shadows,
                                                    range = -30f..50f,
                                                    onValueChange = { filterState = filterState.copy(shadows = it) }
                                                )
                                            }
                                            "Color" -> {
                                                AdjustmentSlider(
                                                    name = "Saturation",
                                                    value = filterState.saturation,
                                                    range = -100f..100f,
                                                    onValueChange = { filterState = filterState.copy(saturation = it) }
                                                )
                                                AdjustmentSlider(
                                                    name = "Warmth",
                                                    value = filterState.warmth,
                                                    range = -50f..50f,
                                                    onValueChange = { filterState = filterState.copy(warmth = it) }
                                                )
                                                AdjustmentSlider(
                                                    name = "Hue",
                                                    value = filterState.hue,
                                                    range = -180f..180f,
                                                    onValueChange = { filterState = filterState.copy(hue = it) }
                                                )
                                                AdjustmentSlider(
                                                    name = "Vibrance",
                                                    value = filterState.vibrance,
                                                    range = -50f..50f,
                                                    onValueChange = { filterState = filterState.copy(vibrance = it) }
                                                )
                                            }
                                            "Detail" -> {
                                                AdjustmentSlider(
                                                    name = "Clarity",
                                                    value = filterState.clarity,
                                                    range = -20f..30f,
                                                    onValueChange = { filterState = filterState.copy(clarity = it) }
                                                )
                                                AdjustmentSlider(
                                                    name = "Sharpen",
                                                    value = filterState.sharpen,
                                                    range = 0f..20f,
                                                    onValueChange = { filterState = filterState.copy(sharpen = it) }
                                                )
                                                AdjustmentSlider(
                                                    name = "Vignette",
                                                    value = filterState.vignette,
                                                    range = 0f..60f,
                                                    onValueChange = { filterState = filterState.copy(vignette = it) }
                                                )
                                                AdjustmentSlider(
                                                    name = "Grain",
                                                    value = filterState.grain,
                                                    range = 0f..30f,
                                                    onValueChange = { filterState = filterState.copy(grain = it) }
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(16.dp))
                                    }
                                }
                            }
                            "filters" -> {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    // Categories scroll bar
                                    LazyRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(Presets.categories) { cat ->
                                            val isSelected = selectedCategory == cat
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { selectedCategory = cat },
                                                label = { Text(cat) }
                                            )
                                        }
                                    }

                                    // Presets grid list
                                    val presets = Presets.list[selectedCategory] ?: emptyList()
                                    LazyVerticalGrid(
                                        columns = GridCells.Fixed(3),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                            .padding(horizontal = 12.dp, vertical = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(presets) { (name, state) ->
                                            Card(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        filterState = state
                                                        Toast.makeText(context, "Applied $name", Toast.LENGTH_SHORT).show()
                                                    },
                                                shape = RoundedCornerShape(8.dp),
                                                colors = CardDefaults.cardColors(
                                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                                )
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(12.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = name,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            "ai_edit" -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Deskripsikan Gaya Foto atau Pilih Preset:",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    // Text field for custom AI prompts
                                    OutlinedTextField(
                                        value = aiPrompt,
                                        onValueChange = { aiPrompt = it },
                                        placeholder = {
                                            Text(
                                                "Contoh: cyberpunk vibe, retro 90-an, sunset hangat...",
                                                fontSize = 12.sp
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(56.dp)
                                            .testTag("ai_prompt_input"),
                                        shape = RoundedCornerShape(8.dp),
                                        textStyle = MaterialTheme.typography.bodyMedium,
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                        )
                                    )

                                    // Quick Presets Scrollable Row
                                    Text(
                                        text = "Preset Gaya Cepat:",
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    val aiPresets = listOf(
                                        "Cyberpunk" to "Gaya cyberpunk futuristik dengan warna neon cyan dan magenta pekat, kontras tinggi, dan bayangan dramatis.",
                                        "Retro 90-an" to "Efek kamera analog tahun 90-an dengan warna hangat pudar, butiran film (grain) tinggi, kontras lembut, dan vignette tipis.",
                                        "Moody Autumn" to "Nuansa musim gugur yang hangat, saturasi warna oranye pekat, bayangan lembut, kontras hangat, getaran vintage.",
                                        "Cinematic" to "Warna film sinematik dengan rona dingin (cool shadows), kontras dramatis, vignette pekat.",
                                        "Sunset Emas" to "Golden hour musim panas yang hangat, kecerahan tinggi, saturasi ceria, rona kemasan oranye-emas.",
                                        "Hitam Putih" to "Hitam putih klasik bernuansa retro dengan kontras tinggi, butiran film pekat (grain), dan bayangan dalam.",
                                        "Pastel" to "Estetika pastel lembut yang cerah, kontras rendah, bayangan terang, saturasi lembut, kehangatan romantis.",
                                        "Editorial" to "Gaya majalah mode kelas atas dengan kontras tajam, kejelasan tinggi (clarity), saturasi natural, highlight bersih."
                                    )

                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        items(aiPresets) { (label, fullPrompt) ->
                                            val isSelected = aiPrompt == fullPrompt
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { aiPrompt = fullPrompt },
                                                label = { Text(label, fontSize = 11.sp) }
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(2.dp))

                                    // Edit with AI Button or Loading State
                                    if (isAiLoading) {
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                                            ),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(20.dp),
                                                    strokeWidth = 2.dp,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Text(
                                                    text = aiStatusText,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    } else {
                                        Button(
                                            onClick = {
                                                if (aiPrompt.isBlank()) {
                                                    Toast.makeText(context, "Silakan masukkan deskripsi atau pilih preset terlebih dahulu", Toast.LENGTH_SHORT).show()
                                                    return@Button
                                                }
                                                isAiLoading = true
                                                coroutineScope.launch(Dispatchers.Default) {
                                                    try {
                                                        val bitmap = previewBitmap
                                                        if (bitmap != null) {
                                                            withContext(Dispatchers.Main) { aiStatusText = "Menganalisis foto dengan AI..." }
                                                            val base64 = bitmap.toBase64()
                                                            
                                                            withContext(Dispatchers.Main) { aiStatusText = "Menerapkan color grading..." }
                                                            val resultState = callGeminiImageEditor(aiPrompt, base64)
                                                            
                                                            withContext(Dispatchers.Main) {
                                                                filterState = resultState
                                                                isAiLoading = false
                                                                Toast.makeText(context, "Gaya AI berhasil diterapkan!", Toast.LENGTH_SHORT).show()
                                                            }
                                                        } else {
                                                            withContext(Dispatchers.Main) {
                                                                isAiLoading = false
                                                                Toast.makeText(context, "Tidak ada foto untuk diedit", Toast.LENGTH_SHORT).show()
                                                            }
                                                        }
                                                    } catch (e: Exception) {
                                                        e.printStackTrace()
                                                        // Fallback to offline rule-based generator
                                                        withContext(Dispatchers.Main) {
                                                            aiStatusText = "Menerapkan penyesuaian gaya offline..."
                                                        }
                                                        delay(1000)
                                                        val fallbackState = getLocalFallbackFilterState(aiPrompt)
                                                        withContext(Dispatchers.Main) {
                                                            filterState = fallbackState
                                                            isAiLoading = false
                                                            Toast.makeText(context, "Gaya AI berhasil diterapkan! (Mode Offline)", Toast.LENGTH_SHORT).show()
                                                        }
                                                    }
                                                }
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(44.dp)
                                                .testTag("ai_edit_submit_button"),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Edit dengan AI", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        }
                                    }

                                    // Reassurance row
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "No Watermark",
                                            tint = ComposeColor(0xFF10B981),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Bebas dari watermark (Full Premium)",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                            "download" -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "Select Export Resolution:",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ResolutionCard(
                                            name = "HD",
                                            spec = "Max 1920×1080 px",
                                            isSelected = exportResolution == "hd",
                                            modifier = Modifier.weight(1f),
                                            onClick = { exportResolution = "hd" }
                                        )
                                        ResolutionCard(
                                            name = "4K UHD",
                                            spec = "Max 3840×2160 px",
                                            isSelected = exportResolution == "4k",
                                            modifier = Modifier.weight(1f),
                                            gradient = Brush.linearGradient(
                                                listOf(ComposeColor(0xFF8B5CF6), ComposeColor(0xFFEC4899))
                                            ),
                                            onClick = { exportResolution = "4k" }
                                        )
                                        ResolutionCard(
                                            name = "Original",
                                            spec = "${originalWidth}×${originalHeight} px",
                                            isSelected = exportResolution == "orig",
                                            modifier = Modifier.weight(1f),
                                            onClick = { exportResolution = "orig" }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                val uri = originalUri
                                                if (uri != null) {
                                                    isExporting = true
                                                    coroutineScope.launch(Dispatchers.Default) {
                                                        try {
                                                            // Calculate bounding box based on export mode
                                                            val maxDim = when (exportResolution) {
                                                                "hd" -> 1920
                                                                "4k" -> 3840
                                                                else -> maxOf(originalWidth, originalHeight)
                                                            }
                                                            val highRes = decodeAndScaleBitmap(context, uri, maxDim, maxDim)
                                                            if (highRes != null) {
                                                                val processed = ImageProcessor.processBitmap(
                                                                    src = highRes,
                                                                    brightness = filterState.brightness,
                                                                    contrast = filterState.contrast,
                                                                    highlights = filterState.highlights,
                                                                    shadows = filterState.shadows,
                                                                    saturation = filterState.saturation,
                                                                    warmth = filterState.warmth,
                                                                    hue = filterState.hue,
                                                                    vibrance = filterState.vibrance,
                                                                    clarity = filterState.clarity,
                                                                    sharpen = filterState.sharpen,
                                                                    vignette = filterState.vignette,
                                                                    grain = filterState.grain
                                                                )

                                                                val filename = "StudioPhoto_${System.currentTimeMillis()}.jpg"
                                                                val savedUri = saveBitmapToGallery(context, processed, filename)

                                                                withContext(Dispatchers.Main) {
                                                                    isExporting = false
                                                                    if (savedUri != null) {
                                                                        Toast.makeText(context, "Image saved to Gallery!", Toast.LENGTH_LONG).show()
                                                                    } else {
                                                                        Toast.makeText(context, "Failed to save image", Toast.LENGTH_SHORT).show()
                                                                    }
                                                                }
                                                            }
                                                        } catch (e: Exception) {
                                                            e.printStackTrace()
                                                            withContext(Dispatchers.Main) {
                                                                isExporting = false
                                                                Toast.makeText(context, "Error exporting image", Toast.LENGTH_SHORT).show()
                                                            }
                                                        }
                                                    }
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("download_button"),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Icon(Icons.Filled.Save, contentDescription = null)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Save to Gallery", fontWeight = FontWeight.Bold)
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                val uri = originalUri
                                                if (uri != null) {
                                                    isExporting = true
                                                    coroutineScope.launch(Dispatchers.Default) {
                                                        try {
                                                            val highRes = decodeAndScaleBitmap(context, uri, 1920, 1920) // Use comfortable size for fast share
                                                            if (highRes != null) {
                                                                val processed = ImageProcessor.processBitmap(
                                                                    src = highRes,
                                                                    brightness = filterState.brightness,
                                                                    contrast = filterState.contrast,
                                                                    highlights = filterState.highlights,
                                                                    shadows = filterState.shadows,
                                                                    saturation = filterState.saturation,
                                                                    warmth = filterState.warmth,
                                                                    hue = filterState.hue,
                                                                    vibrance = filterState.vibrance,
                                                                    clarity = filterState.clarity,
                                                                    sharpen = filterState.sharpen,
                                                                    vignette = filterState.vignette,
                                                                    grain = filterState.grain
                                                                )
                                                                val cacheUri = saveBitmapToCache(context, processed)
                                                                withContext(Dispatchers.Main) {
                                                                    isExporting = false
                                                                    if (cacheUri != null) {
                                                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                                            type = "image/jpeg"
                                                                            putExtra(Intent.EXTRA_STREAM, cacheUri)
                                                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                                        }
                                                                        context.startActivity(Intent.createChooser(shareIntent, "Share Image"))
                                                                    } else {
                                                                        Toast.makeText(context, "Failed to prepare image for sharing", Toast.LENGTH_SHORT).show()
                                                                    }
                                                                }
                                                            }
                                                        } catch (e: Exception) {
                                                            e.printStackTrace()
                                                            withContext(Dispatchers.Main) {
                                                                isExporting = false
                                                                Toast.makeText(context, "Error preparing share", Toast.LENGTH_SHORT).show()
                                                            }
                                                        }
                                                    }
                                                }
                                            },
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("share_button"),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Icon(Icons.Outlined.Share, contentDescription = "Share")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Export Progress / Loading Overlay
            if (isExporting) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ComposeColor.Black.copy(alpha = 0.75f))
                        .pointerInput(Unit) {},
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(0.8f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "Rendering High-Resolution...",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Applying high-quality film emulation...",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }

    // About/Developer dialog
    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = {
                Text(
                    "Studio Photo v2",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Created with ❤️ by",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Ritwan Ristanto",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        "Support the Developer:",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Start)
                    )
                    Text(
                        "Donate USDC via Solana Network",
                        fontSize = 11.sp,
                        modifier = Modifier.align(Alignment.Start)
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                "Ah9kqroxTGiMH7uruBv3GUDEeLbrVkgkH6KpNX3R1Fkb",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 14.sp,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    clipboardManager.setText(
                                        AnnotatedString("Ah9kqroxTGiMH7uruBv3GUDEeLbrVkgkH6KpNX3R1Fkb")
                                    )
                                    Toast.makeText(context, "Solana Address Copied!", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy Address", fontSize = 12.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Contacts & Socials:",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Start)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Instagram: @ritwanristanto\nEmail: ritwan.ristanto@gmail.com\nGitHub: RitwanRistanto",
                        fontSize = 12.sp,
                        modifier = Modifier.align(Alignment.Start),
                        lineHeight = 18.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
fun AdjustmentSlider(
    name: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(name, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Text(
                text = value.toInt().toString(),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("slider_${name.lowercase()}")
        )
    }
}

@Composable
fun ResolutionCard(
    name: String,
    spec: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    gradient: Brush? = null,
    onClick: () -> Unit
) {
    val defaultBg = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
    val defaultBorder = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant

    val cardModifier = if (gradient != null && isSelected) {
        modifier
            .background(gradient, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    } else {
        modifier
            .background(defaultBg, RoundedCornerShape(12.dp))
            .border(1.dp, defaultBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    }

    Box(
        modifier = cardModifier.padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = name,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                color = if (isSelected && gradient == null) MaterialTheme.colorScheme.onPrimaryContainer else if (isSelected) ComposeColor.White else MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = spec,
                fontSize = 9.sp,
                color = if (isSelected && gradient == null) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else if (isSelected) ComposeColor.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

// Low-memory, high-quality decode sampled bitmap
fun decodeSampledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
    return try {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri).use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }

        val width = options.outWidth
        val height = options.outHeight
        var inSampleSize = 1
        if (width > maxDim || height > maxDim) {
            val halfWidth = width / 2
            val halfHeight = height / 2
            while ((halfWidth / inSampleSize) >= maxDim && (halfHeight / inSampleSize) >= maxDim) {
                inSampleSize *= 2
            }
        }

        options.inJustDecodeBounds = false
        options.inSampleSize = inSampleSize
        options.inMutable = true

        val sampled = context.contentResolver.openInputStream(uri).use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }
        sampled
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

// Precise bounding scaling with preserving aspect ratio
fun decodeAndScaleBitmap(context: Context, uri: Uri, maxW: Int, maxH: Int): Bitmap? {
    return try {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri).use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }

        val origW = options.outWidth
        val origH = options.outHeight

        val aspect = origW.toFloat() / origH.toFloat()
        var targetW = maxW
        var targetH = maxH

        if (aspect >= 1f) {
            targetH = (maxW / aspect).toInt()
            if (targetH > maxH) {
                targetH = maxH
                targetW = (maxH * aspect).toInt()
            }
        } else {
            targetW = (maxH * aspect).toInt()
            if (targetW > maxW) {
                targetW = maxW
                targetH = (maxW / aspect).toInt()
            }
        }

        var inSampleSize = 1
        if (origW > targetW || origH > targetH) {
            val halfWidth = origW / 2
            val halfHeight = origH / 2
            while ((halfWidth / inSampleSize) >= targetW && (halfHeight / inSampleSize) >= targetH) {
                inSampleSize *= 2
            }
        }

        options.inJustDecodeBounds = false
        options.inSampleSize = inSampleSize
        options.inMutable = true

        val sampled = context.contentResolver.openInputStream(uri).use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        } ?: return null

        if (sampled.width != targetW || sampled.height != targetH) {
            val scaled = Bitmap.createScaledBitmap(sampled, targetW, targetH, true)
            if (scaled != sampled) {
                sampled.recycle()
            }
            scaled
        } else {
            sampled
        }
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

// Save adjusted bitmap into Photos/Gallery using MediaStore
fun saveBitmapToGallery(context: Context, bitmap: Bitmap, filename: String): Uri? {
    val resolver = context.contentResolver
    val contentValues = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
        put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/StudioPhoto")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
    }

    val imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
    if (imageUri != null) {
        try {
            resolver.openOutputStream(imageUri)?.use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, stream)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(imageUri, contentValues, null, null)
            }
            return imageUri
        } catch (e: Exception) {
            e.printStackTrace()
            resolver.delete(imageUri, null, null)
        }
    }
    return null
}

// Temporary share caching
fun saveBitmapToCache(context: Context, bitmap: Bitmap): Uri? {
    return try {
        val cachePath = java.io.File(context.cacheDir, "images")
        cachePath.mkdirs()
        val stream = java.io.FileOutputStream("$cachePath/share_image.jpg")
        bitmap.compress(Bitmap.CompressFormat.JPEG, 95, stream)
        stream.close()

        val imageFile = java.io.File(cachePath, "share_image.jpg")
        // Use FileProvider to safely share cache Uri
        androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            imageFile
        )
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

// Convert Bitmap to Base64 String
fun Bitmap.toBase64(): String {
    val outputStream = ByteArrayOutputStream()
    this.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
    return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
}

// Live Gemini API image editor calling routine
fun callGeminiImageEditor(userPrompt: String, imageBase64: String): FilterState {
    val apiKey = BuildConfig.GEMINI_API_KEY
    if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
        throw IllegalStateException("API Key is missing")
    }

    val requestJson = """
    {
      "contents": [
        {
          "parts": [
            {
              "text": "Analyze this photo and suggest professional photo editor adjustments for this style request: '$userPrompt'. You MUST return a single JSON object containing ALL of the following fields: brightness (range -60 to 60), contrast (range -50 to 80), highlights (range -50 to 50), shadows (range -30 to 50), saturation (range -100 to 100), warmth (range -50 to 50), hue (range -180 to 180), vibrance (range -50 to 50), clarity (range -20 to 30), sharpen (range 0 to 20), vignette (range 0 to 60), grain (range 0 to 30). Return ONLY the raw JSON object, no explanation, no backticks, no markdown. Values must be floating point numbers."
            },
            {
              "inlineData": {
                "mimeType": "image/jpeg",
                "data": "$imageBase64"
              }
            }
          ]
        }
      ],
      "generationConfig": {
        "responseMimeType": "application/json"
      }
    }
    """.trimIndent()

    val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    val mediaType = "application/json; charset=utf-8".toMediaType()
    val body = requestJson.toRequestBody(mediaType)
    val request = Request.Builder()
        .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey")
        .post(body)
        .build()

    client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
            throw IOException("Unexpected code $response")
        }
        val responseBody = response.body?.string() ?: throw IOException("Empty response body")
        
        val rootObj = org.json.JSONObject(responseBody)
        val candidates = rootObj.getJSONArray("candidates")
        val candidate = candidates.getJSONObject(0)
        val content = candidate.getJSONObject("content")
        val parts = content.getJSONArray("parts")
        val part = parts.getJSONObject(0)
        val text = part.getString("text")

        var cleaned = text.trim()
        if (cleaned.startsWith("```")) {
            cleaned = cleaned.substringAfter("{")
            cleaned = cleaned.substringBeforeLast("}")
            cleaned = "{$cleaned}"
        }
        val obj = org.json.JSONObject(cleaned)
        return FilterState(
            brightness = obj.optDouble("brightness", 0.0).toFloat(),
            contrast = obj.optDouble("contrast", 0.0).toFloat(),
            highlights = obj.optDouble("highlights", 0.0).toFloat(),
            shadows = obj.optDouble("shadows", 0.0).toFloat(),
            saturation = obj.optDouble("saturation", 0.0).toFloat(),
            warmth = obj.optDouble("warmth", 0.0).toFloat(),
            hue = obj.optDouble("hue", 0.0).toFloat(),
            vibrance = obj.optDouble("vibrance", 0.0).toFloat(),
            clarity = obj.optDouble("clarity", 0.0).toFloat(),
            sharpen = obj.optDouble("sharpen", 0.0).toFloat(),
            vignette = obj.optDouble("vignette", 0.0).toFloat(),
            grain = obj.optDouble("grain", 0.0).toFloat()
        )
    }
}

// Local offline smart generator fallback
fun getLocalFallbackFilterState(prompt: String): FilterState {
    val lower = prompt.lowercase()
    return when {
        lower.contains("cyberpunk") || lower.contains("neon") -> {
            FilterState(brightness = -4f, contrast = 22f, highlights = -12f, shadows = -6f, saturation = 20f, warmth = -20f, hue = 15f, vibrance = 15f, clarity = 12f, sharpen = 10f, vignette = 15f, grain = 5f)
        }
        lower.contains("autumn") || lower.contains("gugur") -> {
            FilterState(brightness = 5f, contrast = 14f, highlights = 5f, shadows = 0f, saturation = 25f, warmth = 25f, hue = 8f, vibrance = 14f, clarity = 10f, sharpen = 6f, vignette = 12f, grain = 4f)
        }
        lower.contains("retro") || lower.contains("vintage") || lower.contains("film") || lower.contains("90") -> {
            FilterState(brightness = 5f, contrast = -2f, highlights = -16f, shadows = 16f, saturation = -25f, warmth = 20f, hue = 0f, vibrance = 5f, clarity = 8f, sharpen = 12f, vignette = 22f, grain = 18f)
        }
        lower.contains("cinema") || lower.contains("sinema") || lower.contains("drama") || lower.contains("moody") -> {
            FilterState(brightness = -8f, contrast = 20f, highlights = -18f, shadows = 6f, saturation = -15f, warmth = -8f, hue = 0f, vibrance = 5f, clarity = 12f, sharpen = 8f, vignette = 24f, grain = 6f)
        }
        lower.contains("sunset") || lower.contains("golden") || lower.contains("warm") || lower.contains("hangat") -> {
            FilterState(brightness = 8f, contrast = 10f, highlights = 12f, shadows = 5f, saturation = 18f, warmth = 30f, hue = 5f, vibrance = 12f, clarity = 8f, sharpen = 6f, vignette = 10f, grain = 3f)
        }
        lower.contains("black") || lower.contains("white") || lower.contains("b&w") || lower.contains("hitam") || lower.contains("putih") || lower.contains("mono") -> {
            FilterState(brightness = -2f, contrast = 20f, highlights = 7f, shadows = -7f, saturation = -100f, warmth = 0f, hue = 0f, vibrance = 0f, clarity = 14f, sharpen = 9f, vignette = 16f, grain = 18f)
        }
        lower.contains("pastel") || lower.contains("dreamy") || lower.contains("soft") || lower.contains("lembut") -> {
            FilterState(brightness = 11f, contrast = -11f, highlights = -11f, shadows = 20f, saturation = -25f, warmth = 15f, hue = 0f, vibrance = 8f, clarity = -5f, sharpen = 4f, vignette = 10f, grain = 5f)
        }
        lower.contains("glow") || lower.contains("editorial") || lower.contains("fashion") -> {
            FilterState(brightness = 9f, contrast = -6f, highlights = -9f, shadows = 13f, saturation = -5f, warmth = 10f, hue = 0f, vibrance = 5f, clarity = 12f, sharpen = 8f, vignette = 12f, grain = 4f)
        }
        else -> {
            FilterState(brightness = 4f, contrast = 12f, highlights = -4f, shadows = 6f, saturation = 10f, warmth = 8f, hue = 0f, vibrance = 8f, clarity = 8f, sharpen = 6f, vignette = 8f, grain = 4f)
        }
    }
}
