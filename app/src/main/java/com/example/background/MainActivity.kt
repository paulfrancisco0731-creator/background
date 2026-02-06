package com.example.background

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { StoryKittyApp() }
    }
}

@Composable
fun StoryKittyApp() {
    val selectedScreen = remember { mutableStateOf<Screen>(CameraScreen) }
    val catList = remember { mutableStateListOf<CatItem>() }

    val navItems = listOf(
        NavItem("Home", Icons.Filled.Home, CameraScreen),
        NavItem("Scrapbook", Icons.Filled.Favorite, CollectionScreen),
        NavItem("Room", Icons.Filled.Place, CatStoryScreen)
    )

    MaterialTheme {
        Scaffold(
            bottomBar = {
                if (selectedScreen.value !is AddCatScreen) {
                    CuteBottomBar(navItems, selectedScreen.value) { selectedScreen.value = it }
                }
            },
            containerColor = CozyCream
        ) { paddingValues ->
            Box(modifier = Modifier.padding(paddingValues)) {
                when (selectedScreen.value) {
                    is CameraScreen -> HomeScreen { selectedScreen.value = AddCatScreen }
                    is CollectionScreen -> CollectionScreen(catList.toList())
                    is AddCatScreen -> AddCatScreen(
                        onSaveCat = { newCat ->
                            catList.add(newCat)
                            selectedScreen.value = CollectionScreen
                        },
                        onClose = { selectedScreen.value = CameraScreen }
                    )
                    is CatStoryScreen -> CatRoomScreen(catList.toList())
                }
            }
        }
    }
}

@Composable
fun HomeScreen(onNavigateToAddCat: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Story Kitty 🐾", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = CozyBrown)
        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = onNavigateToAddCat,
            colors = ButtonDefaults.buttonColors(containerColor = CozyCoral),
            modifier = Modifier.size(220.dp, 70.dp).shadow(8.dp, RoundedCornerShape(20.dp)),
            shape = RoundedCornerShape(20.dp)
        ) {
            Text("📸  Rescue a Cat", fontSize = 18.sp, color = Color.White)
        }
    }
}

@Composable
fun CollectionScreen(cats: List<CatItem>) {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        item {
            Text("My Scrapbook 📒", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = CozyBrown)
            Spacer(modifier = Modifier.height(16.dp))
        }

        items(cats) { cat ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp).shadow(4.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    AsyncImage(
                        model = cat.imageData,
                        contentDescription = null,
                        modifier = Modifier.height(200.dp).fillMaxWidth().clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )

                    if (cat.pixelSticker != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.background(CozyCream, RoundedCornerShape(8.dp)).padding(8.dp).fillMaxWidth()
                        ) {
                            Image(
                                bitmap = cat.pixelSticker.asImageBitmap(),
                                contentDescription = "Pixel Sticker",
                                modifier = Modifier.size(50.dp).clip(RoundedCornerShape(4.dp)),
                                filterQuality = FilterQuality.None
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Pixel Sticker Generated!", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CozyBrown)
                                Text("Based on ${cat.breed ?: "cat"} ID", fontSize = 10.sp, color = Color.Gray)
                            }
                        }
                    }

                    Text(cat.name, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = CozyBrown, modifier = Modifier.padding(top = 12.dp))
                    Text("Breed: ${cat.breed ?: "Unknown"}", fontSize = 14.sp, color = CozyCoral)

                    cat.rating?.forEach { (stat, value) ->
                        Row(modifier = Modifier.padding(top = 4.dp)) {
                            Text("$stat: ", fontSize = 12.sp, color = Color.Gray, modifier = Modifier.width(110.dp))
                            Text("⭐".repeat(value), fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CuteBottomBar(items: List<NavItem>, selected: Screen, onSelect: (Screen) -> Unit) {
    NavigationBar(
        containerColor = Color.White,
        modifier = Modifier.padding(16.dp).shadow(12.dp, CircleShape).clip(CircleShape).height(64.dp)
    ) {
        items.forEach { item ->
            NavigationBarItem(
                icon = { Icon(item.icon, contentDescription = item.title) },
                selected = item.screen == selected,
                onClick = { onSelect(item.screen) },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = CozyPeach,
                    selectedIconColor = CozyBrown,
                    unselectedIconColor = Color.Gray
                )
            )
        }
    }
}