package com.dlox.monograph.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.dlox.monograph.MonographApplication
import com.dlox.monograph.audio.SoundEngine
import com.dlox.monograph.haptics.HapticEngine
import com.dlox.monograph.ui.screens.EditorScreen
import com.dlox.monograph.ui.screens.ExportScreen
import com.dlox.monograph.ui.screens.LibraryScreen
import com.dlox.monograph.ui.screens.SettingsScreen
import com.dlox.monograph.ui.screens.TrashScreen
import com.dlox.monograph.ui.theme.Desk

@Composable
fun MonographApp() {
    val context = LocalContext.current
    val app = context.applicationContext as MonographApplication
    val store = app.store

    val entries by store.entries.collectAsState()
    val trash by store.trash.collectAsState()
    val settings by store.settings.collectAsState()

    val sound = remember { SoundEngine(context) }
    val haptics = remember { HapticEngine(context) }
    DisposableEffect(Unit) {
        onDispose { sound.release() }
    }

    var route by rememberSaveable { mutableStateOf("library") }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var exportArchive by rememberSaveable { mutableStateOf(false) }

    fun goBack() {
        when (route) {
            "editor" -> {
                selectedId = null
                route = "library"
            }
            "export" -> {
                route = if (!exportArchive && selectedId != null) "editor" else "library"
            }
            else -> route = "library"
        }
    }

    BackHandler(enabled = route != "library") { goBack() }

    Box(Modifier.fillMaxSize().background(Desk.black)) {
        when (route) {
            "editor" -> {
                val entry = entries.firstOrNull { it.id == selectedId }
                if (entry != null) {
                    EditorScreen(
                        entry = entry,
                        settings = settings,
                        store = store,
                        sound = sound,
                        haptics = haptics,
                        onBack = {
                            selectedId = null
                            route = "library"
                        },
                        onExport = { e ->
                            selectedId = e.id
                            exportArchive = false
                            route = "export"
                        },
                        onDuplicate = { e ->
                            val copy = store.createEntry(e.text)
                            selectedId = copy.id
                        }
                    )
                } else {
                    LaunchedEffect(Unit) { route = "library" }
                }
            }

            "export" -> {
                val entry = if (exportArchive) null else entries.firstOrNull { it.id == selectedId }
                if (exportArchive || entry != null) {
                    ExportScreen(
                        entry = entry,
                        entries = entries,
                        settings = settings,
                        onBack = { goBack() }
                    )
                } else {
                    LaunchedEffect(Unit) { route = "library" }
                }
            }

            "settings" -> {
                SettingsScreen(
                    settings = settings,
                    trashCount = trash.size,
                    entriesCount = entries.size,
                    store = store,
                    onBack = { route = "library" },
                    onOpenTrash = { route = "trash" },
                    onExportArchive = {
                        exportArchive = true
                        selectedId = null
                        route = "export"
                    }
                )
            }

            "trash" -> {
                TrashScreen(
                    trash = trash,
                    onBack = { route = "library" },
                    onRestore = { e -> store.restore(e.id) },
                    onDelete = { e -> store.deleteForever(e.id) },
                    onEmpty = { store.emptyTrash() }
                )
            }

            else -> {
                LibraryScreen(
                    entries = entries,
                    trashCount = trash.size,
                    settings = settings,
                    store = store,
                    onOpen = { e ->
                        selectedId = e.id
                        route = "editor"
                    },
                    onNew = {
                        if (settings.hapticsOn) haptics.ui(settings.hapticStrength)
                        if (settings.soundOn) sound.playSpace(settings.soundVolume)
                        val created = store.createEntry()
                        selectedId = created.id
                        route = "editor"
                    },
                    onOpenSettings = { route = "settings" },
                    onOpenTrash = { route = "trash" },
                    onExport = { e ->
                        selectedId = e.id
                        exportArchive = false
                        route = "export"
                    }
                )
            }
        }
    }
}
