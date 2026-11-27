package com.example.engine

import com.example.model.PuzzleState
import com.example.model.PuzzleType
import com.example.model.StickerColor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.random.Random

object PuzzleEngine {
    private val permutationCache = mutableMapOf<Pair<PuzzleType, String>, IntArray>()
    private val moveTransformCache = mutableMapOf<Pair<PuzzleType, String>, MoveTransform>()

    fun solvedState(type: PuzzleType): PuzzleState {
        val slots = PuzzleGeometry.getSlots(type)
        val palette = type.paletteColors
        val grouped = slots.groupBy { it.faceIndex }
        val faces = (0 until type.faceLabels.size).map { faceIdx ->
            val faceSlots = grouped[faceIdx].orEmpty().sortedBy { it.stickerIndex }
            val faceColor = palette[faceIdx % palette.size]
            faceSlots.map { slot ->
                if (slot.isVoidHole) StickerColor.EMPTY else faceColor
            }
        }
        return PuzzleState(type, faces)
    }

    fun clearedPaintState(type: PuzzleType): PuzzleState {
        val solved = solvedState(type)
        val slots = PuzzleGeometry.getSlots(type).groupBy { it.faceIndex }
        val faces = solved.faces.mapIndexed { fIdx, colors ->
            val faceSlots = slots[fIdx].orEmpty()
            colors.mapIndexed { sIdx, color ->
                val isCenter = when (type) {
                    PuzzleType.CUBE_3X3, PuzzleType.CUBE_5X5 -> sIdx == (colors.size / 2)
                    PuzzleType.MEGAMINX, PuzzleType.KILOMINX -> sIdx == 0
                    PuzzleType.SKEWB, PuzzleType.IVY_CUBE -> false
                    PuzzleType.PYRAMINX -> false
                    else -> false
                }
                if (faceSlots.getOrNull(sIdx)?.isVoidHole == true || isCenter) color else StickerColor.EMPTY
            }
        }
        return solved.copy(faces = faces)
    }

    fun getMoveTransform(type: PuzzleType, move: String): MoveTransform? {
        return moveTransformCache.getOrPut(type to move) {
            computeMoveTransform(type, move) ?: return null
        }
    }

    fun applyMove(state: PuzzleState, move: String): PuzzleState {
        val trimmed = move.trim()
        if (trimmed.isEmpty()) return state
        val perm = getPermutation(state.type, trimmed) ?: return state
        val flatBefore = flattenState(state)
        val flatAfter = Array(flatBefore.size) { StickerColor.EMPTY }
        for (i in flatBefore.indices) {
            flatAfter[perm[i]] = flatBefore[i]
        }
        return unflattenState(state.type, flatAfter.toList())
    }

    fun applyMoves(state: PuzzleState, moves: List<String>): PuzzleState {
        var cur = state
        for (m in moves) {
            cur = applyMove(cur, m)
        }
        return cur
    }

    fun invertMove(move: String): String {
        val m = move.trim()
        return when {
            m.endsWith("2'") -> m.dropLast(1)
            m.endsWith("2") -> m
            m.endsWith("'") -> m.dropLast(1)
            else -> "$m'"
        }
    }

    fun invertMoves(moves: List<String>): List<String> =
        moves.reversed().map { invertMove(it) }

