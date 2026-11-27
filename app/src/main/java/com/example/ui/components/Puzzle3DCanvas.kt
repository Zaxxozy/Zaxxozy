package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import com.example.engine.PuzzleEngine
import com.example.engine.PuzzleGeometry
import com.example.engine.Vec3
import com.example.model.PuzzleState
import com.example.model.PuzzleType
import com.example.model.StickerColor
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasticCore
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin

private data class ProjectedPoly(
    val points: List<Offset>,
    val fillColor: Color,
    val strokeColor: Color?,
    val strokeWidth: Float,
    val avgZ: Float
)

@Composable
fun Puzzle3DCanvas(
    state: PuzzleState,
    yawDeg: Float,
    pitchDeg: Float,
    modifier: Modifier = Modifier,
    onRotate: ((deltaYaw: Float, deltaPitch: Float) -> Unit)? = null,
    activeMove: String? = null,
    moveProgress: Float = 0f,
    showDirectionArrow: Boolean = true,
    zoomFactor: Float = 1.0f
) {
    val gestureModifier = if (onRotate != null) {
        modifier.pointerInput(Unit) {
            detectDragGestures { change, dragAmount ->
                change.consume()
                onRotate(dragAmount.x * 0.42f, dragAmount.y * 0.42f)
            }
        }
    } else {
        modifier
    }

    Canvas(modifier = gestureModifier.fillMaxSize()) {
        val slots = PuzzleGeometry.getSlots(state.type)
        val flatColors = state.faces.flatten()
        val tf = activeMove?.let { PuzzleEngine.getMoveTransform(state.type, it) }

        val yawRad = (yawDeg * PI / 180.0).toFloat()
        val pitchRad = (pitchDeg * PI / 180.0).toFloat()

        fun toView(v: Vec3): Vec3 {
            // Rotate around Y (yaw) then X (pitch)
            val cosY = cos(yawRad)
            val sinY = sin(yawRad)
            val x1 = v.x * cosY + v.z * sinY
            val z1 = -v.x * sinY + v.z * cosY
            val y1 = v.y

            val cosP = cos(pitchRad)
            val sinP = sin(pitchRad)
            val y2 = y1 * cosP - z1 * sinP
            val z2 = y1 * sinP + z1 * cosP
            return Vec3(x1, y2, z2)
        }

        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val camDist = 4.6f
        val baseScale = min(size.width, size.height) * 0.30f * zoomFactor * camDist

        fun project(viewPt: Vec3): Offset {
            val denom = (camDist - viewPt.z).coerceAtLeast(0.5f)
            val f = baseScale / denom
            return Offset(cx + viewPt.x * f, cy - viewPt.y * f)
        }

        // Draw subtle ambient glow behind puzzle
        drawCircle(
            color = NeonCyan.copy(alpha = 0.05f),
            radius = min(size.width, size.height) * 0.42f,
            center = Offset(cx, cy)
        )

        val polys = ArrayList<ProjectedPoly>(slots.size * 2)
        val lightDir = Vec3(0.35f, 0.72f, 0.60f).normalized()
        val isVoid = state.type.isVoid

        // Add inner dark core for non-void puzzles to block gaps during layer rotation
        if (!isVoid) {
            drawCircle(
                color = PlasticCore,
                radius = min(size.width, size.height) * 0.24f * zoomFactor,
                center = Offset(cx, cy)
            )
        }

        for (i in slots.indices) {
            val slot = slots[i]
            val colorEnum = flatColors.getOrElse(i) { StickerColor.EMPTY }
            val animateThis = tf != null && moveProgress > 0.001f && tf.predicate(slot)
            val angle = if (animateThis) tf!!.angleRad * moveProgress else 0f

            fun transformVec(v: Vec3): Vec3 {
                val moved = if (animateThis) v.rotateAround(tf!!.axis, angle) else v
                return toView(moved)
            }

            val viewNormal = transformVec(slot.normal).normalized()
            // Backface culling (allow slight visibility on void puzzles so hollow depth shows)
            if (viewNormal.z < (if (isVoid) -0.18f else -0.08f)) continue

            val lightDot = viewNormal.dot(lightDir).coerceIn(-0.4f, 1.0f)
            val shade = (0.76f + 0.24f * lightDot).coerceIn(0.58f, 1.04f)

            if (slot.isVoidHole) {
                // Draw dark hollow rim
                val bezelView = slot.bezelVertices.map { transformVec(it) }
                val avgZ = bezelView.sumOf { it.z.toDouble() }.toFloat() / bezelView.size
                polys.add(
                    ProjectedPoly(
                        points = bezelView.map { project(it) },
                        fillColor = Color(0xFF0A0A0D).copy(alpha = 0.72f),
                        strokeColor = Color(0xFF2E2E38),
                        strokeWidth = 1.5f,
                        avgZ = avgZ - 0.02f
                    )
                )
                continue
            }

            // Plastic bezel
            val bezelView = slot.bezelVertices.map { transformVec(it) }
            val bezelZ = bezelView.sumOf { it.z.toDouble() }.toFloat() / bezelView.size
            polys.add(
                ProjectedPoly(
                    points = bezelView.map { project(it) },
                    fillColor = PlasticCore,
                    strokeColor = Color(0xFF09090B),
                    strokeWidth = 1.1f,
                    avgZ = bezelZ - 0.004f
                )
            )

            // Colored sticker
            val stickerView = slot.vertices.map { transformVec(it) }
            val stickerZ = stickerView.sumOf { it.z.toDouble() }.toFloat() / stickerView.size
            val baseColor = colorEnum.color
            val shadedColor = Color(
                red = (baseColor.red * shade).coerceIn(0f, 1f),
                green = (baseColor.green * shade).coerceIn(0f, 1f),
                blue = (baseColor.blue * shade).coerceIn(0f, 1f),
                alpha = 1f
            )
            polys.add(
                ProjectedPoly(
                    points = stickerView.map { project(it) },
                    fillColor = shadedColor,
                    strokeColor = if (colorEnum == StickerColor.EMPTY) Color(0xFF3E3E48) else null,
                    strokeWidth = 1.2f,
                    avgZ = stickerZ + 0.004f
                )
            )
        }

        // Painter's algorithm: draw back-to-front (smaller Z is further away)
        polys.sortBy { it.avgZ }
        val path = Path()
        for (poly in polys) {
            if (poly.points.size < 3) continue
            path.reset()
            path.moveTo(poly.points[0].x, poly.points[0].y)
            for (k in 1 until poly.points.size) {
                path.lineTo(poly.points[k].x, poly.points[k].y)
            }
            path.close()
            drawPath(path = path, color = poly.fillColor, style = Fill)
            if (poly.strokeColor != null) {
                drawPath(
                    path = path,
                    color = poly.strokeColor,
                    style = Stroke(width = poly.strokeWidth, join = StrokeJoin.Round)
                )
            }
        }

        // Draw 3D curved directional arrow on active rotating face
        if (showDirectionArrow && tf != null) {
            draw3DDirectionArrow(
                axis = tf.axis,
                angleRad = tf.angleRad,
                toView = ::toView,
                project = ::project,
                isDouble = abs(tf.angleRad) > 2.5f && state.type.isCubicGrid
            )
        }
    }
}

