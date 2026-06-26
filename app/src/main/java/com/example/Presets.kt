package com.example

data class FilterState(
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val saturation: Float = 0f,
    val warmth: Float = 0f,
    val hue: Float = 0f,
    val vibrance: Float = 0f,
    val clarity: Float = 0f,
    val sharpen: Float = 0f,
    val vignette: Float = 0f,
    val grain: Float = 0f
) {
    fun isDefault(): Boolean {
        return brightness == 0f && contrast == 0f && highlights == 0f && shadows == 0f &&
                saturation == 0f && warmth == 0f && hue == 0f && vibrance == 0f &&
                clarity == 0f && sharpen == 0f && vignette == 0f && grain == 0f
    }
}

object Presets {
    val categories = listOf(
        "Kodak", "Fuji", "Sony", "VSCO", "Google Foto", 
        "Photoshop", "B&W Pro", "Nature", "Sepia", "Retro", "Sinema", "Portrait"
    )

    val list = mapOf(
        "Kodak" to listOf(
            "Gold 200" to FilterState(6f, 10f, -5f, 8f, 18f, 18f, 3f, 6f, 2f, 5f, 10f, 9f),
            "Portra 160" to FilterState(4f, 3f, -8f, 10f, 4f, 10f, 0f, 3f, -3f, 3f, 7f, 4f),
            "Portra 400" to FilterState(6f, 5f, -10f, 12f, 6f, 8f, 0f, 4f, 0f, 3f, 10f, 10f),
            "Portra 800" to FilterState(8f, 2f, -14f, 14f, -2f, 12f, 0f, 2f, -3f, 2f, 14f, 18f),
            "Ektar 100" to FilterState(2f, 18f, 8f, -8f, 40f, -8f, -5f, 14f, 12f, 9f, 8f, 2f),
            "Kodachrome" to FilterState(0f, 22f, 6f, -8f, 28f, -5f, -3f, 10f, 10f, 7f, 12f, 5f),
            "T-Max 400" to FilterState(-2f, 25f, 10f, -10f, -100f, 0f, 0f, 0f, 14f, 10f, 14f, 10f),
            "UltraMax 400" to FilterState(5f, 12f, -3f, 6f, 22f, 12f, 2f, 6f, 4f, 5f, 10f, 14f),
            "Gold 400" to FilterState(8f, 8f, 0f, 8f, 20f, 22f, 3f, 4f, 2f, 4f, 12f, 16f),
            "ColorPlus 200" to FilterState(5f, 6f, 0f, 4f, 14f, 10f, 0f, 3f, 0f, 3f, 8f, 7f),
            "Ektachrome" to FilterState(3f, 15f, 8f, -8f, 32f, -12f, -6f, 12f, 10f, 8f, 8f, 3f),
            "Pro Image 100" to FilterState(4f, 7f, -4f, 7f, 12f, 8f, 0f, 4f, 3f, 4f, 9f, 5f),
            "Portra 160VC" to FilterState(5f, 9f, -5f, 6f, 22f, 10f, 0f, 8f, 3f, 5f, 10f, 6f)
        ),
        "Fuji" to listOf(
            "Velvia 50" to FilterState(1f, 22f, 10f, -10f, 50f, -5f, -4f, 18f, 14f, 12f, 10f, 1f),
            "Velvia 100" to FilterState(1f, 20f, 8f, -8f, 44f, -3f, -3f, 14f, 12f, 10f, 8f, 2f),
            "Astia 100F" to FilterState(5f, 0f, -2f, 12f, -6f, 6f, 0f, 2f, -3f, 3f, 6f, 4f),
            "Provia 100F" to FilterState(3f, 8f, 0f, 0f, 12f, 0f, 0f, 4f, 5f, 5f, 6f, 3f),
            "Pro 400H" to FilterState(8f, -4f, -12f, 14f, -14f, 14f, 0f, -2f, -2f, 0f, 10f, 9f),
            "Acros 100" to FilterState(-2f, 18f, 6f, -8f, -100f, 0f, 0f, 0f, 12f, 9f, 14f, 7f),
            "Eterna 250" to FilterState(-3f, -6f, -14f, 12f, -18f, 5f, 0f, -4f, -2f, 2f, 10f, 6f),
            "Superia 400" to FilterState(4f, 11f, 3f, -4f, 10f, -8f, -6f, 3f, 5f, 6f, 8f, 12f),
            "Superia 800" to FilterState(6f, 9f, 2f, -3f, 6f, -5f, -5f, 2f, 4f, 5f, 10f, 16f),
            "Natura 1600" to FilterState(12f, -10f, -18f, 18f, -22f, 10f, 0f, -6f, -8f, 0f, 20f, 26f),
            "Reala 100" to FilterState(2f, 6f, -3f, 5f, 6f, 3f, 0f, 2f, 3f, 4f, 7f, 4f),
            "Sensia 200" to FilterState(3f, 16f, 7f, -7f, 32f, -3f, -2f, 9f, 11f, 7f, 9f, 4f),
            "Fuji 90s" to FilterState(6f, 14f, 8f, -8f, 24f, 6f, -4f, 9f, 8f, 7f, 14f, 12f),
            "Neopan 400" to FilterState(-2f, 20f, 7f, -7f, -100f, 0f, 0f, 0f, 14f, 9f, 16f, 18f)
        ),
        "Sony" to listOf(
            "ST Standard" to FilterState(0f, 6f, 0f, 0f, 2f, 0f, 0f, 0f, 4f, 6f, 0f, 0f),
            "PT Portrait" to FilterState(6f, -6f, -6f, 10f, -6f, 8f, 0f, 0f, -6f, 2f, 0f, 0f),
            "NT Neutral" to FilterState(0f, -10f, 0f, 0f, -18f, 0f, 0f, -8f, -8f, 0f, 0f, 0f),
            "VV Vivid" to FilterState(0f, 16f, 4f, -4f, 34f, 3f, 0f, 18f, 10f, 9f, 0f, 0f),
            "VV2 Vivid 2" to FilterState(3f, 20f, 6f, -4f, 40f, 0f, 0f, 22f, 18f, 12f, 0f, 0f),
            "FL Film" to FilterState(-4f, 22f, -12f, -6f, -12f, -6f, -8f, 6f, 12f, 7f, 12f, 5f),
            "IN Instant" to FilterState(6f, -18f, -12f, 18f, -22f, 10f, 0f, -12f, -10f, 0f, 10f, 8f),
            "SH Soft High" to FilterState(18f, -12f, -18f, 22f, 6f, 6f, 0f, 6f, -8f, 2f, 0f, 0f),
            "BW Mono" to FilterState(0f, 14f, 0f, 0f, -100f, 0f, 0f, 0f, 10f, 7f, 0f, 4f),
            "SE Sepia" to FilterState(0f, 8f, 0f, 0f, -80f, 40f, 18f, -25f, 5f, 4f, 6f, 4f)
        ),
        "VSCO" to listOf(
            "A1" to FilterState(8f, -6f, -10f, 16f, -16f, 22f, 0f, -2f, -3f, 0f, 12f, 7f),
            "A2" to FilterState(10f, -9f, -14f, 20f, -22f, 26f, 0f, -3f, -5f, 0f, 16f, 9f),
            "A4" to FilterState(6f, -5f, -7f, 13f, -12f, 18f, 0f, -2f, -3f, 0f, 10f, 6f),
            "A6" to FilterState(12f, -11f, -16f, 24f, -26f, 30f, 0f, -4f, -7f, 0f, 18f, 11f),
            "B1" to FilterState(5f, 0f, -6f, 10f, -38f, 0f, 0f, -12f, -6f, 0f, 20f, 12f),
            "B5" to FilterState(3f, 2f, -4f, 8f, -30f, -4f, 0f, -10f, -4f, 0f, 16f, 9f),
            "C1" to FilterState(3f, 9f, 0f, 5f, -16f, -12f, 0f, 0f, 5f, 5f, 10f, 6f),
            "C8" to FilterState(0f, 13f, 0f, 5f, -22f, -18f, -6f, 0f, 7f, 5f, 12f, 7f),
            "E8" to FilterState(6f, -3f, -11f, 15f, -14f, 24f, 0f, -4f, -4f, 0f, 16f, 9f),
            "F1" to FilterState(9f, -4f, -9f, 13f, -20f, 16f, 0f, -2f, -4f, 0f, 12f, 8f),
            "G3" to FilterState(8f, 5f, -5f, 8f, -12f, 5f, 8f, 5f, 3f, 2f, 10f, 6f),
            "HB1" to FilterState(12f, -13f, -22f, 26f, -32f, 32f, 0f, -4f, -9f, 0f, 22f, 13f),
            "HB2" to FilterState(14f, -15f, -24f, 30f, -38f, 34f, 0f, -6f, -10f, 0f, 24f, 15f),
            "M2" to FilterState(15f, -16f, -26f, 32f, -36f, 36f, 0f, -6f, -11f, 0f, 24f, 16f),
            "M5" to FilterState(10f, -11f, -20f, 24f, -28f, 26f, 0f, -4f, -8f, 0f, 20f, 12f),
            "P5" to FilterState(12f, -11f, -16f, 22f, -24f, 20f, 0f, -6f, -7f, 0f, 14f, 10f),
            "S2" to FilterState(-3f, 13f, 3f, -5f, 6f, -6f, -10f, 6f, 11f, 8f, 12f, 7f),
            "T1" to FilterState(0f, 11f, 5f, -5f, 22f, -10f, -6f, 11f, 8f, 6f, 8f, 5f),
            "X1" to FilterState(5f, 5f, -5f, 9f, -9f, 12f, 0f, 2f, 2f, 2f, 10f, 7f)
        ),
        "Google Foto" to listOf(
            "West" to FilterState(5f, -4f, -6f, 12f, -10f, 20f, 0f, 0f, -4f, 2f, 8f, 3f),
            "Vogue" to FilterState(12f, -9f, -12f, 16f, -6f, 5f, -5f, 0f, -5f, 0f, 0f, 0f),
            "Eastside" to FilterState(-3f, 11f, 5f, -9f, 6f, 16f, 5f, 5f, 5f, 4f, 10f, 2f),
            "Honey" to FilterState(10f, 0f, 0f, 8f, 9f, 28f, 0f, 5f, 0f, 0f, 0f, 0f),
            "Palma" to FilterState(3f, 0f, 0f, 5f, -14f, -18f, -10f, 0f, 0f, 2f, 0f, 0f),
            "Metro" to FilterState(-3f, 20f, -6f, -10f, -18f, -6f, 0f, 0f, 14f, 9f, 14f, 5f),
            "Modena" to FilterState(2f, 11f, 5f, 0f, 18f, 18f, 5f, 9f, 6f, 4f, 8f, 4f),
            "Bazaar" to FilterState(8f, -13f, -16f, 20f, -22f, 12f, 0f, -9f, -7f, 0f, 10f, 7f),
            "Eiffel" to FilterState(2f, 5f, 0f, 5f, -100f, 0f, 0f, 0f, 3f, 3f, 5f, 3f),
            "Cooper" to FilterState(0f, 13f, 5f, -3f, 6f, 24f, 8f, 6f, 7f, 5f, 6f, 3f),
            "Vesper" to FilterState(-10f, 16f, -16f, -12f, -12f, -10f, 0f, 0f, 9f, 6f, 22f, 6f),
            "Stark" to FilterState(-3f, 28f, -9f, -12f, -100f, 0f, 0f, 0f, 18f, 10f, 12f, 5f),
            "Noir" to FilterState(-9f, 32f, -16f, -16f, -100f, 0f, 0f, 0f, 20f, 12f, 28f, 7f),
            "Playa" to FilterState(6f, 3f, -5f, 10f, 6f, 20f, 0f, 3f, 0f, 2f, 0f, 0f)
        ),
        "Photoshop" to listOf(
            "Matte" to FilterState(6f, -16f, -22f, 22f, -16f, 5f, 0f, -6f, -9f, 0f, 10f, 6f),
            "Faded Glory" to FilterState(16f, -22f, -28f, 28f, -32f, 18f, 0f, -12f, -12f, 0f, 16f, 12f),
            "Cross Process" to FilterState(3f, 28f, 12f, -18f, 32f, -12f, 18f, 16f, 14f, 9f, 12f, 7f),
            "Cinematic" to FilterState(-6f, 22f, -18f, 6f, -12f, -6f, 0f, 0f, 12f, 7f, 28f, 5f),
            "Bleach Bypass" to FilterState(-6f, 38f, 18f, -18f, -65f, 0f, 0f, 0f, 18f, 12f, 22f, 9f),
            "Velvet" to FilterState(8f, -11f, -12f, 14f, -6f, 14f, 0f, 5f, -6f, 0f, 16f, 7f),
            "Cyanotype" to FilterState(0f, 10f, 5f, -5f, -82f, -44f, -120f, -22f, 9f, 6f, 12f, 4f),
            "HDR Realism" to FilterState(0f, 28f, -22f, 22f, 22f, 3f, 0f, 12f, 28f, 14f, 8f, 2f),
            "Duotone Warm" to FilterState(5f, 16f, 5f, -5f, -52f, 38f, 16f, -16f, 5f, 4f, 10f, 6f),
            "Duotone Cool" to FilterState(2f, 16f, 5f, -5f, -52f, -34f, -22f, -16f, 5f, 4f, 10f, 6f),
            "Punch" to FilterState(0f, 24f, 5f, -5f, 28f, 5f, 0f, 14f, 20f, 12f, 12f, 2f),
            "Soft Glow" to FilterState(12f, -9f, -10f, 12f, -6f, 9f, 0f, 6f, -8f, 0f, 8f, 4f),
            "Golden Split" to FilterState(4f, 11f, 18f, -12f, -22f, 28f, 10f, -6f, 6f, 3f, 12f, 5f),
            "Faded Teal" to FilterState(9f, -6f, -16f, 22f, -22f, -18f, -16f, -10f, -6f, 0f, 14f, 9f),
            "Orange Crush" to FilterState(3f, 16f, 9f, -6f, 12f, 24f, 5f, 12f, 11f, 6f, 10f, 4f)
        ),
        "B&W Pro" to listOf(
            "Ilford HP5" to FilterState(0f, 11f, 5f, -5f, -100f, 0f, 0f, 0f, 11f, 9f, 15f, 14f),
            "Tri-X 400" to FilterState(-3f, 22f, 9f, -9f, -100f, 0f, 0f, 0f, 15f, 11f, 22f, 20f),
            "T-Max 100" to FilterState(0f, 18f, 5f, -5f, -100f, 0f, 0f, 0f, 12f, 10f, 10f, 4f),
            "Acros II" to FilterState(-2f, 20f, 6f, -8f, -100f, 0f, 0f, 0f, 14f, 10f, 14f, 8f),
            "High Key" to FilterState(22f, -6f, 22f, 22f, -100f, 0f, 0f, 0f, 0f, 2f, 0f, 2f),
            "Low Key" to FilterState(-20f, 30f, -22f, -18f, -100f, 0f, 0f, 0f, 18f, 12f, 34f, 9f),
            "Selenium" to FilterState(0f, 11f, 5f, -5f, -88f, -12f, -160f, 0f, 9f, 7f, 16f, 9f),
            "Platinum" to FilterState(5f, 6f, -5f, 8f, -100f, 5f, 0f, 0f, 6f, 4f, 10f, 6f),
            "Monochrome" to FilterState(0f, 9f, 0f, 0f, -100f, 0f, 0f, 0f, 9f, 7f, 10f, 6f),
            "Gritty Street" to FilterState(-5f, 28f, 10f, -12f, -100f, 0f, 0f, 0f, 20f, 12f, 28f, 22f),
            "Soft Matte" to FilterState(6f, -4f, -8f, 12f, -100f, 0f, 0f, 0f, -5f, 0f, 8f, 4f),
            "Infrared" to FilterState(10f, 16f, 20f, 5f, -100f, 0f, 0f, 0f, 12f, 8f, 10f, 8f)
        ),
        "Nature" to listOf(
            "Golden Hour" to FilterState(8f, 10f, 12f, 5f, 18f, 32f, 5f, 12f, 8f, 6f, 10f, 3f),
            "Blue Hour" to FilterState(-5f, 14f, -5f, 6f, 22f, -25f, -15f, 10f, 10f, 6f, 16f, 4f),
            "Forest" to FilterState(-3f, 12f, -8f, 6f, 30f, 8f, -8f, 14f, 12f, 7f, 18f, 4f),
            "Ocean" to FilterState(5f, 8f, 5f, 5f, 25f, -18f, -10f, 12f, 8f, 5f, 8f, 2f),
            "Mountain" to FilterState(3f, 16f, 5f, -5f, 18f, -10f, -5f, 8f, 16f, 9f, 14f, 5f),
            "Desert" to FilterState(8f, 12f, 10f, -5f, 16f, 28f, 8f, 8f, 14f, 7f, 10f, 6f),
            "Autumn" to FilterState(5f, 14f, 5f, 0f, 28f, 25f, 8f, 14f, 10f, 6f, 12f, 4f),
            "Spring Fresh" to FilterState(8f, 6f, -3f, 8f, 22f, 6f, -5f, 12f, 6f, 4f, 6f, 2f),
            "Fog & Mist" to FilterState(10f, -8f, -10f, 18f, -18f, 5f, 0f, -6f, -6f, 2f, 14f, 6f),
            "Sunset Drama" to FilterState(0f, 18f, -10f, 8f, 28f, 36f, 8f, 14f, 12f, 5f, 22f, 5f),
            "Macro Green" to FilterState(3f, 8f, -5f, 5f, 36f, 3f, -12f, 16f, 14f, 10f, 12f, 2f),
            "Overcast" to FilterState(2f, -5f, -5f, 10f, -12f, -5f, 0f, -4f, 4f, 3f, 8f, 3f)
        ),
        "Sepia" to listOf(
            "Classic Sepia" to FilterState(2f, 8f, 0f, 0f, -78f, 40f, 18f, -20f, 3f, 3f, 12f, 8f),
            "Dark Sepia" to FilterState(-6f, 16f, -8f, -5f, -82f, 44f, 20f, -22f, 8f, 5f, 22f, 10f),
            "Warm Antique" to FilterState(6f, 4f, -5f, 8f, -70f, 50f, 15f, -18f, -3f, 2f, 18f, 14f),
            "Coffee Tone" to FilterState(3f, 10f, 5f, 3f, -72f, 35f, 22f, -18f, 4f, 3f, 14f, 9f),
            "Daguerreotype" to FilterState(-4f, 20f, 8f, -12f, -90f, 30f, 10f, -24f, 10f, 6f, 28f, 18f),
            "Faded Amber" to FilterState(12f, -5f, -10f, 14f, -60f, 30f, 12f, -14f, -4f, 0f, 16f, 12f),
            "Bronze" to FilterState(0f, 12f, 3f, 0f, -65f, 32f, 14f, -16f, 6f, 4f, 10f, 7f),
            "Warm Split" to FilterState(4f, 8f, 10f, -8f, -55f, 25f, 10f, -12f, 5f, 3f, 8f, 6f),
            "Aged Photo" to FilterState(8f, -2f, -12f, 12f, -75f, 45f, 20f, -20f, -5f, 0f, 24f, 20f),
            "Red Sepia" to FilterState(2f, 12f, 5f, 0f, -60f, 30f, 8f, -15f, 5f, 4f, 12f, 8f)
        ),
        "Retro" to listOf(
            "Vintage" to FilterState(5f, -2f, -16f, 16f, -28f, 28f, 0f, 0f, -6f, 0f, 26f, 20f),
            "Fade Film" to FilterState(13f, -13f, -22f, 22f, -38f, 22f, 0f, 0f, -9f, 0f, 22f, 16f),
            "Polaroid" to FilterState(10f, -11f, -6f, 16f, -6f, 20f, 0f, 0f, -4f, 0f, 22f, 12f),
            "90s Film" to FilterState(3f, 16f, 5f, -5f, 12f, 8f, -3f, 0f, 5f, 8f, 16f, 12f),
            "Disposable" to FilterState(8f, 13f, 10f, 0f, 6f, 16f, 2f, 0f, 0f, 0f, 14f, 24f),
            "Lomo" to FilterState(-5f, 28f, 5f, -10f, 32f, -5f, 0f, 0f, 12f, 9f, 34f, 16f)
        ),
        "Sinema" to listOf(
            "Moody" to FilterState(-9f, 22f, -22f, 16f, -18f, -12f, 0f, 0f, 12f, 6f, 28f, 9f),
            "Teal Orange" to FilterState(0f, 16f, 9f, -10f, 20f, 14f, 0f, 9f, 9f, 7f, 16f, 5f),
            "Neo Noir" to FilterState(-13f, 32f, -12f, -12f, -74f, -18f, 0f, 0f, 17f, 11f, 38f, 14f),
            "Summer Haze" to FilterState(13f, -6f, -6f, 22f, -14f, 34f, 0f, 0f, -6f, 0f, 9f, 7f),
            "Indie" to FilterState(-4f, 5f, -16f, 16f, -24f, 18f, 0f, 0f, 7f, 2f, 22f, 12f)
        ),
        "Portrait" to listOf(
            "Skin Glow" to FilterState(9f, -6f, -9f, 13f, -6f, 14f, 0f, 0f, -6f, 2f, 10f, 5f),
            "Beauty" to FilterState(13f, -9f, -14f, 16f, -12f, 12f, 0f, 0f, -9f, 0f, 8f, 2f),
            "Golden Hour" to FilterState(8f, 9f, 10f, 5f, 14f, 30f, -5f, 0f, 5f, 4f, 14f, 6f),
            "Pastel" to FilterState(11f, -11f, -11f, 20f, -28f, 20f, 0f, 0f, -7f, 0f, 12f, 7f),
            "Editorial" to FilterState(-5f, 20f, -6f, 6f, -14f, -6f, 0f, 0f, 12f, 8f, 18f, 6f)
        )
    )
}
