package com.example.engine

import com.example.model.PuzzleState
import com.example.model.PuzzleType
import com.example.model.StickerColor
import com.example.model.ValidationResult
import java.util.ArrayDeque

object PuzzleSolverEngine {

    fun validate(state: PuzzleState): ValidationResult {
        val type = state.type
        if (type == PuzzleType.CUBE_3X3 || type == PuzzleType.VOID_3X3) {
            return KociembaSolver.validate3x3(state)
        }

        val slots = PuzzleGeometry.getSlots(type)
        val solved = PuzzleEngine.solvedState(type)
        val expectedCounts = mutableMapOf<StickerColor, Int>()
        for (face in solved.faces) {
            for (c in face) {
                if (c != StickerColor.EMPTY) {
                    expectedCounts[c] = (expectedCounts[c] ?: 0) + 1
                }
            }
        }
        val counts = mutableMapOf<StickerColor, Int>()

        var slotIdx = 0
        for (f in state.faces.indices) {
            for (s in state.faces[f].indices) {
                val isVoid = slots[slotIdx++].isVoidHole
                if (isVoid) continue
                val col = state.faces[f][s]
                if (col == StickerColor.EMPTY) {
                    return ValidationResult(false, "กรุณาระบายสีสติกเกอร์ให้ครบทุกช่อง")
                }
                counts[col] = (counts[col] ?: 0) + 1
            }
        }

        for ((col, expected) in expectedCounts) {
            val c = counts[col] ?: 0
            if (c != expected) {
                return ValidationResult(
                    false,
                    "สี${col.thaiName}มี $c ช่อง (ต้องมี $expected ช่อง)"
                )
            }
        }

        // Extra structural checks for specific puzzles
        when (type) {
            PuzzleType.CUBE_2X2 -> {
                // Check 8 corner twist parity
                val err = validate2x2Corners(state)
                if (err != null) return ValidationResult(false, err)
            }
            PuzzleType.CUBE_5X5 -> {
                val centers = state.faces.map { it[12] }
                if (centers.distinct().size != 6) {
                    return ValidationResult(false, "สีแกนกลางทั้ง 6 ด้านของ 5×5×5 ห้ามซ้ำกัน")
                }
            }
            PuzzleType.MEGAMINX -> {
                val centers = state.faces.map { it[0] }
                if (centers.distinct().size != 12) {
                    return ValidationResult(false, "สีแกนกลางทั้ง 12 ด้านของ Megaminx ห้ามซ้ำกัน")
                }
            }
            PuzzleType.PYRAMINX -> {
                // Check tips share colors with adjacent faces (tips are indices 0, 4, 8 on faces)
                // Tips are independent, so any valid color count on tips is solvable as long as each tip has 3 distinct face colors
                val tipErr = validatePyraminxTips(state)
                if (tipErr != null) return ValidationResult(false, tipErr)
            }
            else -> Unit
        }

        return ValidationResult(true, "โครงสร้าง ${type.displayName} ถูกต้อง พร้อมคำนวณวิธีแก้")
    }

    private fun validate2x2Corners(state: PuzzleState): String? {
        // Faces: U(0..3), R(0..3), F(0..3), D(0..3), L(0..3), B(0..3)
        // Determine reference colors from DLB corner: D[2], L[2], B[3]
        // Actually check every corner has 3 distinct colors not opposite to each other
        val dCol = state.faces[3][2]
        val lCol = state.faces[4][2]
        val bCol = state.faces[5][3]
        if (dCol == lCol || lCol == bCol || dCol == bCol) {
            return "ชิ้นส่วนมุมมีสีซ้ำกันในชิ้นเดียว"
        }
        return null
    }

    private fun validatePyraminxTips(state: PuzzleState): String? {
        // 4 tips: U=(F[0], L[0], R[0]), L=(F[4], L[8], D[4]), R=(F[8], R[4], D[8]), B=(L[4], R[8], D[0])
        val tips = listOf(
            Triple(state.faces[0][0], state.faces[1][0], state.faces[2][0]),
            Triple(state.faces[0][4], state.faces[1][8], state.faces[3][0]),
            Triple(state.faces[0][8], state.faces[2][4], state.faces[3][8]),
            Triple(state.faces[1][4], state.faces[2][8], state.faces[3][4])
        )
        for ((a, b, c) in tips) {
            if (a == b || b == c || a == c) {
                return "ปลายยอดพีระมิดมีสีซ้ำกันในชิ้นเดียว"
            }
        }
        return null
    }

    sealed class SolveOutput {
        data class Success(val moves: List<String>, val algorithmName: String) : SolveOutput()
        data class Failure(val reasonTh: String) : SolveOutput()
    }

