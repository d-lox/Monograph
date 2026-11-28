package com.dlox.monograph

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MonographApp()
        }
    }
}

// --- PLATEN INSPIRED COLORS ---
val WallDark = Color(0xFF3A3A3A) // Textured dark wall
val LampGlow = Color(0xFFFFD685) // Warm yellow light
val TextColor = Color(0xFFE0E0E0) // Off-white/grey text
val ToolbarBg = Color(0xFF2A2A2A)
val AccentGreen = Color(0xFF8FBC8F) // Platen uses a faint green for icons

@Composable
fun MonographApp() {
    var text by remember { mutableStateOf("") }
    val maxChars = 3000
    
    val context = LocalContext.current

    fun triggerHaptic(isReturn: Boolean = false) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vibratorManager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            
            if (vibrator.hasVibrator()) {
                if (isReturn) {
                    vibrator.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    vibrator.vibrate(VibrationEffect.createOneShot(15, 80))
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WallDark)
    ) {
        // 1. The Spotlight Effect (Radial Gradient from bottom left)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(LampGlow.copy(alpha = 0.15f), Color.Transparent),
                        center = androidx.compose.ui.geometry.Offset(150f, 1800f), // Positioned bottom left
                        radius = 1200f
                    )
                )
        )

        Column(modifier = Modifier.fillMaxSize()) {
            
            // 2. Top Bar (Box, Monograph, Studio/Counter)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 40.dp, start = 24.dp, end = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Box Button
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.dp, AccentGreen.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("📦 Box", color = AccentGreen, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                }

                // Studio / Character Count
                Column(horizontalAlignment = Alignment.End) {
                     Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .border(1.dp, AccentGreen.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("◎ Studio", color = AccentGreen, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${text.length} / $maxChars",
                        color = TextColor.copy(alpha = 0.5f),
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // 3. The Writing Area (Centered text, subtle)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp, vertical = 48.dp),
                contentAlignment = Alignment.Center // Text is centered like Platen
            ) {
                BasicTextField(
                    value = text,
                    onValueChange = { if (it.length <= maxChars) text = it },
                    textStyle = TextStyle(
                        color = TextColor,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp, // Smaller text as seen in Platen
                        lineHeight = 24.sp,
                        textAlign = TextAlign.Center
                    ),
                    cursorBrush = SolidColor(LampGlow),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 4. The Physical Lamp Graphic (Simplified for Compose)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 40.dp, bottom = 20.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                // Lamp Base
                Box(
                    modifier = Modifier
                        .width(60.dp)
                        .height(20.dp)
                        .background(Color(0xFF222222), RoundedCornerShape(10.dp))
                ) {
                    // Little green and orange lights on the lamp base
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                         Box(modifier = Modifier.size(4.dp).background(AccentGreen, CircleShape))
                         Box(modifier = Modifier.size(4.dp).background(Color(0xFFFF8C00), CircleShape))
                    }
                }
                // Lamp Arm
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(30.dp)
                        .background(Color(0xFF222222))
                )
                // Lamp Shade
                Box(
                    modifier = Modifier
                        .width(30.dp)
                        .height(10.dp)
                        .background(Color(0xFF222222), RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                )
            }
        }

        // 5. The Floating Bottom Toolbar
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 40.dp)
                .clip(RoundedCornerShape(30.dp))
                .border(1.dp, AccentGreen.copy(alpha = 0.3f), RoundedCornerShape(30.dp))
                .background(Color(0xFF2A2A2A).copy(alpha = 0.8f))
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Minimalist Icons (Using text emojis for now, can be replaced with SVGs later)
            Text(">", color = AccentGreen, fontSize = 16.sp, fontFamily = FontFamily.Monospace)
            Text("📠", color = AccentGreen, fontSize = 16.sp)
            Text("❄", color = AccentGreen, fontSize = 16.sp)
            Text("📄", color = AccentGreen, fontSize = 16.sp)
            Text("🔍", color = AccentGreen, fontSize = 16.sp)
            Text("💡", color = AccentGreen, fontSize = 16.sp)
            Text("🎚", color = AccentGreen, fontSize = 16.sp)
            Text("🔔", color = AccentGreen, fontSize = 16.sp)
        }

        // Keyboard overlay at the bottom
        CustomKeyboard(
            onKeyPress = { char ->
                triggerHaptic()
                if (char == "\n") {
                    triggerHaptic(true)
                    if (text.length < maxChars) text += "\n"
                } else if (char == "DEL") {
                    if (text.isNotEmpty()) text = text.dropLast(1)
                } else {
                    if (text.length < maxChars) text += char
                }
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
fun CustomKeyboard(onKeyPress: (String) -> Unit, modifier: Modifier = Modifier) {
    // A darker, more mechanical keyboard to match the Platen vibe
    val keyBg = Color(0xFF1E1E1E)
    val textColor = Color(0xFFAAAAAA)

    val rows = listOf(
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("SHIFT", "z", "x", "c", "v", "b", "n", "m", "DEL"),
        listOf("123", " ", "ENTER")
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF151515))
            .padding(top = 12.dp, bottom = 24.dp, start = 4.dp, end = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEach { key ->
                    val weight = when (key) {
                        " " -> 3f
                        "SHIFT", "DEL", "123", "ENTER" -> 1.5f
                        else -> 1f
                    }
                    
                    Box(
                        modifier = Modifier
                            .weight(weight)
                            .height(50.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(keyBg)
                            .clickable { onKeyPress(if (key == "ENTER") "\n" else key) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (key == "SHIFT") "⇧" else if (key == "DEL") "⌫" else key,
                            color = textColor,
                            fontSize = if (key.length == 1) 18.sp else 12.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
            }
        }
    }
}
