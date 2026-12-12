package com.sound.to.haptics.bitchord.data.sources

enum class SourceKind(
    val label: String,
    val labels: List<String>,
    val needsServer: Boolean,
    val canServeLossless: Boolean,
    val rank: Int,
) {
    ADDON(
        label = "Addon",
        labels = listOf("FLAC", "Lossless", "Hi-Res"),
        needsServer = true,
        canServeLossless = true,
        rank = 0,
    ),

    CUSTOM_MODULE(
        label = "Custom module",
        labels = listOf("FLAC", "Lossless", "Hi-Res", "Plugins"),
        needsServer = true,
        canServeLossless = true,
        rank = 0,
    ),

    JIOSAAVN(
        label = "JioSaavn",
        labels = listOf("High Quality", "320kbps"),
        needsServer = false,
        canServeLossless = false,
        rank = 2,
    ),

    YOUTUBE(
        label = "YouTube Music",
        labels = listOf("Lossy", "Full catalogue", "Radio"),
        needsServer = false,
        canServeLossless = false,
        rank = 3,
    ),
    ;

    val isUserAdded: Boolean get() = rank == USER_ADDED

    companion object {
        const val USER_ADDED = 0
    }
}