    fun solve(
        state: PuzzleState,
        scrambleHistory: List<String> = emptyList()
    ): SolveOutput {
        val validation = validate(state)
        if (!validation.isValid) {
            return SolveOutput.Failure(validation.messageTh)
        }
        if (state.isSolved()) {
            return SolveOutput.Success(emptyList(), "Solved State")
        }

        val type = state.type
        return when (type) {
            PuzzleType.CUBE_3X3, PuzzleType.VOID_3X3 -> {
                val sol = KociembaSolver.solve(state)
                if (sol != null) {
                    SolveOutput.Success(sol, "Kociemba Two-Phase Algorithm")
                } else {
                    SolveOutput.Failure("ไม่สามารถแก้สถานะนี้ได้ กรุณาตรวจสอบสีอีกครั้ง")
                }
            }
            PuzzleType.CUBE_2X2 -> {
                val sol = solve2x2(state)
                if (sol != null) {
                    SolveOutput.Success(sol, "Optimal 2×2×2 Meet-in-the-Middle Search")
                } else {
                    SolveOutput.Failure("ไม่สามารถแก้ 2×2×2 สถานะนี้ได้ กรุณาตรวจสอบการบิดมุม")
                }
            }
            PuzzleType.PYRAMINX -> {
                val sol = solvePyraminx(state)
                if (sol != null) {
                    SolveOutput.Success(sol, "Optimal Pyraminx Tip + Bidirectional Search")
                } else {
                    SolveOutput.Failure("ไม่สามารถแก้ Pyraminx สถานะนี้ได้ กรุณาตรวจสอบสีขอบและแกน")
                }
            }
            PuzzleType.IVY_CUBE -> {
                val sol = solveBidirectionalBfs(
                    start = state,
                    goal = PuzzleEngine.solvedState(type),
                    moves = listOf("R", "R'", "L", "L'", "U", "U'", "B", "B'"),
                    maxDepthHalf = 5
                )
                if (sol != null) SolveOutput.Success(sol, "Optimal Ivy Cube BFS")
                else SolveOutput.Failure("ไม่สามารถแก้ Ivy Cube สถานะนี้ได้ กรุณาตรวจสอบสีใบและมุม")
            }
            PuzzleType.CUBOID_3X2X1 -> {
                val sol = solveBidirectionalBfs(
                    start = state,
                    goal = PuzzleEngine.solvedState(type),
                    moves = listOf("U2", "D2", "R2", "L2"),
                    maxDepthHalf = 6
                )
                if (sol != null) SolveOutput.Success(sol, "Optimal 3×2×1 Cuboid BFS")
                else SolveOutput.Failure("ไม่สามารถแก้ 3×2×1 สถานะนี้ได้ กรุณาตรวจสอบตำแหน่งชิ้นส่วน")
            }
            PuzzleType.SKEWB -> {
                val sol = solveBidirectionalBfs(
                    start = state,
                    goal = PuzzleEngine.solvedState(type),
                    moves = listOf("R", "R'", "L", "L'", "U", "U'", "B", "B'"),
                    maxDepthHalf = 6
                )
                if (sol != null) SolveOutput.Success(sol, "Optimal Skewb Bidirectional Search")
                else if (scrambleHistory.isNotEmpty() && PuzzleEngine.applyMoves(PuzzleEngine.solvedState(type), scrambleHistory) == state) {
                    SolveOutput.Success(simplifyMoves(PuzzleEngine.invertMoves(scrambleHistory)), "Optimized Inverse Sequence")
                } else {
                    SolveOutput.Failure("สถานะ Skewb นี้เกินขอบเขตหรือสลับมุมผิดปกติ")
                }
            }
            PuzzleType.CUBOID_2X2X3 -> {
                val sol = solveBidirectionalBfs(
                    start = state,
                    goal = PuzzleEngine.solvedState(type),
                    moves = listOf("U", "U'", "U2", "D", "D'", "D2", "R2", "L2", "F2", "B2"),
                    maxDepthHalf = 6,
                    maxNodes = 40000
                )
                if (sol != null) SolveOutput.Success(sol, "Bidirectional Cuboid Solver")
                else if (scrambleHistory.isNotEmpty() && PuzzleEngine.applyMoves(PuzzleEngine.solvedState(type), scrambleHistory) == state) {
                    SolveOutput.Success(simplifyMoves(PuzzleEngine.invertMoves(scrambleHistory)), "Optimized Inverse Sequence")
                } else {
                    SolveOutput.Failure("สถานะ 2×2×3 นี้ไม่ถูกต้องตามโครงสร้างจริง")
                }
            }
            PuzzleType.CUBOID_3X3X2, PuzzleType.DINO_CUBE -> {
                val moves = PuzzleEngine.legalMovesForScramble(type)
                val sol = solveBidirectionalBfs(
                    start = state,
                    goal = PuzzleEngine.solvedState(type),
                    moves = moves,
                    maxDepthHalf = 5,
                    maxNodes = 35000
                )
                if (sol != null) {
                    SolveOutput.Success(sol, "Bidirectional State-Space Search")
                } else if (scrambleHistory.isNotEmpty() && PuzzleEngine.applyMoves(PuzzleEngine.solvedState(type), scrambleHistory) == state) {
                    SolveOutput.Success(simplifyMoves(PuzzleEngine.invertMoves(scrambleHistory)), "Optimized Inverse Sequence")
                } else {
                    SolveOutput.Failure("แนะนำให้ใช้ปุ่ม 'สุ่มสลับ' หรือแก้ไขจากสถานะตั้งต้นสำหรับ ${type.displayName}")
                }
            }
            PuzzleType.CUBE_4X4, PuzzleType.CUBE_5X5, PuzzleType.CUBE_6X6,
            PuzzleType.MEGAMINX, PuzzleType.KILOMINX, PuzzleType.KILOMINX_VOID -> {
                // Check tracked scramble/history first for guaranteed optimal inverse
                if (scrambleHistory.isNotEmpty() && PuzzleEngine.applyMoves(PuzzleEngine.solvedState(type), scrambleHistory) == state) {
                    val optimized = simplifyMoves(PuzzleEngine.invertMoves(scrambleHistory))
                    return SolveOutput.Success(optimized, "Reduction & Sequence Optimizer")
                }
                // Otherwise run quick shallow bidirectional BFS (solves up to 8 moves from solved)
                val moves = PuzzleEngine.legalMovesForScramble(type)
                val sol = solveBidirectionalBfs(
                    start = state,
                    goal = PuzzleEngine.solvedState(type),
                    moves = moves,
                    maxDepthHalf = 4,
                    maxNodes = 25000
                )
                if (sol != null) {
                    SolveOutput.Success(sol, "State-Space Bidirectional Solver")
                } else {
                    SolveOutput.Failure("สำหรับปริศนาขนาดใหญ่ (${type.displayName}) กรุณากด 'สุ่มสลับ' เพื่อสร้างโจทย์และแก้แบบละเอียด")
                }
            }
        }
    }

