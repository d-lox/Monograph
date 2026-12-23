package com.dlox.monograph.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicReference

/**
 * Local, unlimited, file-per-sheet storage. Nothing leaves the device unless the
 * writer explicitly shares it. Each sheet is its own JSON file, so one huge
 * journal never blocks or rewrites the others.
 */
class MonographStore(context: Context) {

    private val appContext = context.applicationContext
    private val sheetsDir = File(appContext.filesDir, "sheets").apply { mkdirs() }
    private val settingsFile = File(appContext.filesDir, "settings.json")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val pending = ConcurrentHashMap<String, Entry>()
    private val settingsDirty = AtomicReference(false)
    private val writeLock = Any()

    private val _entries = MutableStateFlow<List<Entry>>(emptyList())
    val entries: StateFlow<List<Entry>> = _entries.asStateFlow()

    private val _trash = MutableStateFlow<List<Entry>>(emptyList())
    val trash: StateFlow<List<Entry>> = _trash.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    init {
        loadFromDisk()
        scope.launch {
            while (isActive) {
                delay(350)
                drainWrites()
                writeSettingsIfDirty()
            }
        }
    }

    // ---------------------------------------------------------------- loading

    private fun loadFromDisk() {
        val loaded = ArrayList<Entry>()
        sheetsDir.listFiles { f -> f.name.endsWith(".json") }?.forEach { file ->
            runCatching { entryFromJson(JSONObject(file.readText())) }.getOrNull()?.let { loaded.add(it) }
        }
        val clean = loaded.filter { it.deletedAt == null }.sortedWith(
            compareByDescending<Entry> { it.pinned }.thenByDescending { it.updatedAt }
        )
        val trashed = loaded.filter { it.deletedAt != null }.sortedByDescending { it.deletedAt }
        _entries.value = clean
        _trash.value = trashed

        runCatching {
            if (settingsFile.exists()) _settings.value = settingsFromJson(JSONObject(settingsFile.readText()))
        }

        if (loaded.isEmpty() && !settingsFile.exists()) {
            // A gentle first page so the machine has something to say.
            val welcome = Entry(
                text = "A little room for wonder.\n\nSlow down. Find your next sentence.\n\nEverything you type stays on this device. Write as much as you like — there is no limit here."
            )
            _entries.value = listOf(welcome)
            scheduleWrite(welcome)
        }
    }

    // ---------------------------------------------------------------- entries

    fun createEntry(text: String = ""): Entry {
        val now = System.currentTimeMillis()
        val entry = Entry(createdAt = now, updatedAt = now, text = text)
        _entries.value = listOf(entry) + _entries.value
        scheduleWrite(entry)
        return entry
    }

    fun updateText(id: String, text: String) {
        val current = _entries.value.firstOrNull { it.id == id } ?: return
        if (current.text == text) return
        val updated = current.copy(text = text, updatedAt = System.currentTimeMillis())
        mutate(updated)
    }

    fun updateEntry(entry: Entry) = mutate(entry)

    fun toggleNight(id: String) {
        val current = _entries.value.firstOrNull { it.id == id } ?: return
        mutate(current.copy(night = !current.night))
    }

    fun togglePin(id: String) {
        val current = _entries.value.firstOrNull { it.id == id } ?: return
        // Pinning is filing, not writing: the last-edited time must stay untouched.
        mutate(current.copy(pinned = !current.pinned))
    }

    private fun mutate(updated: Entry) {
        val rest = _entries.value.filter { it.id != updated.id }
        _entries.value = (rest + updated).sortedWith(
            compareByDescending<Entry> { it.pinned }.thenByDescending { it.updatedAt }
        )
        scheduleWrite(updated)
    }

    fun moveToTrash(id: String) {
        val current = _entries.value.firstOrNull { it.id == id } ?: return
        val trashed = current.copy(deletedAt = System.currentTimeMillis())
        _entries.value = _entries.value.filter { it.id != id }
        _trash.value = listOf(trashed) + _trash.value
        scheduleWrite(trashed)
    }

    fun restore(id: String) {
        val current = _trash.value.firstOrNull { it.id == id } ?: return
        val restored = current.copy(deletedAt = null)
        _trash.value = _trash.value.filter { it.id != id }
        _entries.value = (listOf(restored) + _entries.value).sortedWith(
            compareByDescending<Entry> { it.pinned }.thenByDescending { it.updatedAt }
        )
        scheduleWrite(restored)
    }

    fun deleteForever(id: String) {
        _trash.value = _trash.value.filter { it.id != id }
        pending.remove(id)
        scope.launch {
            synchronized(writeLock) {
                File(sheetsDir, "$id.json").delete()
                File(sheetsDir, "$id.tmp").delete()
            }
        }
    }

    fun emptyTrash() {
        val ids = _trash.value.map { it.id }
        _trash.value = emptyList()
        ids.forEach { id ->
            pending.remove(id)
            scope.launch {
                synchronized(writeLock) {
                    File(sheetsDir, "$id.json").delete()
                    File(sheetsDir, "$id.tmp").delete()
                }
            }
        }
    }

