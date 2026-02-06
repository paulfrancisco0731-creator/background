package com.example.background

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Rect
import android.media.MediaPlayer
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun CatRoomScreen(cats: List<CatItem>) {
    val context = LocalContext.current
    val density = context.resources.displayMetrics.density

    // Position State
    val catPositions = remember { mutableStateMapOf<Int, Offset>() }
    var isUiVisible by remember { mutableStateOf(true) }

    // ✨ NEW: Music Player Logic
    var isMuted by remember { mutableStateOf(false) }

    val mediaPlayer = remember {
        // Tries to find 'cat_music' in res/raw folder
        try {
            // Make sure you moved your mp3 file to: app/src/main/res/raw/cat_music.mp3
            MediaPlayer.create(context, R.raw.cat_music).apply {
                isLooping = true // Music never stops!
            }
        } catch (e: Exception) {
            null
        }
    }

    // Lifecycle Effect: Start on entry, Stop on exit
    DisposableEffect(Unit) {
        mediaPlayer?.start()
        onDispose {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
    }

    // Mute Control
    LaunchedEffect(isMuted) {
        if (isMuted) mediaPlayer?.setVolume(0f, 0f)
        else mediaPlayer?.setVolume(1f, 1f)
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(Color.Black)
            .clickable { isUiVisible = !isUiVisible }
    ) {
        val screenWidth = maxWidth.value.toInt()
        val screenHeight = maxHeight.value.toInt()
        val stickerSizePx = (128 * density).toInt()

        // 1. BACKGROUND
        Image(
            painter = painterResource(id = R.drawable.catssy),
            contentDescription = "Cat Room",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // 2. STICKERS
        cats.forEachIndexed { index, cat ->
            val defaultX = (index * 80f) % 600f + 50f
            val defaultY = 600f + (index * 30f)
            val currentPos = catPositions[index] ?: Offset(defaultX, defaultY)

            DraggableCatSticker(
                cat = cat,
                initialPosition = currentPos,
                onPositionChange = { newPos -> catPositions[index] = newPos },
                showName = isUiVisible
            )
        }

        // 3. UI & AUDIO CONTROLS
        AnimatedVisibility(visible = isUiVisible, modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize()) {
                Text(
                    text = "🏠 Pixel Cat Room",
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 48.dp),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = CozyBrown
                )

                // Audio Toggle Button
                IconButton(
                    onClick = { isMuted = !isMuted },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 48.dp, end = 16.dp)
                        .background(Color.White.copy(alpha = 0.8f), CircleShape)
                ) {
                    Text(text = if (isMuted) "🔇" else "🔊", fontSize = 20.sp)
                }
            }
        }
    }
}

@Composable
fun DraggableCatSticker(cat: CatItem, initialPosition: Offset, onPositionChange: (Offset) -> Unit, showName: Boolean) {
    var offset by remember { mutableStateOf(initialPosition) }

    Box(
        modifier = Modifier
            .offset { IntOffset(offset.x.roundToInt(), offset.y.roundToInt()) }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offset += dragAmount
                    onPositionChange(offset)
                }
            }
            .size(128.dp)
    ) {
        if (cat.pixelSticker != null) {
            Image(
                bitmap = cat.pixelSticker!!.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
                filterQuality = androidx.compose.ui.graphics.FilterQuality.None
            )
        } else if (cat.imageData != null) {
            AsyncImage(
                model = cat.imageData,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }

        if (showName) {
            Text(
                text = cat.name,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                modifier = Modifier.align(Alignment.TopCenter).offset(y = (-10).dp)
                    .background(Color.White.copy(alpha = 0.7f), shape = RoundedCornerShape(4.dp))
                    .padding(horizontal = 4.dp)
            )
        }
    }
}