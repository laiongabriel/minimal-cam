package com.laion.minimalcam

import android.content.Context
import android.util.Size
import androidx.camera.video.Quality
import java.util.Locale
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class PhotoSize(
    val width: Int,
    val height: Int,
)

data class PhotoSizeOption(
    val width: Int,
    val height: Int,
    val aspect: CaptureAspectRatio,
) {
    val key: String
        get() = "${width}x$height"

    val megapixels: String
        get() = formatMegapixels(width.toLong() * height)

    val label: String
        get() = "$megapixels · ${aspect.label}"

    val dialogLabel: String
        get() = "${height}×${width} · $megapixels"

    val size: Size
        get() = Size(width, height)
}

fun bestPhotoOptionForAspect(
    options: List<PhotoSizeOption>,
    aspect: CaptureAspectRatio,
): PhotoSizeOption? = options
    .filter { it.aspect == aspect }
    .maxByOrNull { it.width.toLong() * it.height }

fun pickPhotoOptionForAspect(
    currentOptions: List<PhotoSizeOption>,
    currentKey: String,
    targetOptions: List<PhotoSizeOption>,
): PhotoSizeOption? {
    val current = currentOptions.firstOrNull { it.key == currentKey } ?: return null
    return bestPhotoOptionForAspect(targetOptions, current.aspect)
}

internal fun buildPhotoSizeOptions(
    sizes: List<PhotoSize>,
    fullAspect: Double = 2340.0 / 1080.0,
): List<PhotoSizeOption> = sizes
    .mapNotNull { size ->
        if (size.width.toLong() * size.height < 500_000) return@mapNotNull null
        val aspect = photoAspectOf(size, fullAspect) ?: return@mapNotNull null
        PhotoSizeOption(size.width, size.height, aspect)
    }
    .distinctBy { it.key }
    .sortedWith(
        compareBy(
            { photoAspectOrder.indexOf(it.aspect) },
            { -it.width.toLong() * it.height },
        ),
    )

internal fun defaultPhotoSize(options: List<PhotoSizeOption>): PhotoSizeOption? =
    options.firstOrNull { it.aspect == CaptureAspectRatio.STANDARD }
        ?: options.firstOrNull()

private val photoAspectOrder = listOf(
    CaptureAspectRatio.FULL,
    CaptureAspectRatio.WIDE,
    CaptureAspectRatio.STANDARD,
    CaptureAspectRatio.SQUARE,
)

private fun photoAspectOf(size: PhotoSize, fullAspect: Double): CaptureAspectRatio? {
    val width = size.width.toLong()
    val height = size.height.toLong()
    return when {
        width == height -> CaptureAspectRatio.SQUARE
        width * 9 == height * 16 -> CaptureAspectRatio.WIDE
        width * 3 == height * 4 -> CaptureAspectRatio.STANDARD
        abs(width.toDouble() / height - fullAspect) < 0.02 ->
            CaptureAspectRatio.FULL
        else -> null
    }
}

data class VideoSizeOption(
    val quality: Quality,
    val use16x9: Boolean,
    val width: Int,
    val height: Int,
) {
    val name: String
        get() = "${quality.storageKey}_${if (use16x9) "169" else "43"}"

    val label: String
        get() = "${height}×${width} · ${quality.displayLabel(use16x9)}"

    val shortLabel: String
        get() = "${quality.displayLabel(use16x9)} · ${height}×${width}"
}

internal fun buildVideoSizeOptions(
    qualities: List<Quality>,
    videoSizes: Set<Pair<Int, Int>>,
): List<VideoSizeOption> = qualities
    .flatMap { quality ->
        listOf(true, false).mapNotNull { use16x9 ->
            val size = expectedVideoSize(quality, use16x9) ?: return@mapNotNull null
            if (size !in videoSizes) return@mapNotNull null
            VideoSizeOption(quality, use16x9, size.first, size.second)
        }
    }
    .distinctBy { it.name }
    .sortedWith(compareByDescending { it.width.toLong() * it.height })

internal fun defaultVideoSize(options: List<VideoSizeOption>): VideoSizeOption? =
    options.firstOrNull { it.use16x9 && it.quality == Quality.FHD }
        ?: options.firstOrNull { it.use16x9 }
        ?: options.firstOrNull()

enum class PhotoFormat(val label: String) {
    JPEG("JPEG"),
    ULTRA_HDR("Ultra HDR"),
}

enum class GridStyle {
    OFF,
    THIRDS,
    QUARTERS,
    GOLDEN,
    ;