    // --------------------------------------------------------------- settings

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        _settings.value = transform(_settings.value)
        settingsDirty.set(true)
    }

    fun flush() {
        scope.launch {
            drainWrites()
            writeSettingsIfDirty()
        }
    }

    // ------------------------------------------------------------ persistence

    private fun scheduleWrite(entry: Entry) {
        pending[entry.id] = entry
    }

    private fun drainWrites() {
        synchronized(writeLock) {
            if (pending.isEmpty()) return
            val batch = pending.values.toList()
            pending.clear()
            batch.forEach { entry ->
                runCatching { writeEntry(entry) }
            }
        }
    }

    private fun writeEntry(entry: Entry) {
        val json = entryToJson(entry).toString()
        val tmp = File(sheetsDir, "${entry.id}.tmp")
        tmp.writeText(json)
        val dest = File(sheetsDir, "${entry.id}.json")
        if (!tmp.renameTo(dest)) {
            dest.writeText(json)
            tmp.delete()
        }
    }

    private fun writeSettingsIfDirty() {
        if (settingsDirty.compareAndSet(true, false)) {
            runCatching {
                val tmp = File(appContext.filesDir, "settings.tmp")
                tmp.writeText(settingsToJson(_settings.value).toString())
                val dest = settingsFile
                if (!tmp.renameTo(dest)) {
                    dest.writeText(tmp.readText())
                    tmp.delete()
                }
            }
        }
    }

    private fun entryToJson(e: Entry) = JSONObject().apply {
        put("id", e.id)
        put("createdAt", e.createdAt)
        put("updatedAt", e.updatedAt)
        put("text", e.text)
        put("deletedAt", e.deletedAt ?: -1L)
        put("pinned", e.pinned)
        put("night", e.night)
    }

    private fun entryFromJson(o: JSONObject): Entry {
        val deleted = o.optLong("deletedAt", -1L)
        return Entry(
            id = o.getString("id"),
            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
            text = o.optString("text", ""),
            deletedAt = if (deleted > 0) deleted else null,
            pinned = o.optBoolean("pinned", false),
            night = o.optBoolean("night", false),
        )
    }

    private fun settingsToJson(s: AppSettings) = JSONObject().apply {
        put("paperTone", s.paperTone)
        put("curvedPaper", s.curvedPaper)
        put("inkStyle", s.inkStyle)
        put("inkDensity", s.inkDensity.toDouble())
        put("typeSize", s.typeSize.toDouble())
        put("margin", s.margin.toDouble())
        put("alignment", s.alignment)
        put("capsuleStyle", s.capsuleStyle)
        put("capsuleColor", s.capsuleColor)
        put("railFinish", s.railFinish)
        put("soundOn", s.soundOn)
        put("soundVolume", s.soundVolume.toDouble())
        put("hapticsOn", s.hapticsOn)
        put("hapticStrength", s.hapticStrength.toDouble())
        put("lampWarmth", s.lampWarmth.toDouble())
        put("lampIntensity", s.lampIntensity.toDouble())
        put("lampBeam", s.lampBeam.toDouble())
        put("lampReach", s.lampReach.toDouble())
        put("nightMode", s.nightMode)
        put("showCharCount", s.showCharCount)
        put("grouping", s.grouping.name)
    }

    private fun settingsFromJson(o: JSONObject) = AppSettings(
        paperTone = o.optString("paperTone", "cream"),
        curvedPaper = o.optBoolean("curvedPaper", true),
        inkStyle = o.optString("inkStyle", "seasoned"),
        inkDensity = o.optDouble("inkDensity", 0.82).toFloat(),
        typeSize = o.optDouble("typeSize", 16.0).toFloat(),
        margin = o.optDouble("margin", 26.0).toFloat(),
        alignment = o.optString("alignment", "start"),
        capsuleStyle = o.optString("capsuleStyle", "classic"),
        capsuleColor = o.optLong("capsuleColor", 0xFFF0EAD9),
        railFinish = o.optString("railFinish", "graphite"),
        soundOn = o.optBoolean("soundOn", true),
        soundVolume = o.optDouble("soundVolume", 0.75).toFloat(),
        hapticsOn = o.optBoolean("hapticsOn", true),
        hapticStrength = o.optDouble("hapticStrength", 0.9).toFloat(),
        lampWarmth = o.optDouble("lampWarmth", 0.62).toFloat(),
        lampIntensity = o.optDouble("lampIntensity", 0.9).toFloat(),
        lampBeam = o.optDouble("lampBeam", 0.6).toFloat(),
        lampReach = o.optDouble("lampReach", 0.68).toFloat(),
        nightMode = o.optBoolean("nightMode", false),
        showCharCount = o.optBoolean("showCharCount", true),
        grouping = Grouping.from(o.optString("grouping", "MONTH")),
    )
}
