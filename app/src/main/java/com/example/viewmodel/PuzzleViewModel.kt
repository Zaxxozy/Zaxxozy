package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PatternCatalog
import com.example.engine.PuzzleEngine
import com.example.engine.PuzzleSolverEngine
import com.example.model.CubePattern
import com.example.model.PuzzleState
import com.example.model.PuzzleType
import com.example.model.StickerColor
import com.example.model.ValidationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PuzzleUiState(
    val selectedType: PuzzleType = PuzzleType.CUBE_3X3,
    val puzzleState: PuzzleState = PuzzleEngine.solvedState(PuzzleType.CUBE_3X3),
    val selectedColor: StickerColor = StickerColor.WHITE,
    val validation: ValidationResult = ValidationResult(true, "โครงสร้าง 3×3×3 ถูกต้อง"),
    val scrambleMoves: List<String> = emptyList(),
    val isSolving: Boolean = false,
    val solveError: String? = null,
    // Player state
    val playerTitle: String = "",
    val playerSubtitle: String = "",
    val playerStartState: PuzzleState = PuzzleEngine.solvedState(PuzzleType.CUBE_3X3),
    val playerMoves: List<String> = emptyList(),
    val playerAlgorithm: String = ""
)

class PuzzleViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(PuzzleUiState())
    val uiState: StateFlow<PuzzleUiState> = _uiState.asStateFlow()

    fun selectPuzzle(type: PuzzleType) {
        val initial = PuzzleEngine.solvedState(type)
        val validation = PuzzleSolverEngine.validate(initial)
        _uiState.update {
            it.copy(
                selectedType = type,
                puzzleState = initial,
                selectedColor = type.paletteColors.first(),
                validation = validation,
                scrambleMoves = emptyList(),
                isSolving = false,
                solveError = null
            )
        }
    }

    fun selectColor(color: StickerColor) {
        _uiState.update { it.copy(selectedColor = color) }
    }

    fun paintSticker(faceIndex: Int, stickerIndex: Int) {
        val current = _uiState.value
        val updated = current.puzzleState.withSticker(faceIndex, stickerIndex, current.selectedColor)
        val validation = PuzzleSolverEngine.validate(updated)
        _uiState.update {
            it.copy(
                puzzleState = updated,
                validation = validation,
                solveError = null
            )
        }
    }

    fun applyCapturedFace(faceIndex: Int, colors: List<StickerColor>) {
        val current = _uiState.value
        val newFaces = current.puzzleState.faces.mapIndexed { idx, list ->
            if (idx == faceIndex && colors.size == list.size) colors else list
        }
        val updated = current.puzzleState.copy(faces = newFaces)
        val validation = PuzzleSolverEngine.validate(updated)
        _uiState.update {
            it.copy(
                puzzleState = updated,
                validation = validation,
                solveError = null
            )
        }
    }

    fun scrambleCurrentPuzzle() {
        val type = _uiState.value.selectedType
        val (scrambled, moves) = PuzzleEngine.generateScramble(type)
        val validation = PuzzleSolverEngine.validate(scrambled)
        _uiState.update {
            it.copy(
                puzzleState = scrambled,
                scrambleMoves = moves,
                validation = validation,
                solveError = null
            )
        }
    }

    fun resetToSolved() {
        val type = _uiState.value.selectedType
        val solved = PuzzleEngine.solvedState(type)
        _uiState.update {
            it.copy(
                puzzleState = solved,
                scrambleMoves = emptyList(),
                validation = PuzzleSolverEngine.validate(solved),
                solveError = null
            )
        }
    }

    fun clearToBlank() {
        val type = _uiState.value.selectedType
        val cleared = PuzzleEngine.clearedPaintState(type)
        _uiState.update {
            it.copy(
                puzzleState = cleared,
                scrambleMoves = emptyList(),
                validation = PuzzleSolverEngine.validate(cleared),
                solveError = null
            )
        }
    }

    fun solveCurrentPuzzle(onSolvedReady: () -> Unit) {
        val snapshot = _uiState.value
        if (snapshot.isSolving) return
        _uiState.update { it.copy(isSolving = true, solveError = null) }

        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                PuzzleSolverEngine.solve(
                    state = snapshot.puzzleState,
                    scrambleHistory = snapshot.scrambleMoves
                )
            }
            when (result) {
                is PuzzleSolverEngine.SolveOutput.Success -> {
                    _uiState.update {
                        it.copy(
                            isSolving = false,
                            solveError = null,
                            playerTitle = "วิธีแก้ ${snapshot.selectedType.displayName}",
                            playerSubtitle = if (result.moves.isEmpty()) "ลูกบาศก์เรียงเสร็จสมบูรณ์แล้ว"
                            else "${result.moves.size} ขั้นตอน • ${result.algorithmName}",
                            playerStartState = snapshot.puzzleState,
                            playerMoves = result.moves,
                            playerAlgorithm = result.algorithmName
                        )
                    }
                    onSolvedReady()
                }
                is PuzzleSolverEngine.SolveOutput.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSolving = false,
                            solveError = result.reasonTh
                        )
                    }
                }
            }
        }
    }

    fun openPatternPlayer(pattern: CubePattern) {
        val start = PuzzleEngine.solvedState(PuzzleType.CUBE_3X3)
        _uiState.update {
            it.copy(
                selectedType = PuzzleType.CUBE_3X3,
                playerTitle = "#${pattern.id} ${pattern.nameTh}",
                playerSubtitle = "${pattern.nameEn} • ${pattern.moves.size} ขั้นตอน (เริ่มจากสถานะเรียงเสร็จ)",
                playerStartState = start,
                playerMoves = pattern.moves,
                playerAlgorithm = "Pattern Simulator (3×3×3)"
            )
        }
    }
}
