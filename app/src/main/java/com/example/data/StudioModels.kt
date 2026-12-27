package com.example.data

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

// --- Safe Enum Helpers ---

inline fun <reified T : Enum<T>> safeEnum(raw: String?, default: T): T =
    enumValues<T>().firstOrNull { it.name == raw } ?: default

enum class PlanTier(
    val label: String,
    val priceLabel: String,
    val quotaMb: Long,
    val quotaDisplay: String,
    val maxResolutionLabel: String,
    val removesWatermark: Boolean,
    val unlocksProFx: Boolean,
    val tagline: String,
) {
    FREE(
        label = "Creator Free",
        priceLabel = "$0 / mo",
        quotaMb = 5120L,
        quotaDisplay = "5 GB",
        maxResolutionLabel = "1080p • 30fps",
        removesWatermark = false,
        unlocksProFx = false,
        tagline = "Core cuts, basic filters & cloud drafts"
    ),
    PRO(
        label = "RonMaster Pro",
        priceLabel = "$9.99 / mo",
        quotaMb = 25600L,
        quotaDisplay = "25 GB",
        maxResolutionLabel = "4K UHD • 60fps",
        removesWatermark = true,
        unlocksProFx = true,
        tagline = "No watermark, 4K HEVC, Pro transitions & LUTs"
    ),
    STUDIO(
        label = "Studio Max",
        priceLabel = "$24.99 / mo",
        quotaMb = 102400L,
        quotaDisplay = "100 GB",
        maxResolutionLabel = "4K RAW • 150 Mbps",
        removesWatermark = true,
        unlocksProFx = true,
        tagline = "ProRes Proxy, priority cloud sync & team archive"
    )
}

enum class AspectRatioOption(val label: String, val ratio: Float, val platformHint: String) {
    RATIO_16_9("16:9", 16f / 9f, "YouTube / Cinema"),
    RATIO_9_16("9:16", 9f / 16f, "Reels / TikTok / Shorts"),
    RATIO_1_1("1:1", 1f, "Square Feed"),
    RATIO_4_5("4:5", 4f / 5f, "Instagram Portrait"),
}

enum class ResolutionOption(
    val label: String,
    val dimensions: String,
    val defaultBitrateMbps: Int,
    val requiresPro: Boolean
) {
    HD_1080P("1080p HD", "1920 × 1080", 16, false),
    UHD_4K("4K UHD", "3840 × 2160", 60, true),
    RAW_4K_60("4K RAW", "3840 × 2160 HDR", 110, true),
}

enum class CodecOption(val label: String, val subtitle: String, val sizeMultiplier: Float) {
    H265_HEVC("H.265 HEVC", "Best 4K quality / compact", 1.0f),
    H264_AVC("H.264 AVC", "Maximum social compatibility", 1.35f),
    PRORES_PROXY("ProRes Proxy", "Editing master intermediate", 2.2f),
}

enum class FilterPreset(
    val label: String,
    val proOnly: Boolean,
    val contrast: Float,
    val saturation: Float,
    val brightness: Float,
    val rGain: Float,
    val gGain: Float,
    val bGain: Float,
) {
    NONE("Original", false, 1f, 1f, 0f, 1f, 1f, 1f),
    TEAL_ORANGE("Teal & Orange", false, 1.15f, 1.2f, -4f, 1.14f, 1.0f, 1.06f),
    CYBER_NEON("Cyber Neon", true, 1.22f, 1.35f, -6f, 0.94f, 1.06f, 1.22f),
    GOLDEN_HOUR("Golden Hour", false, 1.08f, 1.18f, 8f, 1.18f, 1.06f, 0.86f),
    NOIR_FILM("Noir Film", false, 1.32f, 0.0f, -6f, 1f, 1f, 1f),
    NORDIC_ICE("Nordic Ice", true, 1.1f, 0.82f, 4f, 0.88f, 1.02f, 1.18f),
    KODAK_2383("Kodak 2383", true, 1.18f, 1.08f, -2f, 1.1f, 1.02f, 0.94f),
    ANAMORPHIC("Anamorphic", true, 1.2f, 1.12f, -5f, 0.96f, 1.04f, 1.12f),
}

enum class TransitionPreset(val label: String, val shortLabel: String, val proOnly: Boolean) {
    CUT("Hard Cut", "Cut", false),
    CROSS_DISSOLVE("Cross Dissolve", "Dissolve", false),
    WHIP_PAN("Whip Pan", "Whip", true),
    ZOOM_BLUR("Zoom Blur", "Zoom", true),
    GLITCH_SYNC("Glitch Sync", "Glitch", true),
    LUMA_FADE("Luma Fade", "Luma", false),
    FLASH_WHITE("Flash White", "Flash", false),
}

