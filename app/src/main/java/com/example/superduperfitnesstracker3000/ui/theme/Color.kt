package com.example.superduperfitnesstracker3000.ui.theme

import androidx.compose.ui.graphics.Color

// Brand: energetic emerald, warm coral, ocean blue.
val Emerald = Color(0xFF10B981)
val EmeraldDark = Color(0xFF047857)
val Coral = Color(0xFFFF7A45)
val Ocean = Color(0xFF3B82F6)
val Violet = Color(0xFF8B5CF6)
val Amber = Color(0xFFF59E0B)

// Accent colours used for specific metrics across the app (work on light and dark backgrounds).
object Accent {
    val weight = Emerald
    val calories = Coral
    val protein = Violet
    val water = Ocean
    val strength = Amber

    // Frequency target status on the Lifts tab.
    val targetDone = Emerald
    val targetTodo = Amber
    val targetBehind = Coral
}