    val lineFractions: List<Float>
        get() = when (this) {
            OFF -> emptyList()
            THIRDS -> listOf(1f / 3f, 2f / 3f)
            QUARTERS -> listOf(0.25f, 0.5f, 0.75f)
            GOLDEN -> listOf(0.382f, 0.618f)
        }
}

val PHOTO_QUALITY_OPTIONS = listOf(100, 95, 90, 85)

fun formatMegapixels(area: Long, locale: Locale = Locale.getDefault()): String {
    val megapixels = area / 1_000_000.0
    val rounded = round(megapixels * 10) / 10
    val number = if (rounded % 1.0 == 0.0) {
        rounded.toInt().toString()
    } else {
        String.format(locale, "%.1f", rounded)
    }
    return "$number MP"
}

fun formatZoomFactor(factor: Float, locale: Locale = Locale.getDefault()): String =
    String.format(locale, "%.1f×", factor)

internal fun iconRotationForGravity(
    x: Float,
    y: Float,
    z: Float,
    current: Int = 0,
): Int {
    val magnitude = sqrt(x * x + y * y + z * z)
    if (magnitude < 0.1f) return current
    // Deitado, a gravidade fica no eixo Z e o atan2 vira ruído. Só
    // considera o giro quando o aparelho está claramente inclinado.
    val tiltFromFlat = Math.toDegrees(
        acos((abs(z) / magnitude).coerceIn(-1f, 1f).toDouble()),
    ).toFloat()
    if (tiltFromFlat < ROTATION_MIN_TILT_DEGREES) return current
    if (x == 0f && y == 0f) return current
    val angle = Math.toDegrees(atan2(x.toDouble(), y.toDouble())).toFloat()
    val nearest = ((angle / 90f).roundToInt() * 90 % 360 + 360) % 360
    if (nearest == current) return current
    // Só gira quando o aparelho passa de 60° da posição atual, para
    // não virar com qualquer inclinação pequena.
    return if (abs(shortestAngleDelta(angle, current)) >= ROTATION_DEAD_ZONE_DEGREES) {
        nearest
    } else {
        current
    }
}

internal fun captureRotationForOrientation(orientationDegrees: Int): Int {
    return ((orientationDegrees % 360) + 360) % 360
}

private const val ROTATION_MIN_TILT_DEGREES = 30f
private const val ROTATION_DEAD_ZONE_DEGREES = 60f

private fun shortestAngleDelta(angle: Float, current: Int): Float {
    val diff = (angle - current) % 360f
    return (diff + 540f) % 360f - 180f
}

internal fun relativeZoomFactor(
    mainFocalLength: Float,
    mainSensorWidth: Float,
    ultrawideFocalLength: Float,
    ultrawideSensorWidth: Float,
): Float? {
    if (mainFocalLength <= 0f || mainSensorWidth <= 0f ||
        ultrawideFocalLength <= 0f || ultrawideSensorWidth <= 0f
    ) {
        return null
    }
    val mainEquivalent = mainFocalLength / mainSensorWidth
    val ultrawideEquivalent = ultrawideFocalLength / ultrawideSensorWidth
    return ultrawideEquivalent / mainEquivalent
}

val Quality.storageKey: String
    get() = toString()

fun Quality.displayLabel(use16x9: Boolean): String = when (this) {
    Quality.UHD -> "4K"
    Quality.QHD -> if (use16x9) "2K" else "1440p"
    Quality.FHD -> "1080p"
    Quality.HD -> "720p"
    Quality.SD -> if (use16x9) "360p" else "480p"
    else -> storageKey
}

internal fun expectedVideoSize(quality: Quality, use16x9: Boolean): Pair<Int, Int>? =
    when (quality) {
        Quality.UHD -> if (use16x9) 3840 to 2160 else 2880 to 2160
        Quality.QHD -> if (use16x9) 2560 to 1440 else 1920 to 1440
        Quality.FHD -> if (use16x9) 1920 to 1080 else 1440 to 1080
        Quality.HD -> if (use16x9) 1280 to 720 else 960 to 720
        Quality.SD -> if (use16x9) 640 to 360 else 640 to 480
        else -> null
    }

data class CameraSettings(
    val photoSizeBack: String = "",
    val photoSizeUltra: String = "",
    val photoSizeFront: String = "",
    val videoSizeBack: String = "",
    val videoSizeUltra: String = "",
    val videoSizeFront: String = "",
    val photoQuality: Int = 100,
    val photoFormat: PhotoFormat = PhotoFormat.JPEG,
    val hdrAuto: Boolean = true,
    val videoFps: Int = 30,
    val stabilization: Boolean = false,
    val captureSounds: Boolean = true,
    val gridStyle: GridStyle = GridStyle.OFF,
)

class CameraSettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): CameraSettings = CameraSettings(
        photoSizeBack = prefs.getString(KEY_PHOTO_SIZE_BACK, null)
            ?: prefs.getString(KEY_PHOTO_RESOLUTION_BACK, "")
            ?: "",
        photoSizeUltra = prefs.getString(KEY_PHOTO_SIZE_ULTRA, null)
            ?: prefs.getString(KEY_PHOTO_RESOLUTION_ULTRA, "")
            ?: "",
        photoSizeFront = prefs.getString(KEY_PHOTO_SIZE_FRONT, null)
            ?: prefs.getString(KEY_PHOTO_RESOLUTION_FRONT, "")
            ?: "",
        videoSizeBack = prefs.getString(KEY_VIDEO_SIZE_BACK, null)
            ?: prefs.getString(KEY_VIDEO_QUALITY, null)?.let { "${it}_169" }
            ?: "",
        videoSizeUltra = prefs.getString(KEY_VIDEO_SIZE_ULTRA, "") ?: "",
        videoSizeFront = prefs.getString(KEY_VIDEO_SIZE_FRONT, "") ?: "",
        photoQuality = prefs.getInt(KEY_PHOTO_QUALITY, 100)
            .takeIf { it in PHOTO_QUALITY_OPTIONS }
            ?: 100,
        photoFormat = runCatching {
            PhotoFormat.valueOf(
                prefs.getString(KEY_PHOTO_FORMAT, PhotoFormat.JPEG.name)
                    ?: PhotoFormat.JPEG.name,
            )
        }.getOrDefault(PhotoFormat.JPEG),
        hdrAuto = prefs.getBoolean(KEY_HDR_AUTO, true),
        videoFps = prefs.getInt(KEY_VIDEO_FPS, 30),
        stabilization = prefs.getBoolean(KEY_STABILIZATION, false),
        captureSounds = prefs.getBoolean(KEY_CAPTURE_SOUNDS, true),
        gridStyle = runCatching {
            GridStyle.valueOf(
                prefs.getString(KEY_GRID_STYLE, GridStyle.OFF.name)
                    ?: GridStyle.OFF.name,
            )
        }.getOrDefault(GridStyle.OFF),
    )

    fun save(settings: CameraSettings) {
        prefs.edit()
            .putString(KEY_PHOTO_SIZE_BACK, settings.photoSizeBack)
            .putString(KEY_PHOTO_SIZE_ULTRA, settings.photoSizeUltra)
            .putString(KEY_PHOTO_SIZE_FRONT, settings.photoSizeFront)
            .putString(KEY_VIDEO_SIZE_BACK, settings.videoSizeBack)
            .putString(KEY_VIDEO_SIZE_ULTRA, settings.videoSizeUltra)
            .putString(KEY_VIDEO_SIZE_FRONT, settings.videoSizeFront)
            .putInt(KEY_PHOTO_QUALITY, settings.photoQuality)
            .putString(KEY_PHOTO_FORMAT, settings.photoFormat.name)
            .putBoolean(KEY_HDR_AUTO, settings.hdrAuto)
            .putInt(KEY_VIDEO_FPS, settings.videoFps)
            .putBoolean(KEY_STABILIZATION, settings.stabilization)
            .putBoolean(KEY_CAPTURE_SOUNDS, settings.captureSounds)
            .putString(KEY_GRID_STYLE, settings.gridStyle.name)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "minimalcam_settings"
        const val KEY_PHOTO_SIZE_BACK = "photo_size_back"
        const val KEY_PHOTO_SIZE_ULTRA = "photo_size_ultra"
        const val KEY_PHOTO_SIZE_FRONT = "photo_size_front"
        const val KEY_VIDEO_SIZE_BACK = "video_size_back"
        const val KEY_VIDEO_SIZE_ULTRA = "video_size_ultra"
        const val KEY_VIDEO_SIZE_FRONT = "video_size_front"
        const val KEY_PHOTO_RESOLUTION_BACK = "photo_resolution_back"
        const val KEY_PHOTO_RESOLUTION_ULTRA = "photo_resolution_ultra"
        const val KEY_PHOTO_RESOLUTION_FRONT = "photo_resolution_front"
        const val KEY_PHOTO_QUALITY = "photo_quality"
        const val KEY_PHOTO_FORMAT = "photo_format"
        const val KEY_HDR_AUTO = "hdr_auto"
        const val KEY_VIDEO_QUALITY = "video_quality"
        const val KEY_VIDEO_FPS = "video_fps"
        const val KEY_STABILIZATION = "stabilization"
        const val KEY_CAPTURE_SOUNDS = "capture_sounds"
        const val KEY_GRID_STYLE = "grid_style"
    }
}