    fun legalMovesForScramble(type: PuzzleType): List<String> = when (type) {
        PuzzleType.CUBE_2X2 -> listOf("U", "U'", "U2", "R", "R'", "R2", "F", "F'", "F2")
        PuzzleType.CUBE_3X3, PuzzleType.VOID_3X3 -> listOf(
            "U", "U'", "U2", "D", "D'", "D2",
            "R", "R'", "R2", "L", "L'", "L2",
            "F", "F'", "F2", "B", "B'", "B2"
        )
        PuzzleType.CUBE_4X4 -> listOf(
            "U", "U'", "U2", "D", "D'", "D2", "R", "R'", "R2", "L", "L'", "L2",
            "F", "F'", "F2", "B", "B'", "B2",
            "Rw", "Rw'", "Rw2", "Uw", "Uw'", "Uw2", "Fw", "Fw'", "Fw2"
        )
        PuzzleType.CUBE_5X5 -> listOf(
            "U", "U'", "U2", "D", "D'", "D2", "R", "R'", "R2", "L", "L'", "L2",
            "F", "F'", "F2", "B", "B'", "B2",
            "Rw", "Rw'", "Uw", "Uw'", "Fw", "Fw'", "Lw", "Lw'", "Dw", "Dw'", "Bw", "Bw'"
        )
        PuzzleType.CUBE_6X6 -> listOf(
            "U", "U'", "U2", "D", "D'", "D2", "R", "R'", "R2", "L", "L'", "L2",
            "F", "F'", "F2", "B", "B'", "B2",
            "Rw", "Rw'", "Uw", "Uw'", "Fw", "Fw'",
            "3Rw", "3Rw'", "3Uw", "3Uw'", "3Fw", "3Fw'"
        )
        PuzzleType.CUBOID_2X2X3, PuzzleType.CUBOID_3X3X2 -> listOf(
            "U", "U'", "U2", "D", "D'", "D2", "R2", "L2", "F2", "B2"
        )
        PuzzleType.CUBOID_3X2X1 -> listOf("U2", "D2", "R2", "L2")
        PuzzleType.PYRAMINX -> listOf(
            "U", "U'", "L", "L'", "R", "R'", "B", "B'",
            "u", "u'", "l", "l'", "r", "r'", "b", "b'"
        )
        PuzzleType.SKEWB -> listOf("R", "R'", "L", "L'", "U", "U'", "B", "B'")
        PuzzleType.IVY_CUBE -> listOf("R", "R'", "L", "L'", "U", "U'", "B", "B'")
        PuzzleType.DINO_CUBE -> listOf(
            "UFR", "UFR'", "UFL", "UFL'", "UBR", "UBR'", "UBL", "UBL'",
            "DFR", "DFR'", "DFL", "DFL'", "DBR", "DBR'", "DBL", "DBL'"
        )
        PuzzleType.MEGAMINX, PuzzleType.KILOMINX, PuzzleType.KILOMINX_VOID -> listOf(
            "U", "U'", "F", "F'", "R", "R'", "BR", "BR'", "BL", "BL'", "L", "L'",
            "DR", "DR'", "DBR", "DBR'", "DB", "DB'", "DBL", "DBL'", "DL", "DL'", "D", "D'"
        )
    }

    fun generateScramble(type: PuzzleType, seed: Int = Random.nextInt()): Pair<PuzzleState, List<String>> {
        val rng = Random(seed)
        val movesPool = legalMovesForScramble(type)
        val count = when (type) {
            PuzzleType.CUBOID_3X2X1 -> 8
            PuzzleType.IVY_CUBE -> 9
            PuzzleType.CUBE_2X2, PuzzleType.PYRAMINX, PuzzleType.SKEWB -> 11
            PuzzleType.CUBOID_2X2X3, PuzzleType.CUBOID_3X3X2, PuzzleType.DINO_CUBE -> 14
            PuzzleType.CUBE_3X3, PuzzleType.VOID_3X3 -> 20
            PuzzleType.CUBE_4X4, PuzzleType.KILOMINX, PuzzleType.KILOMINX_VOID -> 26
            PuzzleType.CUBE_5X5, PuzzleType.MEGAMINX -> 32
            PuzzleType.CUBE_6X6 -> 40
        }
        val chosen = mutableListOf<String>()
        var lastBase = ""
        while (chosen.size < count) {
            val candidate = movesPool[rng.nextInt(movesPool.size)]
            val base = candidate.trimEnd('\'', '2')
            if (base != lastBase) {
                chosen.add(candidate)
                lastBase = base
            }
        }
        return applyMoves(solvedState(type), chosen) to chosen
    }

    private fun flattenState(state: PuzzleState): List<StickerColor> =
        state.faces.flatten()

    private fun unflattenState(type: PuzzleType, flat: List<StickerColor>): PuzzleState {
        val slots = PuzzleGeometry.getSlots(type)
        val counts = (0 until type.faceLabels.size).map { f ->
            slots.count { it.faceIndex == f }
        }
        var offset = 0
        val faces = counts.map { c ->
            val sub = flat.subList(offset, offset + c)
            offset += c
            sub
        }
        return PuzzleState(type, faces)
    }

    private fun getPermutation(type: PuzzleType, move: String): IntArray? {
        return permutationCache.getOrPut(type to move) {
            val tf = getMoveTransform(type, move) ?: return null
            val slots = PuzzleGeometry.getSlots(type)
            val perm = IntArray(slots.size)
            for (i in slots.indices) {
                val s = slots[i]
                if (!tf.predicate(s)) {
                    perm[i] = i
                } else {
                    val rotCenter = s.center.rotateAround(tf.axis, tf.angleRad)
                    val rotNormal = s.normal.rotateAround(tf.axis, tf.angleRad)
                    var bestIdx = i
                    var bestErr = Float.MAX_VALUE
                    for (j in slots.indices) {
                        val t = slots[j]
                        if (t.isVoidHole != s.isVoidHole) continue
                        val err = t.center.distSq(rotCenter) + t.normal.distSq(rotNormal) * 4f
                        if (err < bestErr) {
                            bestErr = err
                            bestIdx = j
                        }
                    }
                    perm[i] = bestIdx
                }
            }
            perm
        }
    }

