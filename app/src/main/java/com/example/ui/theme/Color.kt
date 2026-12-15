package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// CapCut-Inspired Pitch-Black Studio Surfaces
val ObsidianVoid = Color(0xFF000000)            // Pure OLED Black canvas
val ObsidianSurface = Color(0xFF111114)         // Dock, bars, sheets
val ObsidianSurfaceVariant = Color(0xFF1A1A1F)  // Cards & quick-tool tiles
val ObsidianElevated = Color(0xFF24242A)        // Active chips, pressed states
val ObsidianOutline = Color(0xFF2C2C33)         // Hairline dividers
val ObsidianOutlineSubtle = Color(0xFF1F1F25)   // Subtle inner strokes

// Signature CapCut Electric Cyan & Studio Accents
val NeonCyan = Color(0xFF00D4FF)                // Iconic CapCut Cyan / Export / New Project
val NeonCyanBright = Color(0xFF33E8FF)
val NeonCyanContainer = Color(0xFF082E38)
val NeonMagenta = Color(0xFFFF2D78)             // AI / Beat marker highlight
val NeonMagentaContainer = Color(0xFF3D0E22)
val NeonViolet = Color(0xFF8B5CF6)              // Effects track
val NeonVioletContainer = Color(0xFF251A47)

// Semantic Status & Timeline Track Colors (CapCut Track Coding)
val StudioEmerald = Color(0xFF00D68F)           // Audio waveform track
val StudioAmber = Color(0xFFFFB020)             // Text / Captions / Keyframes
val StudioError = Color(0xFFFF453A)             // iOS/CapCut crisp red
val TrackVideoBg = Color(0xFF1C1C22)
val TrackFxBg = Color(0xFF26193B)
val TrackAudioBg = Color(0xFF0E2E2B)
val TrackCaptionBg = Color(0xFF362410)

// Typography Ink (High-Contrast Studio Monochrome)
val InkPrimary = Color(0xFFFFFFFF)
val InkSecondary = Color(0xFF9A9AA3)
val InkMuted = Color(0xFF63636B)

// CapCut Iconic "+ New project" Cyan Gradient & Studio Brushes
val CapCutNewProjectGradient = Brush.horizontalGradient(
    colors = listOf(Color(0xFF00C2FF), Color(0xFF29F0E2))
)

val ArixoNeonGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF00D4FF), Color(0xFF7B61FF), Color(0xFFFF2D78))
)

val ArixoCyanMagentaGradient = Brush.horizontalGradient(
    colors = listOf(NeonCyan, NeonMagenta)
)

val ArixoGlassGradient = Brush.verticalGradient(
    colors = listOf(
        ObsidianElevated.copy(alpha = 0.90f),
        ObsidianSurface.copy(alpha = 0.98f)
    )
)
