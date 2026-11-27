package com.example.engine

import com.example.model.PuzzleType
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    operator fun div(s: Float) = Vec3(x / s, y / s, z / s)
    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z
    fun cross(o: Vec3) = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x
    )
    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-6f) this / len else Vec3(0f, 1f, 0f)
    }

    fun rotateAround(axis: Vec3, angleRad: Float): Vec3 {
        val k = axis.normalized()
        val cosA = cos(angleRad)
        val sinA = sin(angleRad)
        val kCrossV = k.cross(this)
        val kDotV = k.dot(this)
        return this * cosA + kCrossV * sinA + k * (kDotV * (1f - cosA))
    }

    fun distSq(o: Vec3): Float {
        val dx = x - o.x
        val dy = y - o.y
        val dz = z - o.z
        return dx * dx + dy * dy + dz * dz
    }
}

data class StickerSlot(
    val faceIndex: Int,
    val stickerIndex: Int,
    val vertices: List<Vec3>,
    val bezelVertices: List<Vec3>,
    val center: Vec3,
    val normal: Vec3,
    val isVoidHole: Boolean = false
)

data class MoveTransform(
    val axis: Vec3,
    val angleRad: Float,
    val predicate: (StickerSlot) -> Boolean
)

object PuzzleGeometry {
    private val cache = mutableMapOf<PuzzleType, List<StickerSlot>>()

    fun getSlots(type: PuzzleType): List<StickerSlot> {
        return cache.getOrPut(type) { buildSlots(type) }
    }

    val dodecahedronNormals: List<Vec3> by lazy { buildDodecahedronNormals() }

    private fun buildDodecahedronNormals(): List<Vec3> {
        val phi = ((1.0 + sqrt(5.0)) / 2.0).toFloat()
        // Raw icosahedron directions; rotate around X so (0, 1, phi) aligns to (0, 1, 0)
        val raw = listOf(
            Vec3(0f, 1f, phi),    // 0: U
            Vec3(0f, -1f, phi),   // 1: F
            Vec3(phi, 0f, 1f),    // 2: R
            Vec3(1f, phi, 0f),    // 3: BR
            Vec3(-1f, phi, 0f),   // 4: BL
            Vec3(-phi, 0f, 1f),   // 5: L
            Vec3(1f, -phi, 0f),   // 6: DR
            Vec3(phi, 0f, -1f),   // 7: DBR
            Vec3(0f, 1f, -phi),   // 8: DB
            Vec3(-phi, 0f, -1f),  // 9: DBL
            Vec3(-1f, -phi, 0f),  // 10: DL
            Vec3(0f, -1f, -phi)   // 11: D
        ).map { it.normalized() }

        val targetAngle = -atan2(raw[0].z, raw[0].y)
        val rotated = raw.map { it.rotateAround(Vec3(1f, 0f, 0f), targetAngle).normalized() }
        // Order: 0 = U (y ~ 1), 11 = D (y ~ -1), 1..5 upper ring sorted clockwise from +Z, 6..10 lower ring
        val up = rotated.maxBy { it.y }
        val down = rotated.minBy { it.y }
        val others = rotated.filter { it !== up && it !== down }
        val upperRing = others.filter { it.y > 0f }.sortedBy {
            // Front (+Z) first, then right (+X), back-right, back-left, left (-X)
            val ang = atan2(it.x, it.z)
            if (ang < -0.1f) ang + (2f * PI.toFloat()) else ang
        }
        val lowerRing = others.filter { it.y < 0f }.sortedBy {
            val ang = atan2(it.x, it.z)
            if (ang < -0.1f) ang + (2f * PI.toFloat()) else ang
        }
        return listOf(up) + upperRing + lowerRing + listOf(down)
    }

    private fun buildSlots(type: PuzzleType): List<StickerSlot> {
        return when (type) {
            PuzzleType.PYRAMINX -> buildPyraminxSlots()
            PuzzleType.SKEWB -> buildSkewbSlots()
            PuzzleType.IVY_CUBE -> buildIvySlots()
            PuzzleType.DINO_CUBE -> buildDinoSlots()
            PuzzleType.MEGAMINX -> buildMegaminxSlots(isKilominx = false, isVoid = false)
            PuzzleType.KILOMINX -> buildMegaminxSlots(isKilominx = true, isVoid = false)
            PuzzleType.KILOMINX_VOID -> buildMegaminxSlots(isKilominx = true, isVoid = true)
            else -> buildCubicSlots(type)
        }
    }

