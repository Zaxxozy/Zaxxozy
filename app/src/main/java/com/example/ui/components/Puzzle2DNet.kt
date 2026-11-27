package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.PuzzleGeometry
import com.example.model.PuzzleState
import com.example.model.PuzzleType
import com.example.model.StickerColor
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PlasticCore
import com.example.ui.theme.TextMuted
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun Puzzle2DNet(
    state: PuzzleState,
    onStickerTap: (faceIndex: Int, stickerIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    when (state.type) {
        PuzzleType.PYRAMINX -> Pyraminx2DNet(state, onStickerTap, modifier)
        PuzzleType.SKEWB, PuzzleType.IVY_CUBE, PuzzleType.DINO_CUBE ->
            DiagonalCube2DNet(state, onStickerTap, modifier)
        PuzzleType.MEGAMINX, PuzzleType.KILOMINX, PuzzleType.KILOMINX_VOID ->
            Dodecahedron2DNet(state, onStickerTap, modifier)
        else -> Cubic2DNet(state, onStickerTap, modifier)
    }
}

@Composable
private fun Cubic2DNet(
    state: PuzzleState,
    onStickerTap: (faceIndex: Int, stickerIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val type = state.type
    val nx = type.nx
    val ny = type.ny
    val nz = type.nz

    // Cross layout: total cols = nz + nx + nz + nx = 2*(nx + nz), total rows = nz + ny + nz
    val totalCols = 2 * (nx + nz)
    val totalRows = nz + ny + nz

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        val maxW = maxWidth
        val maxH = maxHeight.coerceAtMost(260.dp)
        val cellDp = minOf(
            (maxW - 20.dp) / totalCols,
            (maxH - 20.dp) / totalRows
        ).coerceIn(12.dp, 38.dp)

        val gap = 2.dp
        val faceGap = 5.dp

        @Composable
        fun FaceGrid(faceIdx: Int, rows: Int, cols: Int, label: String) {
            val faceColors = state.faces[faceIdx]
            Box(
                modifier = Modifier
                    .width(cellDp * cols)
                    .height(cellDp * rows)
                    .background(PlasticCore, RoundedCornerShape(4.dp))
                    .padding(1.5.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(gap)
                ) {
                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(gap)
                        ) {
                            for (c in 0 until cols) {
                                val sIdx = r * cols + c
                                val isVoidHole = type.isVoid && r == 1 && c == 1
                                val stickerCol = faceColors.getOrElse(sIdx) { StickerColor.EMPTY }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(
                                            if (isVoidHole) Color(0xFF0B0B0E) else stickerCol.color
                                        )
                                        .border(
                                            width = if (isVoidHole) 1.dp else 0.5.dp,
                                            color = if (isVoidHole) DarkBorder else Color.Black.copy(alpha = 0.3f),
                                            shape = RoundedCornerShape(3.dp)
                                        )
                                        .then(
                                            if (!isVoidHole) {
                                                Modifier.clickable { onStickerTap(faceIdx, sIdx) }
                                            } else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    // Show face letter in center of standard 3x3/5x5
                                    if (!isVoidHole && r == rows / 2 && c == cols / 2 && rows % 2 == 1 && cols % 2 == 1) {
                                        Text(
                                            text = label,
                                            fontSize = (cellDp.value * 0.42f).coerceIn(8f, 13f).sp,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = if (stickerCol == StickerColor.WHITE || stickerCol == StickerColor.YELLOW) {
                                                Color.Black.copy(alpha = 0.65f)
                                            } else {
                                                Color.White.copy(alpha = 0.85f)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(faceGap)
        ) {
            // Top Row: offset by L width (nz) -> U (nx x nz)
            Row(horizontalArrangement = Arrangement.spacedBy(faceGap)) {
                Box(modifier = Modifier.width(cellDp * nz))
                FaceGrid(faceIdx = 0, rows = nz, cols = nx, label = "U")
            }
            // Middle Row: L (nz x ny), F (nx x ny), R (nz x ny), B (nx x ny)
            Row(horizontalArrangement = Arrangement.spacedBy(faceGap)) {
                FaceGrid(faceIdx = 4, rows = ny, cols = nz, label = "L")
                FaceGrid(faceIdx = 2, rows = ny, cols = nx, label = "F")
                FaceGrid(faceIdx = 1, rows = ny, cols = nz, label = "R")
                FaceGrid(faceIdx = 5, rows = ny, cols = nx, label = "B")
            }
            // Bottom Row: offset by L width (nz) -> D (nx x nz)
            Row(horizontalArrangement = Arrangement.spacedBy(faceGap)) {
                Box(modifier = Modifier.width(cellDp * nz))
                FaceGrid(faceIdx = 3, rows = nz, cols = nx, label = "D")
            }
        }
    }
}

private data class HitPolygon(
    val faceIdx: Int,
    val stickerIdx: Int,
    val points: List<Offset>,
    val isVoid: Boolean = false
)

private fun pointInPolygon(pt: Offset, poly: List<Offset>): Boolean {
    var inside = false
    var j = poly.lastIndex
    for (i in poly.indices) {
        val pi = poly[i]
        val pj = poly[j]
        if ((pi.y > pt.y) != (pj.y > pt.y) &&
            pt.x < (pj.x - pi.x) * (pt.y - pi.y) / (pj.y - pi.y + 1e-6f) + pi.x
        ) {
            inside = !inside
        }
        j = i
    }
    return inside
}

@Composable
private fun Pyraminx2DNet(
    state: PuzzleState,
    onStickerTap: (faceIndex: Int, stickerIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var cachedPolys = remember { emptyList<HitPolygon>() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(230.dp)
            .pointerInput(state.type) {
                detectTapGestures { offset ->
                    val hit = cachedPolys.lastOrNull { !it.isVoid && pointInPolygon(offset, it.points) }
                    if (hit != null) {
                        onStickerTap(hit.faceIdx, hit.stickerIdx)
                    }
                }
            }
    ) {
        val polys = mutableListOf<HitPolygon>()
        val h = size.height * 0.44f
        val s = h * 2f / sqrt(3f)
        val cx = size.width * 0.5f
        val cy = size.height * 0.50f

        // 4 triangles:
        // 0: F (upright center), 1: L (inverted left), 2: R (inverted right), 3: D (inverted below F)
        val fTop = Offset(cx, cy - h)
        val fBL = Offset(cx - s / 2f, cy)
        val fBR = Offset(cx + s / 2f, cy)

        val lTop = Offset(cx - s, cy - h)
        val rTop = Offset(cx + s, cy - h)
        val dBot = Offset(cx, cy + h)

        val faceTris = listOf(
            Triple(fTop, fBL, fBR), // 0: F
            Triple(fTop, lTop, fBL), // 1: L
            Triple(fTop, fBR, rTop), // 2: R
            Triple(dBot, fBR, fBL)   // 3: D
        )

        faceTris.forEachIndexed { faceIdx, (a, b, c) ->
            fun pt(r: Int, k: Int): Offset {
                if (r == 0) return a
                val t = r / 3f
                val left = Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
                val right = Offset(a.x + (c.x - a.x) * t, a.y + (c.y - a.y) * t)
                val u = k.toFloat() / r
                return Offset(left.x + (right.x - left.x) * u, left.y + (right.y - left.y) * u)
            }
            var idx = 0
            for (row in 0 until 3) {
                for (col in 0 until (2 * row + 1)) {
                    val raw = if (col % 2 == 0) {
                        val k = col / 2
                        listOf(pt(row, k), pt(row + 1, k), pt(row + 1, k + 1))
                    } else {
                        val k = col / 2
                        listOf(pt(row, k), pt(row + 1, k + 1), pt(row, k + 1))
                    }
                    val cx0 = raw.sumOf { it.x.toDouble() }.toFloat() / 3f
                    val cy0 = raw.sumOf { it.y.toDouble() }.toFloat() / 3f
                    val inset = raw.map { Offset(cx0 + (it.x - cx0) * 0.84f, cy0 + (it.y - cy0) * 0.84f) }
                    polys.add(HitPolygon(faceIdx, idx++, inset))
                }
            }
        }
        cachedPolys = polys

        val path = Path()
        for (hp in polys) {
            val col = state.faces[hp.faceIdx].getOrElse(hp.stickerIdx) { StickerColor.EMPTY }.color
            path.reset()
            path.moveTo(hp.points[0].x, hp.points[0].y)
            path.lineTo(hp.points[1].x, hp.points[1].y)
            path.lineTo(hp.points[2].x, hp.points[2].y)
            path.close()
            drawPath(path, color = col, style = Fill)
            drawPath(path, color = PlasticCore, style = Stroke(width = 2.5f, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun DiagonalCube2DNet(
    state: PuzzleState,
    onStickerTap: (faceIndex: Int, stickerIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var cachedPolys = remember { emptyList<HitPolygon>() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(225.dp)
            .pointerInput(state.type) {
                detectTapGestures { offset ->
                    val hit = cachedPolys.lastOrNull { !it.isVoid && pointInPolygon(offset, it.points) }
                    if (hit != null) {
                        onStickerTap(hit.faceIdx, hit.stickerIdx)
                    }
                }
            }
    ) {
        val polys = mutableListOf<HitPolygon>()
        val faceSize = min(size.width / 4.35f, size.height / 3.25f)
        val gap = 6f
        val netWidth = faceSize * 4 + gap * 3
        val netHeight = faceSize * 3 + gap * 2
        val ox = (size.width - netWidth) * 0.5f
        val oy = (size.height - netHeight) * 0.5f

        val faceGridPos = mapOf(
            0 to (1 to 0), // U
            4 to (0 to 1), // L
            2 to (1 to 1), // F
            1 to (2 to 1), // R
            5 to (3 to 1), // B
            3 to (1 to 2)  // D
        )

        faceGridPos.forEach { (faceIdx, gp) ->
            val left = ox + gp.first * (faceSize + gap)
            val top = oy + gp.second * (faceSize + gap)
            fun p(u: Float, v: Float) = Offset(
                left + (u + 1f) * 0.5f * faceSize,
                top + (1f - v) * 0.5f * faceSize
            )

            val rawPolys: List<List<Offset>> = when (state.type) {
                PuzzleType.SKEWB -> listOf(
                    listOf(p(0f, 1f), p(-1f, 0f), p(0f, -1f), p(1f, 0f)),
                    listOf(p(-1f, 1f), p(-1f, 0f), p(0f, 1f)),
                    listOf(p(1f, 1f), p(0f, 1f), p(1f, 0f)),
                    listOf(p(1f, -1f), p(1f, 0f), p(0f, -1f)),
                    listOf(p(-1f, -1f), p(0f, -1f), p(-1f, 0f))
                )
                PuzzleType.IVY_CUBE -> {
                    val tlActive = faceIdx in listOf(0, 1, 2) // visually matches corner orientation
                    if (tlActive) {
                        listOf(
                            listOf(p(-1f, -1f), p(0.15f, -1f), p(1f, -0.15f), p(1f, 1f), p(-0.15f, 1f), p(-1f, 0.15f)),
                            listOf(p(-1f, 1f), p(-1f, 0.15f), p(-0.15f, 1f)),
                            listOf(p(1f, -1f), p(0.15f, -1f), p(1f, -0.15f))
                        )
                    } else {
                        listOf(
                            listOf(p(-1f, 1f), p(-1f, -0.15f), p(-0.15f, -1f), p(1f, -1f), p(1f, 0.15f), p(0.15f, 1f)),
                            listOf(p(1f, 1f), p(0.15f, 1f), p(1f, 0.15f)),
                            listOf(p(-1f, -1f), p(-1f, -0.15f), p(-0.15f, -1f))
                        )
                    }
                }
                else -> {
                    // Dino Cube
                    val o = p(0f, 0f)
                    listOf(
                        listOf(o, p(1f, 1f), p(-1f, 1f)),
                        listOf(o, p(1f, -1f), p(1f, 1f)),
                        listOf(o, p(-1f, -1f), p(1f, -1f)),
                        listOf(o, p(-1f, 1f), p(-1f, -1f))
                    )
                }
            }

            rawPolys.forEachIndexed { sIdx, pts ->
                val cx0 = pts.sumOf { it.x.toDouble() }.toFloat() / pts.size
                val cy0 = pts.sumOf { it.y.toDouble() }.toFloat() / pts.size
                val inset = pts.map { Offset(cx0 + (it.x - cx0) * 0.88f, cy0 + (it.y - cy0) * 0.88f) }
                polys.add(HitPolygon(faceIdx, sIdx, inset))
            }
        }
        cachedPolys = polys

        val path = Path()
        for (hp in polys) {
            val col = state.faces[hp.faceIdx].getOrElse(hp.stickerIdx) { StickerColor.EMPTY }.color
            path.reset()
            path.moveTo(hp.points[0].x, hp.points[0].y)
            for (k in 1 until hp.points.size) path.lineTo(hp.points[k].x, hp.points[k].y)
            path.close()
            drawPath(path, color = col, style = Fill)
            drawPath(path, color = PlasticCore, style = Stroke(width = 2.2f, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun Dodecahedron2DNet(
    state: PuzzleState,
    onStickerTap: (faceIndex: Int, stickerIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var cachedPolys = remember { emptyList<HitPolygon>() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(230.dp)
            .pointerInput(state.type) {
                detectTapGestures { offset ->
                    val hit = cachedPolys.lastOrNull { !it.isVoid && pointInPolygon(offset, it.points) }
                    if (hit != null) {
                        onStickerTap(hit.faceIdx, hit.stickerIdx)
                    }
                }
            }
    ) {
        val polys = mutableListOf<HitPolygon>()
        val rp = min(size.width / 7.2f, size.height / 3.4f)
        val inr = rp * cos(PI / 5.0).toFloat()

        // Two flower clusters: Left = U (0) + faces 1..5; Right = D (11) + faces 6..10
        val leftCenter = Offset(size.width * 0.27f, size.height * 0.5f)
        val rightCenter = Offset(size.width * 0.73f, size.height * 0.5f)

        fun addPentagonFace(faceIdx: Int, center: Offset, rotOffset: Float) {
            val outer = (0 until 5).map { i ->
                val a = rotOffset + i * (2f * PI.toFloat() / 5f)
                Offset(center.x + cos(a) * rp, center.y + sin(a) * rp)
            }
            val midOuter = (0 until 5).map { i ->
                Offset((outer[i].x + outer[(i + 1) % 5].x) * 0.5f, (outer[i].y + outer[(i + 1) % 5].y) * 0.5f)
            }
            val isKilominx = state.type != PuzzleType.MEGAMINX
            val isVoid = state.type.isVoid
            if (isKilominx) {
                val inner = outer.map { Offset(center.x + (it.x - center.x) * 0.36f, center.y + (it.y - center.y) * 0.36f) }
                val innerMids = midOuter.map { Offset(center.x + (it.x - center.x) * 0.36f, center.y + (it.y - center.y) * 0.36f) }
                polys.add(HitPolygon(faceIdx, 0, inner, isVoid = isVoid))
                for (i in 0 until 5) {
                    val prev = (i + 4) % 5
                    val raw = listOf(inner[i], innerMids[i], midOuter[i], outer[i], midOuter[prev], innerMids[prev])
                    val cx0 = raw.sumOf { it.x.toDouble() }.toFloat() / raw.size
                    val cy0 = raw.sumOf { it.y.toDouble() }.toFloat() / raw.size
                    val inset = raw.map { Offset(cx0 + (it.x - cx0) * 0.86f, cy0 + (it.y - cy0) * 0.86f) }
                    polys.add(HitPolygon(faceIdx, i + 1, inset))
                }
            } else {
                val inner = outer.map { Offset(center.x + (it.x - center.x) * 0.42f, center.y + (it.y - center.y) * 0.42f) }
                val c0 = (0 until 5).map { i ->
                    Offset(
                        outer[i].x + (outer[(i + 1) % 5].x - outer[i].x) * 0.30f,
                        outer[i].y + (outer[(i + 1) % 5].y - outer[i].y) * 0.30f
                    )
                }
                val c1 = (0 until 5).map { i ->
                    Offset(
                        outer[i].x + (outer[(i + 4) % 5].x - outer[i].x) * 0.30f,
                        outer[i].y + (outer[(i + 4) % 5].y - outer[i].y) * 0.30f
                    )
                }
                polys.add(HitPolygon(faceIdx, 0, inner))
                for (i in 0 until 5) {
                    val raw = listOf(inner[i], c0[i], outer[i], c1[i])
                    val cx0 = raw.sumOf { it.x.toDouble() }.toFloat() / 4f
                    val cy0 = raw.sumOf { it.y.toDouble() }.toFloat() / 4f
                    polys.add(
                        HitPolygon(faceIdx, i + 1, raw.map { Offset(cx0 + (it.x - cx0) * 0.86f, cy0 + (it.y - cy0) * 0.86f) })
                    )
                }
                for (i in 0 until 5) {
                    val next = (i + 1) % 5
                    val raw = listOf(inner[i], inner[next], c1[next], c0[i])
                    val cx0 = raw.sumOf { it.x.toDouble() }.toFloat() / 4f
                    val cy0 = raw.sumOf { it.y.toDouble() }.toFloat() / 4f
                    polys.add(
                        HitPolygon(faceIdx, i + 6, raw.map { Offset(cx0 + (it.x - cx0) * 0.86f, cy0 + (it.y - cy0) * 0.86f) })
                    )
                }
            }
        }

        val baseRot = -(PI / 2.0).toFloat()
        addPentagonFace(0, leftCenter, baseRot)
        for (i in 0 until 5) {
            val edgeAngle = baseRot + (PI / 5.0).toFloat() + i * (2f * PI.toFloat() / 5f)
            val dist = inr * 2.05f
            val nc = Offset(leftCenter.x + cos(edgeAngle) * dist, leftCenter.y + sin(edgeAngle) * dist)
            addPentagonFace(i + 1, nc, edgeAngle + PI.toFloat() - (PI / 5.0).toFloat())
        }

        addPentagonFace(11, rightCenter, baseRot)
        for (i in 0 until 5) {
            val edgeAngle = baseRot + (PI / 5.0).toFloat() + i * (2f * PI.toFloat() / 5f)
            val dist = inr * 2.05f
            val nc = Offset(rightCenter.x + cos(edgeAngle) * dist, rightCenter.y + sin(edgeAngle) * dist)
            addPentagonFace(i + 6, nc, edgeAngle + PI.toFloat() - (PI / 5.0).toFloat())
        }

        cachedPolys = polys
        val path = Path()
        for (hp in polys) {
            val col = if (hp.isVoid) Color(0xFF0A0A0D) else {
                state.faces[hp.faceIdx].getOrElse(hp.stickerIdx) { StickerColor.EMPTY }.color
            }
            path.reset()
            path.moveTo(hp.points[0].x, hp.points[0].y)
            for (k in 1 until hp.points.size) path.lineTo(hp.points[k].x, hp.points[k].y)
            path.close()
            drawPath(path, color = col, style = Fill)
            drawPath(
                path,
                color = if (hp.isVoid) DarkBorder else PlasticCore,
                style = Stroke(width = 1.6f, join = StrokeJoin.Round)
            )
        }
    }
}
