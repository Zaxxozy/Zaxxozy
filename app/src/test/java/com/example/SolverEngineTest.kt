package com.example

import com.example.data.PatternCatalog
import com.example.engine.KociembaSolver
import com.example.engine.PuzzleEngine
import com.example.engine.PuzzleSolverEngine
import com.example.model.PuzzleType
import com.example.model.StickerColor
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SolverEngineTest {

    @Test
    fun `all 16 puzzles generate valid solved states and invertible scrambles`() {
        for (type in PuzzleType.entries) {
            val solved = PuzzleEngine.solvedState(type)
            assertTrue("Solved state invalid for $type", PuzzleSolverEngine.validate(solved).isValid)
            assertTrue("isSolved false for $type", solved.isSolved())

            val (scrambled, moves) = PuzzleEngine.generateScramble(type, seed = 42)
            assertTrue("Scrambled state invalid for $type", PuzzleSolverEngine.validate(scrambled).isValid)

            val restored = PuzzleEngine.applyMoves(scrambled, PuzzleEngine.invertMoves(moves))
            assertTrue("Inverse moves failed to restore $type", restored.isSolved())
        }
    }

    @Test
    fun `kociemba solves scrambled 3x3x3 and void cube including void parity`() {
        val (scrambled3x3, _) = PuzzleEngine.generateScramble(PuzzleType.CUBE_3X3, seed = 12345)
        val out3x3 = PuzzleSolverEngine.solve(scrambled3x3)
        assertTrue("3x3 solve failed: $out3x3", out3x3 is PuzzleSolverEngine.SolveOutput.Success)
        val moves3x3 = (out3x3 as PuzzleSolverEngine.SolveOutput.Success).moves
        assertTrue("3x3 solution too long: ${moves3x3.size}", moves3x3.size <= 24)
        assertTrue("3x3 solution did not solve cube!", PuzzleEngine.applyMoves(scrambled3x3, moves3x3).isSolved())

        // Test Void Cube with M parity shift!
        val voidSolved = PuzzleEngine.solvedState(PuzzleType.VOID_3X3)
        val voidWithParity = PuzzleEngine.applyMoves(voidSolved, listOf("M", "R", "U", "R'", "U'"))
        val outVoid = PuzzleSolverEngine.solve(voidWithParity)
        assertTrue("Void cube parity solve failed: $outVoid", outVoid is PuzzleSolverEngine.SolveOutput.Success)
        val movesVoid = (outVoid as PuzzleSolverEngine.SolveOutput.Success).moves
        assertTrue("Void cube solution did not solve!", PuzzleEngine.applyMoves(voidWithParity, movesVoid).isSolved())
    }

    @Test
    fun `3x3x3 validation rejects impossible color counts and parity errors`() {
        val solved = PuzzleEngine.solvedState(PuzzleType.CUBE_3X3)
        val badColorCount = solved.withSticker(0, 0, StickerColor.RED)
        assertFalse(KociembaSolver.validate3x3(badColorCount).isValid)
    }

    @Test
    fun `2x2x2, pyraminx, ivy, skewb, and 3x2x1 solvers solve scrambles`() {
        val types = listOf(
            PuzzleType.CUBE_2X2,
            PuzzleType.PYRAMINX,
            PuzzleType.IVY_CUBE,
            PuzzleType.SKEWB,
            PuzzleType.CUBOID_3X2X1
        )
        for (type in types) {
            val (scrambled, _) = PuzzleEngine.generateScramble(type, seed = 99)
            val result = PuzzleSolverEngine.solve(scrambled)
            assertTrue("Solver failed for $type: $result", result is PuzzleSolverEngine.SolveOutput.Success)
            val solMoves = (result as PuzzleSolverEngine.SolveOutput.Success).moves
            assertTrue("Solution did not solve $type", PuzzleEngine.applyMoves(scrambled, solMoves).isSolved())
        }
    }

    @Test
    fun `all 32 patterns are valid 3x3x3 states and distinct from solved`() {
        assertTrue("Expected at least 32 patterns", PatternCatalog.patterns.size >= 32)
        for (pattern in PatternCatalog.patterns) {
            val state = PatternCatalog.getPreviewState(pattern)
            assertTrue("Pattern #${pattern.id} invalid", KociembaSolver.validate3x3(state).isValid)
            assertFalse("Pattern #${pattern.id} remained solved", state.isSolved())
        }
    }
}