    private fun computeMoveTransform(type: PuzzleType, move: String): MoveTransform? {
        return when (type) {
            PuzzleType.PYRAMINX -> computePyraminxMove(move)
            PuzzleType.SKEWB -> computeSkewbMove(move)
            PuzzleType.IVY_CUBE -> computeIvyMove(move)
            PuzzleType.DINO_CUBE -> computeDinoMove(move)
            PuzzleType.MEGAMINX, PuzzleType.KILOMINX, PuzzleType.KILOMINX_VOID -> computeMegaminxMove(move)
            else -> computeCubicMove(type, move)
        }
    }

    private fun parseTurnModifier(move: String): Pair<String, Int> {
        // Returns (base, quarterTurnsCW): 1 = 90°, -1 = -90°, 2 = 180°
        return when {
            move.endsWith("2'") -> move.dropLast(2) to 2
            move.endsWith("2") -> move.dropLast(1) to 2
            move.endsWith("'") -> move.dropLast(1) to -1
            else -> move to 1
        }
    }

    private fun computeCubicMove(type: PuzzleType, move: String): MoveTransform? {
        val (base, turns) = parseTurnModifier(move)
        val angle = (-turns * PI / 2.0).toFloat()
        val maxDim = maxOf(type.nx, type.ny, type.nz).toFloat()
        val hx = type.nx / maxDim
        val hy = type.ny / maxDim
        val hz = type.nz / maxDim

        val sx = 2f * hx / type.nx
        val sy = 2f * hy / type.ny
        val sz = 2f * hz / type.nz

        val eps = 0.02f
        return when (base) {
            "U" -> MoveTransform(Vec3(0f, 1f, 0f), angle) { it.center.y > hy - sy + eps }
            "Uw", "u" -> MoveTransform(Vec3(0f, 1f, 0f), angle) { it.center.y > hy - 2f * sy + eps }
            "2U" -> MoveTransform(Vec3(0f, 1f, 0f), angle) { it.center.y in (hy - 2f * sy + eps)..(hy - sy - eps) }
            "3Uw", "3u" -> MoveTransform(Vec3(0f, 1f, 0f), angle) { it.center.y > hy - 3f * sy + eps }
            "D" -> MoveTransform(Vec3(0f, -1f, 0f), angle) { it.center.y < -hy + sy - eps }
            "Dw", "d" -> MoveTransform(Vec3(0f, -1f, 0f), angle) { it.center.y < -hy + 2f * sy - eps }
            "2D" -> MoveTransform(Vec3(0f, -1f, 0f), angle) { it.center.y in (-hy + sy + eps)..(-hy + 2f * sy - eps) }
            "3Dw", "3d" -> MoveTransform(Vec3(0f, -1f, 0f), angle) { it.center.y < -hy + 3f * sy - eps }

            "R" -> MoveTransform(Vec3(1f, 0f, 0f), angle) { it.center.x > hx - sx + eps }
            "Rw", "r" -> MoveTransform(Vec3(1f, 0f, 0f), angle) { it.center.x > hx - 2f * sx + eps }
            "2R" -> MoveTransform(Vec3(1f, 0f, 0f), angle) { it.center.x in (hx - 2f * sx + eps)..(hx - sx - eps) }
            "3Rw", "3r" -> MoveTransform(Vec3(1f, 0f, 0f), angle) { it.center.x > hx - 3f * sx + eps }
            "L" -> MoveTransform(Vec3(-1f, 0f, 0f), angle) { it.center.x < -hx + sx - eps }
            "Lw", "l" -> MoveTransform(Vec3(-1f, 0f, 0f), angle) { it.center.x < -hx + 2f * sx - eps }
            "2L" -> MoveTransform(Vec3(-1f, 0f, 0f), angle) { it.center.x in (-hx + sx + eps)..(-hx + 2f * sx - eps) }
            "3Lw", "3l" -> MoveTransform(Vec3(-1f, 0f, 0f), angle) { it.center.x < -hx + 3f * sx - eps }

            "F" -> MoveTransform(Vec3(0f, 0f, 1f), angle) { it.center.z > hz - sz + eps }
            "Fw", "f" -> MoveTransform(Vec3(0f, 0f, 1f), angle) { it.center.z > hz - 2f * sz + eps }
            "2F" -> MoveTransform(Vec3(0f, 0f, 1f), angle) { it.center.z in (hz - 2f * sz + eps)..(hz - sz - eps) }
            "3Fw", "3f" -> MoveTransform(Vec3(0f, 0f, 1f), angle) { it.center.z > hz - 3f * sz + eps }
            "B" -> MoveTransform(Vec3(0f, 0f, -1f), angle) { it.center.z < -hz + sz - eps }
            "Bw", "b" -> MoveTransform(Vec3(0f, 0f, -1f), angle) { it.center.z < -hz + 2f * sz - eps }
            "2B" -> MoveTransform(Vec3(0f, 0f, -1f), angle) { it.center.z in (-hz + sz + eps)..(-hz + 2f * sz - eps) }
            "3Bw", "3b" -> MoveTransform(Vec3(0f, 0f, -1f), angle) { it.center.z < -hz + 3f * sz - eps }

            // Middle slices (M follows L, E follows D, S follows F)
            "M" -> MoveTransform(Vec3(-1f, 0f, 0f), angle) { abs(it.center.x) < sx * 0.6f }
            "E" -> MoveTransform(Vec3(0f, -1f, 0f), angle) { abs(it.center.y) < sy * 0.6f }
            "S" -> MoveTransform(Vec3(0f, 0f, 1f), angle) { abs(it.center.z) < sz * 0.6f }

            // Whole cube rotations (useful for patterns)
            "x" -> MoveTransform(Vec3(1f, 0f, 0f), angle) { true }
            "y" -> MoveTransform(Vec3(0f, 1f, 0f), angle) { true }
            "z" -> MoveTransform(Vec3(0f, 0f, 1f), angle) { true }
            else -> null
        }
    }