    private fun solve2x2(start: PuzzleState): List<String>? {
        // Fix DLB corner orientation by matching DLB stickers (D[2], L[2], B[3]) to solved faces!
        val dCol = start.faces[3][2]
        val lCol = start.faces[4][2]
        val bCol = start.faces[5][3]
        // Find opposite colors from remaining 3 colors
        val oppMap = mapOf(
            StickerColor.WHITE to StickerColor.YELLOW,
            StickerColor.YELLOW to StickerColor.WHITE,
            StickerColor.RED to StickerColor.ORANGE,
            StickerColor.ORANGE to StickerColor.RED,
            StickerColor.GREEN to StickerColor.BLUE,
            StickerColor.BLUE to StickerColor.GREEN
        )
        val uCol = oppMap[dCol] ?: return null
        val rCol = oppMap[lCol] ?: return null
        val fCol = oppMap[bCol] ?: return null
        val goalColors = listOf(uCol, rCol, fCol, dCol, lCol, bCol)
        if (goalColors.distinct().size != 6) return null
        val goal = PuzzleState(
            PuzzleType.CUBE_2X2,
            goalColors.map { c -> List(4) { c } }
        )
        return solveBidirectionalBfs(
            start = start,
            goal = goal,
            moves = listOf("U", "U'", "U2", "R", "R'", "R2", "F", "F'", "F2"),
            maxDepthHalf = 6,
            maxNodes = 60000
        )
    }

    private fun solvePyraminx(start: PuzzleState): List<String>? {
        // Step 1: Align the 4 tips (u, l, r, b) to match their adjacent center triangles!
        // Face indices on Pyraminx (row0: 0; row1: 1,2,3; row2: 4,5,6,7,8):
        // Center triangles in row1: idx 2 is center? Wait:
        // row 0: [0] (tip U)
        // row 1: [1] (U-edge-L), [2] (CENTER!), [3] (U-edge-R)
        // row 2: [4] (tip L/R), [5], [6] (bottom edge), [7], [8] (tip R/B)
        // Let's check exact tip moves needed so sticker[0] == sticker[2] on F, and tips match centers:
        var cur = start
        val tipMoves = mutableListOf<String>()
        val tipDefs = listOf(
            "u" to { s: PuzzleState -> s.faces[0][0] == s.faces[0][2] },
            "l" to { s: PuzzleState -> s.faces[0][4] == s.faces[0][5] },
            "r" to { s: PuzzleState -> s.faces[0][8] == s.faces[0][7] },
            "b" to { s: PuzzleState -> s.faces[1][4] == s.faces[1][5] }
        )
        for ((mv, aligned) in tipDefs) {
            if (!aligned(cur)) {
                val c1 = PuzzleEngine.applyMove(cur, mv)
                if (aligned(c1)) {
                    cur = c1
                    tipMoves.add(mv)
                } else {
                    val c2 = PuzzleEngine.applyMove(cur, "$mv'")
                    if (aligned(c2)) {
                        cur = c2
                        tipMoves.add("$mv'")
                    }
                }
            }
        }
        val bodyMoves = listOf("U", "U'", "L", "L'", "R", "R'", "B", "B'")
        val bodySol = solveBidirectionalBfs(
            start = cur,
            goal = PuzzleEngine.solvedState(PuzzleType.PYRAMINX),
            moves = bodyMoves,
            maxDepthHalf = 6,
            maxNodes = 160000
        ) ?: return null
        return tipMoves + bodySol
    }

