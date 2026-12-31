package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Seedbed — Notion-Inspired Warm Paper (Light)
val PaperCanvas = Color(0xFFF7F6F3)
val PaperSurface = Color(0xFFFFFFFF)
val PaperSurfaceVariant = Color(0xFFEFEDE8)
val PaperBorder = Color(0xFFE3E0D8)
val PaperInk = Color(0xFF2F3437)
val PaperInkMuted = Color(0xFF787774)
val PaperSage = Color(0xFF4F6F52)
val PaperSageContainer = Color(0xFFE4ECE4)
val PaperSageOnContainer = Color(0xFF243B27)
val PaperTerracotta = Color(0xFFB35C44)
val PaperSlateBlue = Color(0xFF4F6B7A)

// Seedbed — Notion-Inspired Warm Slate (Dark)
val SlateCanvas = Color(0xFF191919)
val SlateSurface = Color(0xFF232322)
val SlateSurfaceVariant = Color(0xFF2C2C2A)
val SlateBorder = Color(0xFF363634)
val SlateInk = Color(0xFFEBEBEA)
val SlateInkMuted = Color(0xFF9B9A97)
val SlateSage = Color(0xFF8AB48F)
val SlateSageContainer = Color(0xFF2A382B)
val SlateSageOnContainer = Color(0xFFD0E6D2)
val SlateTerracotta = Color(0xFFD68570)
val SlateSlateBlue = Color(0xFF7DA3B8)

// Subtle Notion-inspired folder accent tags
object NotionTagColors {
    val Sage = Color(0xFF5D7F61)
    val Sand = Color(0xFFC4A77D)
    val Terracotta = Color(0xFFC4745E)
    val Ocean = Color(0xFF5B7D92)
    val Lavender = Color(0xFF827397)
    val Pebble = Color(0xFF8E8C84)
    val Moss = Color(0xFF7B8E61)
    val Rose = Color(0xFFB57A84)

    val all: List<Pair<String, Color>> = listOf(
        "sage" to Sage,
        "sand" to Sand,
        "terracotta" to Terracotta,
        "ocean" to Ocean,
        "lavender" to Lavender,
        "pebble" to Pebble,
        "moss" to Moss,
        "rose" to Rose
    )

    fun fromKey(key: String?): Color =
        all.firstOrNull { it.first == key }?.second ?: Sage
}
