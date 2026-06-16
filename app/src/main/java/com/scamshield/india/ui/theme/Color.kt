package com.scamshield.india.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// ═══════════════════════════════════════════════════════════════════
//  SCAMSHIELD DESIGN SYSTEM
//  Palette: Deep Crimson · Warm Amber · Charcoal · Forest Green
//  No blue — cybersecurity guardian energy
// ═══════════════════════════════════════════════════════════════════

// ─── Crimson Ramp (Primary Brand) ───────────────────────────────────
val Crimson50    = Color(0xFFFBECEC)
val Crimson100   = Color(0xFFF5C0C0)
val Crimson200   = Color(0xFFEC8A8A)
val Crimson400   = Color(0xFFD63838)
val Crimson500   = Color(0xFFBF2020)
val Crimson600   = Color(0xFF9A1212)
val Crimson700   = Color(0xFF7A0D0D)
val Crimson900   = Color(0xFF3D0606)

// ─── Amber Ramp (Warning / Secondary) ───────────────────────────────
val Amber50      = Color(0xFFFFF8EC)
val Amber100     = Color(0xFFFFE4A8)
val Amber200     = Color(0xFFFFCB60)
val Amber400     = Color(0xFFF0A500)
val Amber500     = Color(0xFFD08800)
val Amber600     = Color(0xFFA86A00)
val Amber700     = Color(0xFF854F00)
val Amber900     = Color(0xFF3D2400)

// ─── Forest Green Ramp (Safe / Success) ─────────────────────────────
val Forest50     = Color(0xFFECF5EC)
val Forest100    = Color(0xFFC2E0C2)
val Forest200    = Color(0xFF8DC78D)
val Forest400    = Color(0xFF3A9A3A)
val Forest500    = Color(0xFF2A7A2A)
val Forest600    = Color(0xFF1D601D)
val Forest700    = Color(0xFF134513)
val Forest900    = Color(0xFF081E08)

// ─── Charcoal Ramp (Neutral / Text) ─────────────────────────────────
val Charcoal50   = Color(0xFFF5F4F2)
val Charcoal100  = Color(0xFFE8E6E1)
val Charcoal200  = Color(0xFFCECBC3)
val Charcoal300  = Color(0xFFABA8A0)
val Charcoal400  = Color(0xFF807D75)
val Charcoal500  = Color(0xFF5A5852)
val Charcoal600  = Color(0xFF3E3C38)
val Charcoal700  = Color(0xFF282724)
val Charcoal800  = Color(0xFF1A1917)
val Charcoal900  = Color(0xFF0E0D0C)

// ─── Accent Vermillion (keyword highlight) ───────────────────────────
val Vermillion   = Color(0xFFE84B2A)
val VermillionDark = Color(0xFFC13A20)

// ─── Pure tones ──────────────────────────────────────────────────────
val White        = Color(0xFFFFFFFF)
val OffWhite     = Color(0xFFFAF9F7)
val Black        = Color(0xFF0A0908)


// ═══════════════════════════════════════════════════════════════════
//  LIGHT COLOR SCHEME
// ═══════════════════════════════════════════════════════════════════
val ScamShieldLightColors = lightColorScheme(
    primary          = Crimson500,
    onPrimary        = White,
    primaryContainer = Crimson50,
    onPrimaryContainer = Crimson700,

    secondary        = Amber500,
    onSecondary      = White,
    secondaryContainer = Amber50,
    onSecondaryContainer = Amber700,

    tertiary         = Forest500,
    onTertiary       = White,
    tertiaryContainer = Forest50,
    onTertiaryContainer = Forest700,

    error            = Crimson600,
    onError          = White,
    errorContainer   = Crimson50,
    onErrorContainer = Crimson700,

    background       = OffWhite,
    onBackground     = Charcoal800,

    surface          = White,
    onSurface        = Charcoal700,
    surfaceVariant   = Charcoal50,
    onSurfaceVariant = Charcoal500,

    outline          = Charcoal200,
    outlineVariant   = Charcoal100,

    inverseSurface   = Charcoal800,
    inverseOnSurface = Charcoal50,
    inversePrimary   = Crimson200,
)

// ═══════════════════════════════════════════════════════════════════
//  DARK COLOR SCHEME
// ═══════════════════════════════════════════════════════════════════
val ScamShieldDarkColors = darkColorScheme(
    primary          = Crimson200,
    onPrimary        = Crimson900,
    primaryContainer = Crimson700,
    onPrimaryContainer = Crimson50,

    secondary        = Amber200,
    onSecondary      = Amber900,
    secondaryContainer = Amber700,
    onSecondaryContainer = Amber50,

    tertiary         = Forest200,
    onTertiary       = Forest900,
    tertiaryContainer = Forest700,
    onTertiaryContainer = Forest50,

    error            = Crimson200,
    onError          = Crimson900,
    errorContainer   = Crimson700,
    onErrorContainer = Crimson50,

    background       = Charcoal900,
    onBackground     = Charcoal100,

    surface          = Charcoal800,
    onSurface        = Charcoal100,
    surfaceVariant   = Charcoal700,
    onSurfaceVariant = Charcoal300,

    outline          = Charcoal600,
    outlineVariant   = Charcoal700,

    inverseSurface   = Charcoal100,
    inverseOnSurface = Charcoal800,
    inversePrimary   = Crimson500,
)
