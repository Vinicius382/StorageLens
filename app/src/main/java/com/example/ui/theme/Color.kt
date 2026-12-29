package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Minimalista Neutro — Modo Claro (Pedra / Alabastro suave)
val LightBackground = Color(0xFFF7F7F5)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEEEEEC)
val LightSurfaceContainerLow = Color(0xFFFBFBF9)
val LightSurfaceContainer = Color(0xFFF2F2EE)
val LightSurfaceContainerHigh = Color(0xFFE9E9E4)
val LightOnBackground = Color(0xFF18181B)
val LightOnSurface = Color(0xFF18181B)
val LightOnSurfaceVariant = Color(0xFF63636B)
val LightOutline = Color(0xFFD5D5CF)
val LightOutlineVariant = Color(0xFFE5E5E0)

val LightPrimary = Color(0xFF2F455C)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFE3EAF1)
val LightOnPrimaryContainer = Color(0xFF1B2B3A)

val LightSecondary = Color(0xFF535D66)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFE7EAED)
val LightOnSecondaryContainer = Color(0xFF262D33)

val LightTertiary = Color(0xFF4F7B70)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFE0EFEA)
val LightOnTertiaryContainer = Color(0xFF1D3B34)

val LightError = Color(0xFFA94442)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFF6E3E2)
val LightOnErrorContainer = Color(0xFF5F1E1D)

// Minimalista Neutro — Modo Escuro (Carvão / Grafite profundo)
val DarkBackground = Color(0xFF111214)
val DarkSurface = Color(0xFF181A1D)
val DarkSurfaceVariant = Color(0xFF24272C)
val DarkSurfaceContainerLow = Color(0xFF15171A)
val DarkSurfaceContainer = Color(0xFF1C1E22)
val DarkSurfaceContainerHigh = Color(0xFF25282E)
val DarkOnBackground = Color(0xFFF2F2F0)
val DarkOnSurface = Color(0xFFF2F2F0)
val DarkOnSurfaceVariant = Color(0xFF9A9DA6)
val DarkOutline = Color(0xFF3A3E46)
val DarkOutlineVariant = Color(0xFF282B31)

val DarkPrimary = Color(0xFF9DB4C9)
val DarkOnPrimary = Color(0xFF132230)
val DarkPrimaryContainer = Color(0xFF253545)
val DarkOnPrimaryContainer = Color(0xFFDCE6F0)

val DarkSecondary = Color(0xFFB3BAC2)
val DarkOnSecondary = Color(0xFF1F2429)
val DarkSecondaryContainer = Color(0xFF2A2F36)
val DarkOnSecondaryContainer = Color(0xFFDCE0E5)

val DarkTertiary = Color(0xFF7BB3A5)
val DarkOnTertiary = Color(0xFF122C26)
val DarkTertiaryContainer = Color(0xFF203A34)
val DarkOnTertiaryContainer = Color(0xFFD1EAE3)

val DarkError = Color(0xFFD98482)
val DarkOnError = Color(0xFF3E1211)
val DarkErrorContainer = Color(0xFF4D2322)
val DarkOnErrorContainer = Color(0xFFF7D5D4)

@Immutable
data class CategoryPalette(
    val images: Color,
    val videos: Color,
    val audio: Color,
    val documents: Color,
    val apks: Color,
    val archives: Color,
    val other: Color,
    val systemRestricted: Color,
    val barTrack: Color,
    val folderBar: Color,
    val appBinaryBar: Color,
    val appDataBar: Color,
    val appCacheBar: Color
)

val LightCategoryPalette = CategoryPalette(
    images = Color(0xFF5B9A8B),          // Verde-sálvia suave
    videos = Color(0xFFC97A63),          // Terracota fosco
    audio = Color(0xFF8A7CB4),           // Lavanda acinzentada
    documents = Color(0xFF5E83A8),       // Azul-aço calmo
    apks = Color(0xFFC49A45),            // Ocre suave
    archives = Color(0xFFA0768C),        // Malva discreto
    other = Color(0xFF8C9099),           // Pedra neutra
    systemRestricted = Color(0xFFB7B3A9),// Ardósia-areia suave para Sistema / Restrito
    barTrack = Color(0xFFE7E7E2),
    folderBar = Color(0xFF5D768E),
    appBinaryBar = Color(0xFF5E83A8),
    appDataBar = Color(0xFF5B9A8B),
    appCacheBar = Color(0xFFC49A45)
)

val DarkCategoryPalette = CategoryPalette(
    images = Color(0xFF6FB3A3),
    videos = Color(0xFFD98D76),
    audio = Color(0xFFA396CC),
    documents = Color(0xFF779CC2),
    apks = Color(0xFFD6AE5C),
    archives = Color(0xFFBA90A6),
    other = Color(0xFF7A7F8A),
    systemRestricted = Color(0xFF4F535D),// Grafite neutro suave para Sistema / Restrito
    barTrack = Color(0xFF282B31),
    folderBar = Color(0xFF7E99B3),
    appBinaryBar = Color(0xFF779CC2),
    appDataBar = Color(0xFF6FB3A3),
    appCacheBar = Color(0xFFD6AE5C)
)

val LocalCategoryPalette = staticCompositionLocalOf { LightCategoryPalette }