private fun DrawScope.draw3DDirectionArrow(
    axis: Vec3,
    angleRad: Float,
    toView: (Vec3) -> Vec3,
    project: (Vec3) -> Offset,
    isDouble: Boolean
) {
    val n = axis.normalized()
    val viewN = toView(n)
    val ref = if (abs(n.y) < 0.9f) Vec3(0f, 1f, 0f) else Vec3(1f, 0f, 0f)
    val u = ref.cross(n).normalized()
    val v = n.cross(u).normalized()

    // Pick starting angle facing slightly towards viewer
    val sweepDir = sign(angleRad)
    val startTheta = -0.35f * PI.toFloat() * sweepDir
    val arcSpan = if (isDouble) 1.15f * PI.toFloat() else 0.78f * PI.toFloat()
    val radius = if (viewN.z >= -0.2f) 0.50f else 1.24f
    val lift = if (viewN.z >= -0.2f) 1.14f else 0.15f

    val steps = 16
    val arcPts = (0..steps).map { s ->
        val t = startTheta + sweepDir * arcSpan * (s.toFloat() / steps)
        val pt3 = n * lift + (u * cos(t) + v * sin(t)) * radius
        project(toView(pt3))
    }

    val arcPath = Path().apply {
        moveTo(arcPts[0].x, arcPts[0].y)
        for (i in 1 until arcPts.size) {
            lineTo(arcPts[i].x, arcPts[i].y)
        }
    }

    // Glow + sharp foreground stroke
    drawPath(
        path = arcPath,
        color = Color.Black.copy(alpha = 0.55f),
        style = Stroke(width = 12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = arcPath,
        color = NeonCyan,
        style = Stroke(width = 6.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Arrowhead at end
    val tip = arcPts.last()
    val prev = arcPts[arcPts.size - 2]
    val dir = tip - prev
    val len = kotlin.math.sqrt(dir.x * dir.x + dir.y * dir.y).coerceAtLeast(1f)
    val ux = dir.x / len
    val uy = dir.y / len
    val px = -uy
    val py = ux
    val headLen = 20f
    val headWidth = 11f
    val arrowHead = Path().apply {
        moveTo(tip.x + ux * 6f, tip.y + uy * 6f)
        lineTo(tip.x - ux * headLen + px * headWidth, tip.y - uy * headLen + py * headWidth)
        lineTo(tip.x - ux * headLen - px * headWidth, tip.y - uy * headLen - py * headWidth)
        close()
    }
    drawPath(arrowHead, color = Color.Black.copy(alpha = 0.5f), style = Stroke(width = 4f, join = StrokeJoin.Round))
    drawPath(arrowHead, color = NeonCyan, style = Fill)
}
