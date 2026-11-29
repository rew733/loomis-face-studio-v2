package com.example.model

enum class ValueMapMode(
    val titleAr: String,
    val shortTitleAr: String
) {
    OFF("ملون أصلي", "ملون"),
    GRAYSCALE("أبيض وأسود", "رمادي"),
    NOTAN_2("نوتان (ظل ونور)", "2 قيم"),
    VALUES_3("3 قيم (ظل / وسط / نور)", "3 قيم"),
    VALUES_5("5 قيم كلاسيكية", "5 قيم")
}

data class ValueMapState(
    val mode: ValueMapMode = ValueMapMode.OFF,
    val thresholdBias: Float = 0f // -0.25f .. +0.25f
) {
    val isActive: Boolean get() = mode != ValueMapMode.OFF
}

data class PlumbLineState(
    val enabled: Boolean = false,
    val point: NormalizedPoint = NormalizedPoint(0.5f, 0.48f)
)

data class FreeRulerState(
    val enabled: Boolean = false,
    val pointA: NormalizedPoint = NormalizedPoint(0.32f, 0.45f),
    val pointB: NormalizedPoint = NormalizedPoint(0.68f, 0.45f)
)

data class CmTransferGridState(
    val enabled: Boolean = false,
    val cellSizeCm: Float = 2f,
    val showDiagonals: Boolean = false
)

enum class CompareViewMode(val titleAr: String) {
    BLEND("دمج شفاف"),
    SPLIT_CURTAIN("ستارة سحب")
}

data class DrawingCompareState(
    val enabled: Boolean = false,
    val viewMode: CompareViewMode = CompareViewMode.BLEND,
    val opacity: Float = 0.52f,
    val splitFraction: Float = 0.5f,
    val offsetX: Float = 0f, // normalized fraction of fitRect width (-0.5..0.5)
    val offsetY: Float = 0f, // normalized fraction of fitRect height (-0.5..0.5)
    val scale: Float = 1f, // 0.5..2.0
    val rotationDegrees: Float = 0f, // -25..25
    val mirrorHorizontal: Boolean = false
)

enum class ActiveToolPanel {
    NONE,
    VALUE_MAP,
    CM_GRID,
    COMPARE
}
