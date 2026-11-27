package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.StickerBeige
import com.example.ui.theme.StickerBlue
import com.example.ui.theme.StickerEmpty
import com.example.ui.theme.StickerGreen
import com.example.ui.theme.StickerLightBlue
import com.example.ui.theme.StickerLime
import com.example.ui.theme.StickerOrange
import com.example.ui.theme.StickerPink
import com.example.ui.theme.StickerPurple
import com.example.ui.theme.StickerRed
import com.example.ui.theme.StickerTeal
import com.example.ui.theme.StickerWhite
import com.example.ui.theme.StickerYellow

enum class PuzzleCategory {
    CUBIC,
    OTHER
}

enum class CubicSubGroup(val titleTh: String) {
    STANDARD("มาตรฐาน (Standard)"),
    CUBOIDS("ทรงสี่เหลี่ยมผืนผ้า (Cuboids)"),
    SPECIAL("แบบพิเศษ (Special)")
}

enum class OtherSubGroup(val titleTh: String) {
    DODECAHEDRON("ทรงสิบสองหน้า (Dodecahedron)"),
    PYRAMID("ทรงพีระมิด (Pyramid)"),
    DIAGONAL("ทรงลูกบาศก์บิดแกนทแยง (Diagonal)")
}

enum class PuzzleType(
    val displayName: String,
    val subtitleTh: String,
    val category: PuzzleCategory,
    val cubicSubGroup: CubicSubGroup? = null,
    val otherSubGroup: OtherSubGroup? = null,
    val isFeatured: Boolean = false,
    val isVoid: Boolean = false,
    val nx: Int = 3,
    val ny: Int = 3,
    val nz: Int = 3
) {
    // Category 1: Cubic Puzzles
    CUBE_2X2(
        displayName = "2×2×2",
        subtitleTh = "พ็อกเก็ตคิวบ์",
        category = PuzzleCategory.CUBIC,
        cubicSubGroup = CubicSubGroup.STANDARD,
        nx = 2, ny = 2, nz = 2
    ),
    CUBE_3X3(
        displayName = "3×3×3",
        subtitleTh = "รูบิคมาตรฐาน",
        category = PuzzleCategory.CUBIC,
        cubicSubGroup = CubicSubGroup.STANDARD,
        isFeatured = true,
        nx = 3, ny = 3, nz = 3
    ),
    CUBE_4X4(
        displayName = "4×4×4",
        subtitleTh = "รูบิค 4 ชั้น",
        category = PuzzleCategory.CUBIC,
        cubicSubGroup = CubicSubGroup.STANDARD,
        nx = 4, ny = 4, nz = 4
    ),
    CUBE_5X5(
        displayName = "5×5×5",
        subtitleTh = "โปรเฟสเซอร์คิวบ์",
        category = PuzzleCategory.CUBIC,
        cubicSubGroup = CubicSubGroup.STANDARD,
        nx = 5, ny = 5, nz = 5
    ),
    CUBE_6X6(
        displayName = "6×6×6",
        subtitleTh = "วี-คิวบ์ 6",
        category = PuzzleCategory.CUBIC,
        cubicSubGroup = CubicSubGroup.STANDARD,
        nx = 6, ny = 6, nz = 6
    ),
    CUBOID_2X2X3(
        displayName = "2×2×3",
        subtitleTh = "ทาวเวอร์คิวบอยด์",
        category = PuzzleCategory.CUBIC,
        cubicSubGroup = CubicSubGroup.CUBOIDS,
        nx = 2, ny = 3, nz = 2
    ),
    CUBOID_3X2X1(
        displayName = "3×2×1",
        subtitleTh = "คิวบอยด์แบน",
        category = PuzzleCategory.CUBIC,
        cubicSubGroup = CubicSubGroup.CUBOIDS,
        nx = 3, ny = 2, nz = 1
    ),
    CUBOID_3X3X2(
        displayName = "3×3×2",
        subtitleTh = "โดมิโนคิวบ์",
        category = PuzzleCategory.CUBIC,
        cubicSubGroup = CubicSubGroup.CUBOIDS,
        nx = 3, ny = 2, nz = 3
    ),
    VOID_3X3(
        displayName = "3×3×3 Void",
        subtitleTh = "รูบิคแกนกลางกลวง",
        category = PuzzleCategory.CUBIC,
        cubicSubGroup = CubicSubGroup.SPECIAL,
        isVoid = true,
        nx = 3, ny = 3, nz = 3
    ),

    // Category 2: Other Puzzles
    MEGAMINX(
        displayName = "Megaminx",
        subtitleTh = "เมกะมิงซ์ 12 หน้า",
        category = PuzzleCategory.OTHER,
        otherSubGroup = OtherSubGroup.DODECAHEDRON
    ),
    KILOMINX(
        displayName = "Kilominx",
        subtitleTh = "คิโลมิงซ์ (2×2×12 หน้า)",
        category = PuzzleCategory.OTHER,
        otherSubGroup = OtherSubGroup.DODECAHEDRON
    ),
    KILOMINX_VOID(
        displayName = "Kilominx Void",
        subtitleTh = "คิโลมิงซ์แกนกลวง",
        category = PuzzleCategory.OTHER,
        otherSubGroup = OtherSubGroup.DODECAHEDRON,
        isVoid = true
    ),
    PYRAMINX(
        displayName = "Pyraminx",
        subtitleTh = "พีระมิงซ์ทรงสามเหลี่ยม",
        category = PuzzleCategory.OTHER,
        otherSubGroup = OtherSubGroup.PYRAMID,
        isFeatured = true
    ),
    SKEWB(
        displayName = "Skewb",
        subtitleTh = "สคิวบ์บิดแกนทแยง",
        category = PuzzleCategory.OTHER,
        otherSubGroup = OtherSubGroup.DIAGONAL
    ),
    IVY_CUBE(
        displayName = "Ivy Cube",
        subtitleTh = "ไอวีคิวบ์ใบไม้",
        category = PuzzleCategory.OTHER,
        otherSubGroup = OtherSubGroup.DIAGONAL
    ),
    DINO_CUBE(
        displayName = "Dino Cube",
        subtitleTh = "ไดโนคิวบ์ขอบตัดทแยง",
        category = PuzzleCategory.OTHER,
        otherSubGroup = OtherSubGroup.DIAGONAL
    );

    val isCubicGrid: Boolean
        get() = category == PuzzleCategory.CUBIC

    val paletteColors: List<StickerColor>
        get() = when (this) {
            MEGAMINX, KILOMINX, KILOMINX_VOID -> StickerColor.megaminxColors
            PYRAMINX -> StickerColor.pyraminxColors
            else -> StickerColor.standardColors
        }

    val faceLabels: List<String>
        get() = when (this) {
            PYRAMINX -> listOf("F (หน้า)", "L (ซ้าย)", "R (ขวา)", "D (ล่าง)")
            MEGAMINX, KILOMINX, KILOMINX_VOID -> listOf(
                "U (บน)", "F (หน้า)", "R (ขวาบน)", "BR (หลังขวา)",
                "BL (หลังซ้าย)", "L (ซ้ายบน)", "DR (ขวาล่าง)", "DBR (ล่างขวาหลัง)",
                "DB (ล่างหลัง)", "DBL (ล่างซ้ายหลัง)", "DL (ซ้ายล่าง)", "D (ล่าง)"
            )
            else -> listOf("U (บน)", "R (ขวา)", "F (หน้า)", "D (ล่าง)", "L (ซ้าย)", "B (หลัง)")
        }
}

