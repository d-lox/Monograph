package com.dlox.monograph

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MonographApp()
        }
    }
}

// --- COLORS ---
val PaperLight = Color(0xFFFDFCF8)
val BgLight = Color(0xFFF4F1EA)
val TextLight = Color(0xFF2C2C2C)
val Accent = Color(0xFF8B4513)

val PaperDark = Color(0xFF222222)
val BgDark = Color(0xFF1A1A1A)
val TextDark = Color(0xFFFFCC00)
val KeyDark = Color(0xFF333333)
val KeyShadowDark = Color(0xFF111111)

@Composable
fun MonographApp() {
    var isNightMode by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    var showBox by remember { mutableStateOf(false) }
    var savedNotes by remember { mutableStateOf(listOf<String>()) }

    val bgColor = if (isNightMode) BgDark else BgLight
    val paperColor = if (isNightMode) PaperDark else PaperLight
    val textColor = if (isNightMode) TextDark else TextLight

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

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
        } else {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { showBox = true },
                    colors = ButtonDefaults.buttonColors(containerColor = paperColor),
                    shape = RoundedCornerShape(20.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                ) {
                    Text("📦 The Box", color = textColor, fontFamily = FontFamily.Monospace)
                }
                Text("MONOGRAPH", color = textColor, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, fontFamily = FontFamily.Monospace)
                Button(
                    onClick = { isNightMode = !isNightMode },
                    colors = ButtonDefaults.buttonColors(containerColor = paperColor),
                    shape = RoundedCornerShape(20.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                ) {
                    Text(if (isNightMode) "☀️ Day" else "💡 Light", color = textColor, fontFamily = FontFamily.Monospace)
                }
            }

            // Paper Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp)
                    .shadow(10.dp, RoundedCornerShape(8.dp))
                    .clip(RoundedCornerShape(8.dp))
                    .background(paperColor)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                ) {
                    item {
                        BasicTextField(
                            value = text,
                            onValueChange = { text = it },
                            textStyle = TextStyle(
                                color = textColor,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 20.sp,
                                lineHeight = 32.sp
                            ),
                            cursorBrush = SolidColor(Accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
            
            // Spacer for Keyboard
            Spacer(modifier = Modifier.height(250.dp))
        }

        // Custom Keyboard
        AnimatedVisibility(
            visible = true,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it }),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            CustomKeyboard(
                isNightMode = isNightMode,
                onKeyPress = { char ->
                    triggerHaptic()
                    if (char == "\n") {
                        triggerHaptic(true)
                        text += "\n"
                    } else if (char == "DEL") {
                        if (text.isNotEmpty()) text = text.dropLast(1)
                    } else {
                        text += char
                    }
                }
            )
        }

        // The Box Modal
        if (showBox) {
            AlertDialog(
                onDismissRequest = { showBox = false },
                title = { Text("The Box", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold) },
                text = {
                    if (savedNotes.isEmpty()) {
                        Text("Your box is empty.", fontFamily = FontFamily.Monospace)
                    } else {
                        LazyColumn {
                            items(savedNotes) { note ->
                                Text(
                                    note.take(50) + "...", 
                                    modifier = Modifier.padding(vertical = 8.dp).clickable { text = note; showBox = false },
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { 
                        if(text.isNotBlank()) savedNotes = savedNotes + text
                        text = ""
                        showBox = false 
                    }) {
                        Text("Save Current", fontFamily = FontFamily.Monospace)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showBox = false }) {
                        Text("Close", fontFamily = FontFamily.Monospace)
                    }
                },
                containerColor = paperColor,
                titleContentColor = textColor,
                textContentColor = textColor
            )
        }
    }
}

@Composable
fun CustomKeyboard(isNightMode: Boolean, onKeyPress: (String) -> Unit) {
    val keyBg = if (isNightMode) KeyDark else Color(0xFFF0EDE6)
    val textColor = if (isNightMode) TextDark else TextLight

    val rows = listOf(
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("SHIFT", "z", "x", "c", "v", "b", "n", "m", "DEL"),
        listOf("123", " ", "ENTER")
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isNightMode) Color(0xFF222222) else Color(0xFFE0DCD3))
            .padding(top = 8.dp, bottom = 24.dp, start = 4.dp, end = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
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
                            .height(48.dp)
                            .shadow(2.dp, RoundedCornerShape(6.dp))
                            .clip(RoundedCornerShape(6.dp))
                            .background(keyBg)
                            .clickable { onKeyPress(if (key == "ENTER") "\n" else key) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (key == "SHIFT") "⇧" else if (key == "DEL") "⌫" else key,
                            color = textColor,
                            fontSize = if (key.length == 1) 20.sp else 14.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