    private fun insetQuad(v0: Vec3, v1: Vec3, v2: Vec3, v3: Vec3, factor: Float): List<Vec3> {
        val c = (v0 + v1 + v2 + v3) * 0.25f
        return listOf(
            c + (v0 - c) * factor,
            c + (v1 - c) * factor,
            c + (v2 - c) * factor,
            c + (v3 - c) * factor
        )
    }

    private fun insetPoly(verts: List<Vec3>, factor: Float): List<Vec3> {
        val c = verts.fold(Vec3(0f, 0f, 0f)) { acc, v -> acc + v } / verts.size.toFloat()
        return verts.map { c + (it - c) * factor }
    }

    private fun buildCubicSlots(type: PuzzleType): List<StickerSlot> {
        val nx = type.nx
        val ny = type.ny
        val nz = type.nz
        val maxDim = maxOf(nx, ny, nz).toFloat()
        val hx = nx / maxDim
        val hy = ny / maxDim
        val hz = nz / maxDim

        data class FaceSpec(
            val normal: Vec3,
            val origin: Vec3,
            val right: Vec3,
            val down: Vec3,
            val cols: Int,
            val rows: Int
        )

        val faces = listOf(
            // 0: U (+Y)
            FaceSpec(Vec3(0f, 1f, 0f), Vec3(-hx, hy, -hz), Vec3(2 * hx / nx, 0f, 0f), Vec3(0f, 0f, 2 * hz / nz), nx, nz),
            // 1: R (+X)
            FaceSpec(Vec3(1f, 0f, 0f), Vec3(hx, hy, hz), Vec3(0f, 0f, -2 * hz / nz), Vec3(0f, -2 * hy / ny, 0f), nz, ny),
            // 2: F (+Z)
            FaceSpec(Vec3(0f, 0f, 1f), Vec3(-hx, hy, hz), Vec3(2 * hx / nx, 0f, 0f), Vec3(0f, -2 * hy / ny, 0f), nx, ny),
            // 3: D (-Y)
            FaceSpec(Vec3(0f, -1f, 0f), Vec3(-hx, -hy, hz), Vec3(2 * hx / nx, 0f, 0f), Vec3(0f, 0f, -2 * hz / nz), nx, nz),
            // 4: L (-X)
            FaceSpec(Vec3(-1f, 0f, 0f), Vec3(-hx, hy, -hz), Vec3(0f, 0f, 2 * hz / nz), Vec3(0f, -2 * hy / ny, 0f), nz, ny),
            // 5: B (-Z)
            FaceSpec(Vec3(0f, 0f, -1f), Vec3(hx, hy, -hz), Vec3(-2 * hx / nx, 0f, 0f), Vec3(0f, -2 * hy / ny, 0f), nx, ny)
        )

        val result = mutableListOf<StickerSlot>()
        faces.forEachIndexed { faceIdx, spec ->
            var idx = 0
            for (r in 0 until spec.rows) {
                for (c in 0 until spec.cols) {
                    val p0 = spec.origin + spec.right * c.toFloat() + spec.down * r.toFloat()
                    val p1 = p0 + spec.right
                    val p2 = p1 + spec.down
                    val p3 = p0 + spec.down
                    val bezel = listOf(p0, p1, p2, p3)
                    val stickerVerts = insetQuad(p0, p1, p2, p3, 0.84f).map { it + spec.normal * 0.008f }
                    val center = (p0 + p1 + p2 + p3) * 0.25f
                    val isVoid = type.isVoid && r == 1 && c == 1
                    result.add(
                        StickerSlot(
                            faceIndex = faceIdx,
                            stickerIndex = idx++,
                            vertices = stickerVerts,
                            bezelVertices = bezel,
                            center = center,
                            normal = spec.normal,
                            isVoidHole = isVoid
                        )
                    )
                }
            }
        }
        return result
    }

    val pyraminxVertices = listOf(
        Vec3(0f, 1.15f, 0f),               // 0: U (Top)
        Vec3(-0.939f, -0.383f, 0.542f),    // 1: L (Front-Left)
        Vec3(0.939f, -0.383f, 0.542f),     // 2: R (Front-Right)
        Vec3(0f, -0.383f, -1.084f)         // 3: B (Back)
    )

