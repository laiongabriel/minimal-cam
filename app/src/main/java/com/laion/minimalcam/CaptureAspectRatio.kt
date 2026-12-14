package com.laion.minimalcam

enum class CaptureAspectRatio(
    val label: String,
    val use16x9: Boolean,
    val fillsScreen: Boolean,
) {
    SQUARE("1:1", false, false),
    STANDARD("3:4", false, false),
    WIDE("9:16", true, false),
    FULL("Full", false, true);

    val photoAspect: Float
        get() = when (this) {
            SQUARE -> 1f
            STANDARD -> 3f / 4f
            WIDE -> 9f / 16f
            FULL -> 1f
        }
}

fun usesBrightPreview(
    captureMode: CaptureMode,
    photoAspect: CaptureAspectRatio,
    videoAspect: CaptureAspectRatio,
): Boolean {
    val visibleAspect = when (captureMode) {
        CaptureMode.PHOTO -> photoAspect
        CaptureMode.VIDEO -> videoAspect
    }
    return visibleAspect.use16x9 || visibleAspect.fillsScreen
}
