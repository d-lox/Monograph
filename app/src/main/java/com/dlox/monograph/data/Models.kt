package com.dlox.monograph.data

import java.util.UUID

/** A single sheet of paper in the box. */
data class Entry(
    val id: String = UUID.randomUUID().toString(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val text: String = "",
    val deletedAt: Long? = null,
    val pinned: Boolean = false,
    val night: Boolean = false,
) {
    val title: String
        get() = text.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() }
            ?.take(60)
            ?: "Untitled page"

    val preview: String
        get() = text.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .drop(1)
            .joinToString(" ")
            .take(140)

    val wordCount: Int
        get() {
            val t = text.trim()
            if (t.isEmpty()) return 0
            return t.split(Regex("\\s+")).size
        }

    val charCount: Int get() = text.length

    val isEmpty: Boolean get() = text.isBlank()
}

enum class Grouping(val label: String) {
    DAY("Day"), WEEK("Week"), MONTH("Month");

    companion object {
        fun from(value: String?): Grouping =
            entries.firstOrNull { it.name.equals(value, true) } ?: MONTH
    }
}

/** Everything that makes the little machine feel like yours. */
data class AppSettings(
    val paperTone: String = "cream",          // cream, ivory, blue, kraft, charcoal
    val curvedPaper: Boolean = true,
    val inkStyle: String = "seasoned",        // fresh, seasoned, worn, clean
    val inkDensity: Float = 0.82f,
    val typeSize: Float = 16f,
    val margin: Float = 26f,
    val alignment: String = "start",          // start, center
    val capsuleStyle: String = "classic",     // classic, voxel, rock, glass
    val capsuleColor: Long = 0xFFF0EAD9,      // ARGB
    val railFinish: String = "graphite",      // graphite, brass, silver
    val soundOn: Boolean = true,
    val soundVolume: Float = 0.75f,
    val hapticsOn: Boolean = true,
    val hapticStrength: Float = 0.9f,
    val lampWarmth: Float = 0.62f,
    val lampIntensity: Float = 0.9f,
    val lampBeam: Float = 0.6f,
    val lampReach: Float = 0.68f,
    val nightMode: Boolean = false,
    val showCharCount: Boolean = true,
    val grouping: Grouping = Grouping.MONTH,
)