    private fun buildPyraminxSlots(): List<StickerSlot> {
        val v = pyraminxVertices
        // Faces: 0=F(0,1,2), 1=L(0,3,1), 2=R(0,2,3), 3=D(1,3,2)
        val faceTriples = listOf(
            Triple(v[0], v[1], v[2]),
            Triple(v[0], v[3], v[1]),
            Triple(v[0], v[2], v[3]),
            Triple(v[1], v[3], v[2])
        )
        val result = mutableListOf<StickerSlot>()
        faceTriples.forEachIndexed { faceIdx, (a, b, c) ->
            val normal = (b - a).cross(c - a).normalized()
            var stickerIdx = 0
            val n = 3
            fun pt(r: Int, k: Int): Vec3 {
                // r in 0..3 from apex a toward base bc; k in 0..r from b-edge to c-edge
                if (r == 0) return a
                val t = r.toFloat() / n
                val left = a + (b - a) * t
                val right = a + (c - a) * t
                val u = k.toFloat() / r
                return left + (right - left) * u
            }
            for (row in 0 until n) {
                for (col in 0 until (2 * row + 1)) {
                    val verts = if (col % 2 == 0) {
                        val k = col / 2
                        listOf(pt(row, k), pt(row + 1, k), pt(row + 1, k + 1))
                    } else {
                        val k = col / 2
                        listOf(pt(row, k), pt(row + 1, k + 1), pt(row, k + 1))
                    }
                    val center = (verts[0] + verts[1] + verts[2]) / 3f
                    result.add(
                        StickerSlot(
                            faceIndex = faceIdx,
                            stickerIndex = stickerIdx++,
                            vertices = insetPoly(verts, 0.80f).map { it + normal * 0.008f },
                            bezelVertices = verts,
                            center = center,
                            normal = normal
                        )
                    )
                }
            }
        }
        return result
    }

    private fun buildCubeFaceBasis(faceIdx: Int): Triple<Vec3, Vec3, Vec3> {
        // Returns (normal, right(+u), up(+v)) for faces 0..5: U, R, F, D, L, B
        return when (faceIdx) {
            0 -> Triple(Vec3(0f, 1f, 0f), Vec3(1f, 0f, 0f), Vec3(0f, 0f, -1f))
            1 -> Triple(Vec3(1f, 0f, 0f), Vec3(0f, 0f, -1f), Vec3(0f, 1f, 0f))
            2 -> Triple(Vec3(0f, 0f, 1f), Vec3(1f, 0f, 0f), Vec3(0f, 1f, 0f))
            3 -> Triple(Vec3(0f, -1f, 0f), Vec3(1f, 0f, 0f), Vec3(0f, 0f, 1f))
            4 -> Triple(Vec3(-1f, 0f, 0f), Vec3(0f, 0f, 1f), Vec3(0f, 1f, 0f))
            else -> Triple(Vec3(0f, 0f, -1f), Vec3(-1f, 0f, 0f), Vec3(0f, 1f, 0f))
        }
    }

    private fun buildSkewbSlots(): List<StickerSlot> {
        val result = mutableListOf<StickerSlot>()
        for (faceIdx in 0..5) {
            val (n, right, up) = buildCubeFaceBasis(faceIdx)
            fun p(u: Float, v: Float) = n + right * u + up * v
            val polys = listOf(
                // 0: Center diamond
                listOf(p(0f, 1f), p(-1f, 0f), p(0f, -1f), p(1f, 0f)),
                // 1: Top-Left corner
                listOf(p(-1f, 1f), p(-1f, 0f), p(0f, 1f)),
                // 2: Top-Right corner
                listOf(p(1f, 1f), p(0f, 1f), p(1f, 0f)),
                // 3: Bottom-Right corner
                listOf(p(1f, -1f), p(1f, 0f), p(0f, -1f)),
                // 4: Bottom-Left corner
                listOf(p(-1f, -1f), p(0f, -1f), p(-1f, 0f))
            )
            polys.forEachIndexed { idx, bezel ->
                val center = bezel.fold(Vec3(0f, 0f, 0f)) { a, b -> a + b } / bezel.size.toFloat()
                result.add(
                    StickerSlot(
                        faceIndex = faceIdx,
                        stickerIndex = idx,
                        vertices = insetPoly(bezel, 0.84f).map { it + n * 0.008f },
                        bezelVertices = bezel,
                        center = center,
                        normal = n
                    )
                )
            }
        }
        return result
    }

