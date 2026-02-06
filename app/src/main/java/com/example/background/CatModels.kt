package com.example.background

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

// --- COZY COLOR PALETTE ---
val CozyCream = Color(0xFFFDF6F0)
val CozyCoral = Color(0xFFFFB5A7)
val CozyPeach = Color(0xFFFCD5CE)
val CozySage = Color(0xFFCBE4D3)
val CozyBrown = Color(0xFF6D597A)

// --- DATA CLASSES ---
data class CatItem(
    val name: String,
    val location: String,
    val date: String,
    val imageData: Any? = null, // Original Photo
    val pixelSticker: Bitmap? = null, // ✨ NEW: The Pixel Art Sticker
    val breed: String? = null,
    val rating: Map<String, Int>? = null
)

data class NavItem(val title: String, val icon: ImageVector, val screen: Screen)

// --- SCREENS ---
sealed class Screen(val route: String)
object CameraScreen : Screen("camera")
object CollectionScreen : Screen("collection")
object AddCatScreen : Screen("add_cat")
object CatStoryScreen : Screen("cat_story")