enum class StickerColor(
    val id: Int,
    val color: Color,
    val thaiName: String,
    val code: Char
) {
    WHITE(0, StickerWhite, "ขาว", 'W'),
    RED(1, StickerRed, "แดง", 'R'),
    GREEN(2, StickerGreen, "เขียว", 'G'),
    YELLOW(3, StickerYellow, "เหลือง", 'Y'),
    ORANGE(4, StickerOrange, "ส้ม", 'O'),
    BLUE(5, StickerBlue, "น้ำเงิน", 'B'),
    PURPLE(6, StickerPurple, "ม่วง", 'P'),
    PINK(7, StickerPink, "ชมพู", 'K'),
    LIGHT_BLUE(8, StickerLightBlue, "ฟ้า", 'C'),
    LIME(9, StickerLime, "เขียวมะนาว", 'L'),
    BEIGE(10, StickerBeige, "ครีม", 'E'),
    TEAL(11, StickerTeal, "เขียวน้ำทะเล", 'T'),
    EMPTY(-1, StickerEmpty, "ว่าง", '.');

    companion object {
        val standardColors = listOf(WHITE, RED, GREEN, YELLOW, ORANGE, BLUE)
        val pyraminxColors = listOf(GREEN, RED, BLUE, YELLOW)
        val megaminxColors = listOf(
            WHITE, GREEN, RED, YELLOW, PURPLE, BLUE,
            ORANGE, LIGHT_BLUE, BEIGE, PINK, LIME, TEAL
        )
    }
}

data class PuzzleState(
    val type: PuzzleType,
    val faces: List<List<StickerColor>>
) {
    fun withSticker(faceIndex: Int, stickerIndex: Int, color: StickerColor): PuzzleState {
        val mutableFaces = faces.mapIndexed { idx, list ->
            if (idx == faceIndex) {
                list.toMutableList().apply { this[stickerIndex] = color }
            } else list
        }
        return copy(faces = mutableFaces)
    }

    fun isSolved(): Boolean {
        return faces.all { face ->
            val nonEmpty = face.filter { it != StickerColor.EMPTY }
            nonEmpty.isNotEmpty() && nonEmpty.all { it == nonEmpty.first() }
        } && faces.mapNotNull { f -> f.firstOrNull { it != StickerColor.EMPTY } }.distinct().size == faces.size
    }
}

data class ValidationResult(
    val isValid: Boolean,
    val messageTh: String
)

data class CubePattern(
    val id: Int,
    val nameTh: String,
    val nameEn: String,
    val categoryTh: String,
    val moves: List<String>
)