    private fun buildIvySlots(): List<StickerSlot> {
        // Tetrahedral turning corners: (1,1,1), (-1,-1,1), (1,-1,-1), (-1,1,-1) => x*y*z > 0
        val result = mutableListOf<StickerSlot>()
        for (faceIdx in 0..5) {
            val (n, right, up) = buildCubeFaceBasis(faceIdx)
            fun p(u: Float, v: Float) = n + right * u + up * v
            // Check which two corners on this face have x*y*z > 0
            val tl = p(-1f, 1f)
            val tlActive = (tl.x * tl.y * tl.z) > 0f
            val polys = if (tlActive) {
                // Active corners at (-1, 1) and (1, -1); leaf stretches from (-1,-1) to (1,1)
                listOf(
                    // 0: Center Leaf (hex/quad between the two corner cuts)
                    listOf(p(-1f, -1f), p(0.15f, -1f), p(1f, -0.15f), p(1f, 1f), p(-0.15f, 1f), p(-1f, 0.15f)),
                    // 1: Top-Left corner
                    listOf(p(-1f, 1f), p(-1f, 0.15f), p(-0.15f, 1f)),
                    // 2: Bottom-Right corner
                    listOf(p(1f, -1f), p(0.15f, -1f), p(1f, -0.15f))
                )
            } else {
                // Active corners at (1, 1) and (-1, -1); leaf stretches from (-1,1) to (1,-1)
                listOf(
                    listOf(p(-1f, 1f), p(-1f, -0.15f), p(-0.15f, -1f), p(1f, -1f), p(1f, 0.15f), p(0.15f, 1f)),
                    listOf(p(1f, 1f), p(0.15f, 1f), p(1f, 0.15f)),
                    listOf(p(-1f, -1f), p(-1f, -0.15f), p(-0.15f, -1f))
                )
            }
            polys.forEachIndexed { idx, bezel ->
                val center = bezel.fold(Vec3(0f, 0f, 0f)) { a, b -> a + b } / bezel.size.toFloat()
                result.add(
                    StickerSlot(
                        faceIndex = faceIdx,
                        stickerIndex = idx,
                        vertices = insetPoly(bezel, 0.84f).map { it + n * 0.008f },
                        bezelVertices = bezel,
                        center = center,
                        normal = n
                    )
                )
            }
        }
        return result
    }

    private fun buildDinoSlots(): List<StickerSlot> {
        val result = mutableListOf<StickerSlot>()
        for (faceIdx in 0..5) {
            val (n, right, up) = buildCubeFaceBasis(faceIdx)
            fun p(u: Float, v: Float) = n + right * u + up * v
            val o = p(0f, 0f)
            val polys = listOf(
                listOf(o, p(1f, 1f), p(-1f, 1f)),   // 0: Top
                listOf(o, p(1f, -1f), p(1f, 1f)),   // 1: Right
                listOf(o, p(-1f, -1f), p(1f, -1f)), // 2: Bottom
                listOf(o, p(-1f, 1f), p(-1f, -1f))  // 3: Left
            )
            polys.forEachIndexed { idx, bezel ->
                val center = bezel.fold(Vec3(0f, 0f, 0f)) { a, b -> a + b } / bezel.size.toFloat()
                result.add(
                    StickerSlot(
                        faceIndex = faceIdx,
                        stickerIndex = idx,
                        vertices = insetPoly(bezel, 0.84f).map { it + n * 0.008f },
                        bezelVertices = bezel,
                        center = center,
                        normal = n
                    )
                )
            }
        }
        return result
    }

