package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CmTransferGridState
import com.example.model.CompareViewMode
import com.example.model.DrawingCompareState
import com.example.model.DrawingScaleMetrics
import com.example.model.ValueMapMode
import com.example.model.ValueMapState
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

private val CM_GRID_PRESETS = listOf(1f, 2f, 3f, 4f, 5f)

@Composable
fun ValueMapToolPanel(
    state: ValueMapState,
    onSelectMode: (ValueMapMode) -> Unit,
    onThresholdBiasChange: (Float) -> Unit,
    onClosePanel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("value_map_tool_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Contrast,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "خريطة الظل والنور (Value / Notan)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = onClosePanel,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("close_value_map_panel_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق اللوحة")
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(ValueMapMode.entries) { mode ->
                    FilterChip(
                        selected = state.mode == mode,
                        onClick = { onSelectMode(mode) },
                        label = { Text(mode.shortTitleAr) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("value_map_mode_${mode.name.lowercase()}")
                    )
                }
            }

            if (state.mode != ValueMapMode.OFF) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "حد الظل ${(state.thresholdBias * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = state.thresholdBias,
                        onValueChange = onThresholdBiasChange,
                        valueRange = -0.25f..0.25f,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("value_map_bias_slider")
                    )
                }
            }
        }
    }
}

@Composable
fun CmTransferGridToolPanel(
    state: CmTransferGridState,
    drawingScale: DrawingScaleMetrics,
    onToggleEnabled: () -> Unit,
    onSelectCellSizeCm: (Float) -> Unit,
    onToggleDiagonals: () -> Unit,
    onClosePanel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cols = ceil(drawingScale.widthCm / state.cellSizeCm).toInt().coerceAtLeast(1)
    val rows = ceil(drawingScale.heightCm / state.cellSizeCm).toInt().coerceAtLeast(1)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("cm_grid_tool_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GridOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "شبكة النقل بالـ سم (A1, B2...)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "%d عمود × %d صف • كل مربع = %.0f سم",
                                cols,
                                rows,
                                state.cellSizeCm
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = state.enabled,
                        onCheckedChange = { onToggleEnabled() },
                        modifier = Modifier.testTag("cm_grid_enable_switch")
                    )
                    IconButton(
                        onClick = onClosePanel,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("close_cm_grid_panel_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق اللوحة")
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(CM_GRID_PRESETS) { sizeCm ->
                    FilterChip(
                        selected = state.cellSizeCm == sizeCm,
                        onClick = { onSelectCellSizeCm(sizeCm) },
                        label = { Text("${sizeCm.roundToInt()} سم") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("cm_grid_size_${sizeCm.roundToInt()}")
                    )
                }
                item {
                    FilterChip(
                        selected = state.showDiagonals,
                        onClick = onToggleDiagonals,
                        label = { Text("أقطار المربعات") },
                        modifier = Modifier.testTag("cm_grid_diagonals_chip")
                    )
                }
            }
        }
    }
}

@Composable
fun DrawingCompareToolPanel(
    state: DrawingCompareState,
    hasCompareBitmap: Boolean,
    onPickDrawingPhoto: () -> Unit,
    onClearDrawingPhoto: () -> Unit,
    onSelectViewMode: (CompareViewMode) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onSplitFractionChange: (Float) -> Unit,
    onScaleChange: (Float) -> Unit,
    onRotationChange: (Float) -> Unit,
    onToggleMirror: () -> Unit,
    onResetAlignment: () -> Unit,
    onClosePanel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("drawing_compare_tool_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Compare,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "مقارنة رسمتك بالمرجع",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = onClosePanel,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("close_compare_panel_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق اللوحة")
                }
            }

            if (!hasCompareBitmap) {
                Text(
                    text = "اختر صورة رسمتك الورقية من المعرض لوضعها فوق المرجع ومطابقة العينين والفك بدقة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onPickDrawingPhoto,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pick_compare_drawing_button")
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("اختيار صورة رسمتك الورقية")
                }
            } else {
                // Mode chips + Quick actions
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(CompareViewMode.entries) { mode ->
                        FilterChip(
                            selected = state.viewMode == mode,
                            onClick = { onSelectViewMode(mode) },
                            label = { Text(mode.titleAr) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("compare_mode_${mode.name.lowercase()}")
                        )
                    }
                    item {
                        FilterChip(
                            selected = state.mirrorHorizontal,
                            onClick = onToggleMirror,
                            leadingIcon = { Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("قلب") },
                            modifier = Modifier.testTag("compare_mirror_chip")
                        )
                    }
                    item {
                        FilledTonalButton(
                            onClick = onResetAlignment,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("compare_reset_button")
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تصفير")
                        }
                    }
                    item {
                        FilledTonalButton(
                            onClick = onPickDrawingPhoto,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("compare_change_photo_button")
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تغيير")
                        }
                    }
                    item {
                        FilledTonalButton(
                            onClick = onClearDrawingPhoto,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("compare_clear_photo_button")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("إزالة")
                        }
                    }
                }

                // Blend opacity OR Split curtain slider
                if (state.viewMode == CompareViewMode.BLEND) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "الشفافية ${(state.opacity * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = state.opacity,
                            onValueChange = onOpacityChange,
                            valueRange = 0.08f..1f,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("compare_opacity_slider")
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "الستارة ${(state.splitFraction * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = state.splitFraction,
                            onValueChange = onSplitFractionChange,
                            valueRange = 0.05f..0.95f,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("compare_split_slider")
                        )
                    }
                }

                // Compact Scale & Rotation Sliders side-by-side
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = String.format(Locale.US, "الحجم %.2f×", state.scale),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = state.scale,
                            onValueChange = onScaleChange,
                            valueRange = 0.5f..1.8f,
                            modifier = Modifier.testTag("compare_scale_slider")
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = String.format(Locale.US, "تدوير %+.0f°", state.rotationDegrees),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = state.rotationDegrees,
                            onValueChange = onRotationChange,
                            valueRange = -25f..25f,
                            modifier = Modifier.testTag("compare_rotation_slider")
                        )
                    }
                }

                Text(
                    text = "اسحب بإصبعك فوق اللوحة لتحريك رسمتك ومطابقتها فوق المرجع.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