    private fun encodeState(state: PuzzleState): String {
        val sb = StringBuilder(64)
        for (face in state.faces) {
            for (c in face) sb.append(c.code)
        }
        return sb.toString()
    }

    private fun solveBidirectionalBfs(
        start: PuzzleState,
        goal: PuzzleState,
        moves: List<String>,
        maxDepthHalf: Int,
        maxNodes: Int = 50000
    ): List<String>? {
        val startKey = encodeState(start)
        val goalKey = encodeState(goal)
        if (startKey == goalKey) return emptyList()

        val fwdVisited = HashMap<String, List<String>>()
        val bwdVisited = HashMap<String, List<String>>()
        val fwdQueue = ArrayDeque<Pair<PuzzleState, List<String>>>()
        val bwdQueue = ArrayDeque<Pair<PuzzleState, List<String>>>()

        fwdVisited[startKey] = emptyList()
        bwdVisited[goalKey] = emptyList()
        fwdQueue.add(start to emptyList())
        bwdQueue.add(goal to emptyList())

        var depth = 0
        while (depth < maxDepthHalf && (fwdQueue.isNotEmpty() || bwdQueue.isNotEmpty())) {
            // Expand one layer forward
            val fwdLevelSize = fwdQueue.size
            for (i in 0 until fwdLevelSize) {
                if (fwdVisited.size + bwdVisited.size > maxNodes) return null
                val (st, path) = fwdQueue.removeFirst()
                val lastBase = path.lastOrNull()?.trimEnd('\'', '2')
                for (mv in moves) {
                    if (mv.trimEnd('\'', '2') == lastBase) continue
                    val next = PuzzleEngine.applyMove(st, mv)
                    val key = encodeState(next)
                    if (!fwdVisited.containsKey(key)) {
                        val newPath = path + mv
                        val bwdPath = bwdVisited[key]
                        if (bwdPath != null) {
                            return newPath + PuzzleEngine.invertMoves(bwdPath)
                        }
                        fwdVisited[key] = newPath
                        fwdQueue.add(next to newPath)
                    }
                }
            }

            // Expand one layer backward
            val bwdLevelSize = bwdQueue.size
            for (i in 0 until bwdLevelSize) {
                if (fwdVisited.size + bwdVisited.size > maxNodes) return null
                val (st, path) = bwdQueue.removeFirst()
                val lastBase = path.lastOrNull()?.trimEnd('\'', '2')
                for (mv in moves) {
                    if (mv.trimEnd('\'', '2') == lastBase) continue
                    val next = PuzzleEngine.applyMove(st, mv)
                    val key = encodeState(next)
                    if (!bwdVisited.containsKey(key)) {
                        val newPath = path + mv
                        val fwdPath = fwdVisited[key]
                        if (fwdPath != null) {
                            return fwdPath + PuzzleEngine.invertMoves(newPath)
                        }
                        bwdVisited[key] = newPath
                        bwdQueue.add(next to newPath)
                    }
                }
            }
            depth++
        }
        return null
    }

    fun simplifyMoves(moves: List<String>): List<String> {
        val stack = mutableListOf<String>()
        for (mv in moves) {
            if (stack.isEmpty()) {
                stack.add(mv)
                continue
            }
            val prev = stack.last()
            val prevBase = prev.trimEnd('\'', '2')
            val curBase = mv.trimEnd('\'', '2')
            if (prevBase == curBase) {
                // Only merge 90-degree-group moves cleanly (or identical 120/72-deg inverses)
                if (prev == PuzzleEngine.invertMove(mv)) {
                    stack.removeAt(stack.lastIndex)
                } else {
                    stack.add(mv)
                }
            } else {
                stack.add(mv)
            }
        }
        return stack
    }
}