    private fun computePyraminxMove(move: String): MoveTransform? {
        val isPrime = move.endsWith("'")
        val base = move.trimEnd('\'')
        val angle = if (isPrime) (2.0 * PI / 3.0).toFloat() else (-2.0 * PI / 3.0).toFloat()
        val v = PuzzleGeometry.pyraminxVertices
        val axis = when (base.uppercase()) {
            "U" -> v[0].normalized()
            "L" -> v[1].normalized()
            "R" -> v[2].normalized()
            "B" -> v[3].normalized()
            else -> return null
        }
        val threshold = if (base[0].isLowerCase()) 0.55f else 0.0f
        return MoveTransform(axis, angle) { it.center.dot(axis) > threshold }
    }

    private fun computeSkewbMove(move: String): MoveTransform? {
        val isPrime = move.endsWith("'")
        val base = move.trimEnd('\'')
        val angle = if (isPrime) (2.0 * PI / 3.0).toFloat() else (-2.0 * PI / 3.0).toFloat()
        // Standard FCN Skewb axes (front-facing corners):
        val axis = when (base) {
            "R" -> Vec3(1f, -1f, -1f).normalized()   // DBR
            "L" -> Vec3(-1f, -1f, 1f).normalized()   // DFL
            "U" -> Vec3(-1f, 1f, -1f).normalized()   // UBL
            "B" -> Vec3(-1f, -1f, -1f).normalized()  // DBL
            "F" -> Vec3(1f, -1f, 1f).normalized()    // DFR
            "UFR" -> Vec3(1f, 1f, 1f).normalized()
            "UFL" -> Vec3(-1f, 1f, 1f).normalized()
            else -> return null
        }
        return MoveTransform(axis, angle) { it.center.dot(axis) > 0.05f }
    }

    private fun computeIvyMove(move: String): MoveTransform? {
        val isPrime = move.endsWith("'")
        val base = move.trimEnd('\'')
        val angle = if (isPrime) (2.0 * PI / 3.0).toFloat() else (-2.0 * PI / 3.0).toFloat()
        // Active tetrahedral corners on Ivy Cube: x*y*z > 0
        val axis = when (base) {
            "R" -> Vec3(1f, 1f, 1f).normalized()     // UFR
            "L" -> Vec3(-1f, -1f, 1f).normalized()   // DFL
            "U" -> Vec3(-1f, 1f, -1f).normalized()   // UBL
            "B" -> Vec3(1f, -1f, -1f).normalized()   // DBR
            else -> return null
        }
        return MoveTransform(axis, angle) { it.center.dot(axis) > 0.35f }
    }

