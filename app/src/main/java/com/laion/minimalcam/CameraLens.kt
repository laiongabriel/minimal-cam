package com.laion.minimalcam

enum class CameraLens {
    BACK,
    ULTRAWIDE,
    FRONT,
    ;

    val isFront: Boolean
        get() = this == FRONT
}
