package com.example.background

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun AddCatScreen(
    onSaveCat: (CatItem) -> Unit,
    onClose: () -> Unit,
    vm: PhotoroomViewModel = viewModel(),
    pixelVm: PixelCatViewModel = viewModel()
) {
    val context = LocalContext.current
    var catNameState by remember { mutableStateOf(TextFieldValue("")) }
    var catLocationState by remember { mutableStateOf(TextFieldValue("")) }
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        vm.updateImage(uri)
        uri?.let {
            val bitmap = if (Build.VERSION.SDK_INT >= 28) {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, it))
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, it)
            }.copy(Bitmap.Config.ARGB_8888, true)
            selectedBitmap = bitmap
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(CozyCream).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Rescue Entry ✨", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = CozyBrown)
                IconButton(onClick = onClose) { Icon(Icons.Filled.Close, null, tint = CozyBrown) }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Cat Preview Box
            Box(
                modifier = Modifier
                    .size(240.dp)
                    .shadow(12.dp, RoundedCornerShape(32.dp))
                    .clip(RoundedCornerShape(32.dp))
                    .background(Color.White)
                    .clickable { launcher.launch("image/*") },
                contentAlignment = Alignment.Center
            ) {
                if (vm.imageSource != null) {
                    AsyncImage(model = vm.imageSource, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Text("Tap to add photo 📸", color = Color.Gray)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Status Message Area
            if (pixelVm.isProcessing) {
                Text(pixelVm.statusMessage, color = CozyCoral, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(modifier = Modifier.width(200.dp), color = CozyCoral)
            } else if (pixelVm.generatedSticker != null) {
                Text("✨ Transparent Sticker Ready!", color = CozySage, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                // ✨ Show the sticker (now transparent!)
                Image(
                    bitmap = pixelVm.generatedSticker!!.asImageBitmap(),
                    contentDescription = "Sticker",
                    modifier = Modifier.size(100.dp), // Removed clip so we can see transparency edges
                    contentScale = ContentScale.Fit
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Input Fields
            CozyInput(catNameState, "Cat Nickname") { catNameState = it }
            Spacer(modifier = Modifier.height(16.dp))
            CozyInput(catLocationState, "Location Found") { catLocationState = it }

            Spacer(modifier = Modifier.height(32.dp))

            // Identify & Save Button
            Button(
                onClick = {
                    if (selectedBitmap == null) {
                        Toast.makeText(context, "Pick a photo first!", Toast.LENGTH_SHORT).show()
                    } else {
                        // The Chain: ID -> Pixelate -> RemoveBG -> Save
                        pixelVm.identifyAndPixelate(selectedBitmap!!) {
                            onSaveCat(CatItem(
                                name = catNameState.text.ifBlank { "New Stray" },
                                location = catLocationState.text.ifBlank { "Unknown" },
                                date = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date()),
                                imageData = vm.imageSource,
                                pixelSticker = pixelVm.generatedSticker,
                                breed = pixelVm.detectedBreed,
                                rating = pixelVm.catRatings
                            ))
                            pixelVm.resetState()
                        }
                    }
                },
                enabled = !pixelVm.isProcessing,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CozyCoral),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (pixelVm.isProcessing) {
                    Text("Processing... 🤖", fontWeight = FontWeight.Bold)
                } else {
                    Text("Identify & Create Sticker 🐾", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
    }
}

// ✨ FIX: Restored the helper function to fix "Unresolved reference" error
@Composable
fun CozyInput(value: TextFieldValue, label: String, onValueChange: (TextFieldValue) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = CozyCoral,
            unfocusedBorderColor = Color.LightGray,
            focusedLabelColor = CozyCoral,
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White
        ),
        singleLine = true
    )
}