package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.PuzzleGeometry
import com.example.model.StickerColor
import com.example.ui.components.Puzzle2DNet
import com.example.ui.components.Puzzle3DCanvas
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.PuzzleUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PuzzleInputScreen(
    uiState: PuzzleUiState,
    onBack: () -> Unit,
    onSelectColor: (StickerColor) -> Unit,
    onStickerTap: (faceIndex: Int, stickerIndex: Int) -> Unit,
    onScramble: () -> Unit,
    onReset: () -> Unit,
    onClear: () -> Unit,
    onOpenCamera: () -> Unit,
    onSolve: () -> Unit
) {
    var yaw by remember { mutableFloatStateOf(-34f) }
    var pitch by remember { mutableFloatStateOf(25f) }

    val type = uiState.selectedType
    val palette = type.paletteColors
    val slots = remember(type) { PuzzleGeometry.getSlots(type) }
    val expectedCounts = remember(type) {
        val solved = com.example.engine.PuzzleEngine.solvedState(type)
        val map = mutableMapOf<StickerColor, Int>()
        for (face in solved.faces) {
            for (c in face) {
                if (c != StickerColor.EMPTY) {
                    map[c] = (map[c] ?: 0) + 1
                }
            }
        }
        map
    }
    val colorCounts = remember(uiState.puzzleState) {
        val map = mutableMapOf<StickerColor, Int>()
        val flat = uiState.puzzleState.faces.flatten()
        for (i in flat.indices) {
            if (!slots[i].isVoidHole) {
                val c = flat[i]
                map[c] = (map[c] ?: 0) + 1
            }
        }
        map
    }

    Scaffold(
        containerColor = DarkBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "${type.displayName} • ${type.subtitleTh}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "หมุนโมเดล 3D ได้ 360° • แตะแผ่นคลี่เพื่อลงสี",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("input_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "ย้อนกลับ",
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenCamera,
                        modifier = Modifier.testTag("open_camera_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "สแกนสีด้วยกล้อง",
                            tint = NeonCyan
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkSurface)
            )
        },
        bottomBar = {
            Surface(
                color = DarkSurface,
                border = BorderStroke(1.dp, DarkBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Quick utility row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onScramble,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("scramble_button"),
                            border = BorderStroke(1.dp, DarkBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp), tint = NeonCyan)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("สุ่มสลับ", fontSize = 12.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onReset,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("reset_button"),
                            border = BorderStroke(1.dp, DarkBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("รีเซ็ต", fontSize = 12.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onClear,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("clear_button"),
                            border = BorderStroke(1.dp, DarkBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ล้างสี", fontSize = 12.sp, maxLines = 1)
                        }
                    }

                    // Solve CTA Button
                    Button(
                        onClick = onSolve,
                        enabled = uiState.validation.isValid && !uiState.isSolving && !uiState.puzzleState.isSolved(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("solve_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan,
                            contentColor = DarkBackground,
                            disabledContainerColor = DarkSurfaceElevated,
                            disabledContentColor = TextSecondary
                        )
                    ) {
                        if (uiState.isSolving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = DarkBackground,
                                strokeWidth = 2.5.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("กำลังคำนวณวิธีแก้...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (uiState.puzzleState.isSolved()) "ลูกบาศก์เรียงเสร็จแล้ว (กดสุ่มสลับหรือลงสี)"
                                else "คำนวณวิธีแก้ (Solve)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Interactive 3D Cube Viewport
            Surface(
                color = DarkSurface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, DarkBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Puzzle3DCanvas(
                        state = uiState.puzzleState,
                        yawDeg = yaw,
                        pitchDeg = pitch,
                        onRotate = { dy, dp ->
                            yaw += dy
                            pitch = (pitch - dp).coerceIn(-80f, 80f)
                        },
                        zoomFactor = 1.05f
                    )
                    Surface(
                        color = DarkSurfaceElevated.copy(alpha = 0.85f),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .clickable {
                                yaw = -34f
                                pitch = 25f
                            }
                    ) {
                        Text(
                            text = "รีเซ็ตมุมมอง 3D",
                            fontSize = 11.sp,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Validation Status Banner
            val bannerColor = when {
                uiState.solveError != null -> CrimsonError
                uiState.validation.isValid -> EmeraldSuccess
                else -> CrimsonError
            }
            val bannerText = uiState.solveError ?: uiState.validation.messageTh
            Surface(
                color = bannerColor.copy(alpha = 0.13f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("validation_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (uiState.validation.isValid && uiState.solveError == null)
                            Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = bannerColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = bannerText,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Color Palette Swatches with sticker count indicator
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "เลือกสีแล้วแตะลงบนแผ่นคลี่ 2D",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(palette) { color ->
                        val selected = uiState.selectedColor == color
                        val count = colorCounts[color] ?: 0
                        val expected = expectedCounts[color] ?: 0
                        val countOk = count == expected
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) DarkSurfaceElevated else Color.Transparent)
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) NeonCyan else DarkBorder,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onSelectColor(color) }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                .testTag("palette_color_${color.name}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(color.color)
                                    .border(1.dp, Color.Black.copy(alpha = 0.4f), CircleShape)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$count/$expected",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = if (countOk) EmeraldSuccess else TextSecondary
                            )
                        }
                    }
                }
            }

            // Interactive 2D Unfolded Net
            Surface(
                color = DarkSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, DarkBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Puzzle2DNet(
                        state = uiState.puzzleState,
                        onStickerTap = onStickerTap
                    )
                }
            }

            if (uiState.scrambleMoves.isNotEmpty()) {
                Surface(
                    color = DarkSurfaceElevated,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Scramble ที่สุ่ม (${uiState.scrambleMoves.size} ขั้น)",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = uiState.scrambleMoves.joinToString(" "),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            color = NeonCyan
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
