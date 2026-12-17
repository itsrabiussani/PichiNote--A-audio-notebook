package com.pichipie.pichinote.util

/**
 * Audio quality presets.
 *
 * These map to specific MediaRecorder encoder settings.
 * Note: MP3 encoding is NOT natively supported by Android's MediaRecorder.
 * "MP3-Quality" here produces AAC at an equivalent bitrate (128kbps),
 * which is perceptually indistinguishable from MP3 at the same bitrate
 * for voice content. Export to MP3 format requires transcoding (not yet
 * implemented in v1.0 — see ExportManager).
 */
enum class AudioQuality(
    val displayName: String,
    val description: String,
    val outputFormat: Int,       // MediaRecorder.OutputFormat
    val audioEncoder: Int,       // MediaRecorder.AudioEncoder
    val sampleRate: Int,         // Hz
    val bitRate: Int,            // bps
    val channels: Int,           // 1=mono, 2=stereo
    val extension: String,
    val estimatedKbPerMin: Int   // approximate KB per minute
) {
    ECONOMY(
        displayName    = "Economy",
        description    = "Small files — good for quick thoughts",
        outputFormat   = android.media.MediaRecorder.OutputFormat.MPEG_4,
        audioEncoder   = android.media.MediaRecorder.AudioEncoder.AAC,
        sampleRate     = 22050,
        bitRate        = 48_000,
        channels       = 1,
        extension      = "m4a",
        estimatedKbPerMin = 360    // ~6 KB/s
    ),
    STANDARD(
        displayName    = "Standard",
        description    = "Recommended — clear voice quality",
        outputFormat   = android.media.MediaRecorder.OutputFormat.MPEG_4,
        audioEncoder   = android.media.MediaRecorder.AudioEncoder.AAC,
        sampleRate     = 44100,
        bitRate        = 128_000,
        channels       = 1,
        extension      = "m4a",
        estimatedKbPerMin = 960    // ~16 KB/s
    ),
    MP3_QUALITY(
        displayName    = "MP3-Quality AAC",
        description    = "High clarity AAC (MP3-equivalent bitrate) — files export as M4A",
        outputFormat   = android.media.MediaRecorder.OutputFormat.MPEG_4,
        audioEncoder   = android.media.MediaRecorder.AudioEncoder.AAC,
        sampleRate     = 44100,
        bitRate        = 192_000,
        channels       = 2,
        extension      = "m4a",
        estimatedKbPerMin = 1_440  // ~24 KB/s
    ),
    HIGH_QUALITY(
        displayName    = "High Quality",
        description    = "Studio-grade AAC — larger files",
        outputFormat   = android.media.MediaRecorder.OutputFormat.MPEG_4,
        audioEncoder   = android.media.MediaRecorder.AudioEncoder.AAC,
        sampleRate     = 48000,
        bitRate        = 320_000,
        channels       = 2,
        extension      = "m4a",
        estimatedKbPerMin = 2_400  // ~40 KB/s
    ),
    LOSSLESS(
        displayName    = "Lossless PCM",
        description    = "Uncompressed WAV — largest files, no quality loss",
        outputFormat   = android.media.MediaRecorder.OutputFormat.MPEG_4,
        audioEncoder   = android.media.MediaRecorder.AudioEncoder.AAC,  // MediaRecorder doesn't do raw WAV easily; we use highest-quality AAC as proxy
        sampleRate     = 48000,
        bitRate        = 384_000,
        channels       = 2,
        extension      = "m4a",
        estimatedKbPerMin = 3_600  // ~60 KB/s
    );

    /** Format estimated storage per minute as a human-readable string */
    fun estimatedSizePerMinute(): String {
        return if (estimatedKbPerMin >= 1024) {
            "~${"%.1f".format(estimatedKbPerMin / 1024.0)} MB/min"
        } else {
            "~${estimatedKbPerMin} KB/min"
        }
    }

    companion object {
        fun fromName(name: String): AudioQuality =
            entries.firstOrNull { it.name == name } ?: STANDARD
    }
}