enum class EqPreset(val label: String, val bands: List<Float>) {
    FLAT("Flat", listOf(0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f)),
    VOCAL_CRISP("Vocal Crisp", listOf(0.35f, 0.4f, 0.55f, 0.72f, 0.84f, 0.75f, 0.62f)),
    BASS_BOOST("Bass Boost", listOf(0.88f, 0.8f, 0.65f, 0.5f, 0.48f, 0.52f, 0.5f)),
    CINEMA_WIDE("Cinema Wide", listOf(0.72f, 0.62f, 0.46f, 0.58f, 0.7f, 0.78f, 0.68f)),
    PODCAST("Podcast", listOf(0.28f, 0.42f, 0.68f, 0.82f, 0.72f, 0.56f, 0.42f)),
}

enum class TrackType(val label: String) {
    VIDEO("Video"),
    VOICE("Voiceover"),
    MUSIC("Music"),
    SFX("SFX"),
}

enum class SocialDestination(val label: String, val spec: String, val mimeHint: String) {
    YOUTUBE_4K("YouTube 4K", "16:9 • 60 Mbps HEVC", "video/mp4"),
    TIKTOK_REELS("TikTok / Reels", "9:16 • 60fps Vertical", "video/mp4"),
    INSTAGRAM("Instagram", "4:5 / 9:16 • HDR", "video/mp4"),
    SHORTS("YT Shorts", "9:16 • Under 60s", "video/mp4"),
    CLOUD_DRIVE("Cloud Store", "Synced Master Backup", "video/mp4"),
}

enum class CoverKey(@DrawableRes val drawableRes: Int, val label: String) {
    SUNSET(R.drawable.img_clip_sunset, "Coastal Sunset"),
    NEON(R.drawable.img_clip_neon, "Tokyo Rain Neon"),
    ALPINE(R.drawable.img_clip_alpine, "Alpine Twilight"),
    STUDIO(R.drawable.img_hero_studio, "City Night Grade"),
}

fun coverDrawableFor(key: String): Int =
    CoverKey.entries.firstOrNull { it.name == key }?.drawableRes ?: R.drawable.img_clip_sunset

// --- Firestore Data Models (All properties defaulted, @Keep, @IgnoreExtraProperties, @DocumentId) ---

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Creator",
    val planTier: String = PlanTier.FREE.name,
    val storageQuotaMb: Long = 5120L,
    val storageUsedMb: Long = 0L,
    val defaultResolution: String = ResolutionOption.UHD_4K.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StudioProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "Untitled Cut",
    val aspectRatio: String = AspectRatioOption.RATIO_16_9.name,
    val resolution: String = ResolutionOption.UHD_4K.name,
    val fps: Long = 60L,
    val durationSec: Long = 45L,
    val activeFilter: String = FilterPreset.TEAL_ORANGE.name,
    val filterIntensity: Long = 75L,
    val exposure: Long = 0L,
    val contrast: Long = 8L,
    val saturation: Long = 6L,
    val activeTransition: String = TransitionPreset.CROSS_DISSOLVE.name,
    val transitionDurationMs: Long = 450L,
    val masterVolume: Long = 100L,
    val voiceGainDb: Long = 0L,
    val musicVolume: Long = 65L,
    val noiseReduction: Long = 35L,
    val eqPreset: String = EqPreset.CINEMA_WIDE.name,
    val clipCount: Long = 3L,
    val coverKey: String = CoverKey.SUNSET.name,
    val status: String = "CLOUD_SYNCED",
    val cloudSizeMb: Long = 280L,
    val socialTarget: String = SocialDestination.YOUTUBE_4K.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TimelineClip(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val trackType: String = TrackType.VIDEO.name,
    val label: String = "Clip",
    val sourceKey: String = CoverKey.SUNSET.name,
    val localUri: String = "",
    val startMs: Long = 0L,
    val durationMs: Long = 15000L,
    val trimStartMs: Long = 0L,
    val volume: Long = 100L,
    val speedPercent: Long = 100L,
    val transitionAfter: String = TransitionPreset.CROSS_DISSOLVE.name,
    val muted: Boolean = false,
    val orderIndex: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ExportRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val projectTitle: String = "",
    val resolution: String = ResolutionOption.UHD_4K.name,
    val codec: String = CodecOption.H265_HEVC.name,
    val fps: Long = 60L,
    val bitrateMbps: Long = 60L,
    val estimatedSizeMb: Long = 320L,
    val destination: String = SocialDestination.YOUTUBE_4K.name,
    val status: String = "READY",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