    private fun buildMegaminxSlots(isKilominx: Boolean, isVoid: Boolean): List<StickerSlot> {
        val normals = dodecahedronNormals
        // Inradius to circumradius of dodecahedron face
        // Dihedral angle of dodecahedron is acos(-1/sqrt(5)) = 116.565 deg
        // For unit inradius d = 1.0f, pentagon circumradius R_p = d * tan(theta) where cos(theta) = ...
        // Specifically for regular dodecahedron: R_p = 2 / (sqrt(5) * ... ) ~ 0.7265f for unit inradius?
        // Let's check exact formula: angle between adjacent face normals is acos(1/sqrt(5)) = 63.4349 deg.
        // Half-angle = 31.7175 deg. Inradius of pentagon r_p = d * tan(31.7175°) = 1 / phi = 0.618034f!
        // Circumradius of pentagon R_p = r_p / cos(36°) = 0.618034 / 0.809017 = 0.763932f!
        val d = 1.0f
        val rp = 0.763932f
        val result = mutableListOf<StickerSlot>()

        normals.forEachIndexed { faceIdx, n ->
            val ref = if (kotlin.math.abs(n.y) < 0.95f) Vec3(0f, 1f, 0f) else Vec3(0f, 0f, -1f)
            val u = ref.cross(n).normalized()
            val v = n.cross(u).normalized()

            // Align first vertex so adjacent faces share edges cleanly:
            // Find an adjacent face normal to align pentagon orientation
            val adj = normals.filter { it !== n && it.dot(n) > 0.3f }.minByOrNull {
                val proj = (it - n * it.dot(n)).normalized()
                atan2(proj.dot(v), proj.dot(u)).let { ang -> if (ang < 0) ang + 2 * PI.toFloat() else ang }
            }!!
            val projAdj = (adj - n * adj.dot(n)).normalized()
            val edgeDirAngle = atan2(projAdj.dot(v), projAdj.dot(u))
            // Outer vertex angle is edgeDirAngle - PI/5 (since edge midpoints are at +k*2PI/5 from vertex)
            val startAngle = edgeDirAngle - (PI / 5.0).toFloat()

            val outer = (0 until 5).map { i ->
                val a = startAngle + i * (2f * PI.toFloat() / 5f)
                n * d + (u * cos(a) + v * sin(a)) * rp
            }
            val midOuter = (0 until 5).map { i ->
                (outer[i] + outer[(i + 1) % 5]) * 0.5f
            }

            if (isKilominx) {
                val centerRadius = 0.36f
                val innerVerts = outer.map { n * d + (it - n * d) * centerRadius }
                val innerMids = midOuter.map { n * d + (it - n * d) * centerRadius }
                var sIdx = 0
                if (!isVoid) {
                    // 0: Center pentagon
                    result.add(
                        StickerSlot(
                            faceIndex = faceIdx,
                            stickerIndex = sIdx++,
                            vertices = insetPoly(innerVerts, 0.82f).map { it + n * 0.008f },
                            bezelVertices = innerVerts,
                            center = n * d,
                            normal = n
                        )
                    )
                } else {
                    // Void hole placeholder (not painted, rendered dark)
                    result.add(
                        StickerSlot(
                            faceIndex = faceIdx,
                            stickerIndex = sIdx++,
                            vertices = insetPoly(innerVerts, 0.85f),
                            bezelVertices = innerVerts,
                            center = n * d,
                            normal = n,
                            isVoidHole = true
                        )
                    )
                }
                // 5 corner pieces around center
                for (i in 0 until 5) {
                    val prev = (i + 4) % 5
                    val poly = listOf(innerVerts[i], innerMids[i], midOuter[i], outer[i], midOuter[prev], innerMids[prev])
                    val c = poly.fold(Vec3(0f, 0f, 0f)) { acc, pt -> acc + pt } / poly.size.toFloat()
                    result.add(
                        StickerSlot(
                            faceIndex = faceIdx,
                            stickerIndex = sIdx++,
                            vertices = insetPoly(poly, 0.82f).map { it + n * 0.008f },
                            bezelVertices = poly,
                            center = c,
                            normal = n
                        )
                    )
                }
            } else {
                // Full Megaminx: 1 center + 5 corners + 5 edges = 11 stickers
                val innerScale = 0.42f
                val innerVerts = outer.map { n * d + (it - n * d) * innerScale }
                val edgeCut = 0.30f
                val c0 = (0 until 5).map { i -> outer[i] + (outer[(i + 1) % 5] - outer[i]) * edgeCut }
                val c1 = (0 until 5).map { i -> outer[i] + (outer[(i + 4) % 5] - outer[i]) * edgeCut }

                var sIdx = 0
                // 0: Center
                result.add(
                    StickerSlot(
                        faceIndex = faceIdx,
                        stickerIndex = sIdx++,
                        vertices = insetPoly(innerVerts, 0.82f).map { it + n * 0.008f },
                        bezelVertices = innerVerts,
                        center = n * d,
                        normal = n
                    )
                )
                // 1..5: Corners
                for (i in 0 until 5) {
                    val poly = listOf(innerVerts[i], c0[i], outer[i], c1[i])
                    val c = poly.fold(Vec3(0f, 0f, 0f)) { acc, pt -> acc + pt } / poly.size.toFloat()
                    result.add(
                        StickerSlot(
                            faceIndex = faceIdx,
                            stickerIndex = sIdx++,
                            vertices = insetPoly(poly, 0.80f).map { it + n * 0.008f },
                            bezelVertices = poly,
                            center = c,
                            normal = n
                        )
                    )
                }
                // 6..10: Edges
                for (i in 0 until 5) {
                    val next = (i + 1) % 5
                    val poly = listOf(innerVerts[i], innerVerts[next], c1[next], c0[i])
                    val c = poly.fold(Vec3(0f, 0f, 0f)) { acc, pt -> acc + pt } / poly.size.toFloat()
                    result.add(
                        StickerSlot(
                            faceIndex = faceIdx,
                            stickerIndex = sIdx++,
                            vertices = insetPoly(poly, 0.80f).map { it + n * 0.008f },
                            bezelVertices = poly,
                            center = c,
                            normal = n
                        )
                    )
                }
            }
        }
        return result
    }
}