    private fun computeDinoMove(move: String): MoveTransform? {
        val isPrime = move.endsWith("'")
        val base = move.trimEnd('\'')
        val angle = if (isPrime) (2.0 * PI / 3.0).toFloat() else (-2.0 * PI / 3.0).toFloat()
        val x = if ('R' in base) 1f else -1f
        val y = if ('U' in base) 1f else -1f
        val z = if ('F' in base) 1f else -1f
        if (base.length != 3) return null
        val axis = Vec3(x, y, z).normalized()
        return MoveTransform(axis, angle) { it.center.dot(axis) > 0.65f }
    }

    private fun computeMegaminxMove(move: String): MoveTransform? {
        val isPrime = move.endsWith("'")
        val isDouble = move.trimEnd('\'').endsWith("2")
        val base = move.trimEnd('\'', '2')
        val steps = when {
            isDouble && isPrime -> -2
            isDouble -> 2
            isPrime -> -1
            else -> 1
        }
        val angle = (-steps * 2.0 * PI / 5.0).toFloat()
        val faceIdx = when (base) {
            "U" -> 0
            "F" -> 1
            "R" -> 2
            "BR" -> 3
            "BL" -> 4
            "L" -> 5
            "DR" -> 6
            "DBR" -> 7
            "DB" -> 8
            "DBL" -> 9
            "DL" -> 10
            "D" -> 11
            else -> return null
        }
        val axis = PuzzleGeometry.dodecahedronNormals[faceIdx]
        return MoveTransform(axis, angle) { it.center.dot(axis) > 0.68f }
    }

    fun moveDescriptionThai(type: PuzzleType, move: String): String {
        val m = move.trim()
        val isDouble = m.contains("2")
        val isPrime = m.endsWith("'")
        val base = m.trimEnd('\'', '2')

        val deg = when (type) {
            PuzzleType.PYRAMINX, PuzzleType.SKEWB, PuzzleType.IVY_CUBE, PuzzleType.DINO_CUBE -> "120°"
            PuzzleType.MEGAMINX, PuzzleType.KILOMINX, PuzzleType.KILOMINX_VOID -> if (isDouble) "144°" else "72°"
            else -> if (isDouble) "180°" else "90°"
        }
        val dir = when {
            isDouble -> "ครึ่งรอบ ($deg)"
            isPrime -> "ทวนเข็มนาฬิกา $deg"
            else -> "ตามเข็มนาฬิกา $deg"
        }
        val target = when (base) {
            "U" -> "ด้านบน (U)"
            "D" -> "ด้านล่าง (D)"
            "R" -> "ด้านขวา (R)"
            "L" -> "ด้านซ้าย (L)"
            "F" -> "ด้านหน้า (F)"
            "B" -> "ด้านหลัง (B)"
            "Rw", "r" -> "2 ชั้นขวา (Rw)"
            "Lw", "l" -> "2 ชั้นซ้าย (Lw)"
            "Uw", "u" -> if (type == PuzzleType.PYRAMINX) "ยอดบน (u)" else "2 ชั้นบน (Uw)"
            "Dw", "d" -> "2 ชั้นล่าง (Dw)"
            "Fw", "f" -> "2 ชั้นหน้า (Fw)"
            "Bw", "b" -> if (type == PuzzleType.PYRAMINX) "ยอดหลัง (b)" else "2 ชั้นหลัง (Bw)"
            "3Rw", "3r" -> "3 ชั้นขวา (3Rw)"
            "3Uw", "3u" -> "3 ชั้นบน (3Uw)"
            "3Fw", "3f" -> "3 ชั้นหน้า (3Fw)"
            "M" -> "แกนกลางแนวตั้ง (M)"
            "E" -> "แกนกลางแนวนอน (E)"
            "S" -> "แกนกลางแนวหน้า-หลัง (S)"
            "BR" -> "ด้านหลังขวา (BR)"
            "BL" -> "ด้านหลังซ้าย (BL)"
            "DR" -> "ด้านล่างขวา (DR)"
            "DL" -> "ด้านล่างซ้าย (DL)"
            "DB" -> "ด้านล่างหลัง (DB)"
            "DBR" -> "ด้านล่างหลังขวา (DBR)"
            "DBL" -> "ด้านล่างหลังซ้าย (DBL)"
            else -> "แกน $base"
        }
        return "หมุน$target $dir"
    }
}
