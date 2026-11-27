package com.example.data

import com.example.engine.PuzzleEngine
import com.example.model.CubePattern
import com.example.model.PuzzleState
import com.example.model.PuzzleType

object PatternCatalog {

    private fun moves(str: String): List<String> =
        str.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }

    val patterns: List<CubePattern> = listOf(
        CubePattern(
            id = 1,
            nameTh = "ลายตารางหมากรุก",
            nameEn = "Checkerboard",
            categoryTh = "คลาสสิก",
            moves = moves("U2 D2 R2 L2 F2 B2")
        ),
        CubePattern(
            id = 2,
            nameTh = "ลูกบาศก์ซ้อนลูกบาศก์",
            nameEn = "Cube in a Cube",
            categoryTh = "ภาพลวงตา",
            moves = moves("F L F U' R U F2 L2 U' L' B D' B' L2 U")
        ),
        CubePattern(
            id = 3,
            nameTh = "ลูกบาศก์ซ้อน 3 ชั้น",
            nameEn = "Cube in a Cube in a Cube",
            categoryTh = "ภาพลวงตา",
            moves = moves("U' L' U' F' R2 B' R F U B2 U B' L U' F U R F'")
        ),
        CubePattern(
            id = 4,
            nameTh = "ลายกากบาท 6 ด้าน",
            nameEn = "Cross (6-Cross)",
            categoryTh = "เรขาคณิต",
            moves = moves("U F B' L2 U2 L2 F' B U2 L2 U")
        ),
        CubePattern(
            id = 5,
            nameTh = "ลายงูอนาคอนดา",
            nameEn = "Anaconda",
            categoryTh = "ลายงู",
            moves = moves("L U B' U' R L' B R' F B' D R D' F'")
        ),
        CubePattern(
            id = 6,
            nameTh = "ลายงูหลาม",
            nameEn = "Python",
            categoryTh = "ลายงู",
            moves = moves("F2 R' B' U R' L F' L F' B D' R B L2")
        ),
        CubePattern(
            id = 7,
            nameTh = "ลายจุด 6 ด้าน",
            nameEn = "Six Spots",
            categoryTh = "คลาสสิก",
            moves = moves("U D' R L' F B' U D'")
        ),
        CubePattern(
            id = 8,
            nameTh = "ลายเกลียวทวิสเตอร์",
            nameEn = "Twister",
            categoryTh = "ภาพลวงตา",
            moves = moves("F R' U L F' L' F U' R U L' U' L F'")
        ),
        CubePattern(
            id = 9,
            nameTh = "ลายบวกลบ",
            nameEn = "Plus Minus",
            categoryTh = "เรขาคณิต",
            moves = moves("U2 R2 L2 U2 R2 L2")
        ),
        CubePattern(
            id = 10,
            nameTh = "ลายตัวต่อเตตริส",
            nameEn = "Tetris",
            categoryTh = "เรขาคณิต",
            moves = moves("L R F B U' D' L' R'")
        ),
        CubePattern(
            id = 11,
            nameTh = "ลายก้นหอย",
            nameEn = "Spiral",
            categoryTh = "ภาพลวงตา",
            moves = moves("L' B' D U R U' R' D2 R2 D L D' L' R' F U")
        ),
        CubePattern(
            id = 12,
            nameTh = "ลายทางสลับสี",
            nameEn = "Stripes",
            categoryTh = "คลาสสิก",
            moves = moves("F U F R L2 B D' R D2 L D' B R2 L F U F")
        ),
        CubePattern(
            id = 13,
            nameTh = "ลายทางแนวตั้ง",
            nameEn = "Vertical Stripes",
            categoryTh = "คลาสสิก",
            moves = moves("F2 U2 F2 U2 F2 U2 R2 L2")
        ),
        CubePattern(
            id = 14,
            nameTh = "กากบาท 4 ด้าน",
            nameEn = "Four Crosses",
            categoryTh = "เรขาคณิต",
            moves = moves("U2 R2 L2 F2 B2 D2 L2 R2 F2 B2")
        ),
        CubePattern(
            id = 15,
            nameTh = "ลายตัว T 6 ด้าน",
            nameEn = "Six Ts",
            categoryTh = "เรขาคณิต",
            moves = moves("F2 R2 U2 F' B D2 L2 F B")
        ),
        CubePattern(
            id = 16,
            nameTh = "กล่องของขวัญ",
            nameEn = "Gift Box",
            categoryTh = "คลาสสิก",
            moves = moves("U B2 R2 B2 L2 F2 R2 D' F2 L2 B F' L F2 D U' R2 F' L' R'")
        ),
        CubePattern(
            id = 17,
            nameTh = "ขั้นบันได",
            nameEn = "Staircase",
            categoryTh = "ภาพลวงตา",
            moves = moves("L2 F2 D' L2 B2 D' U' R2 B2 U' L' B2 L D L' B D' U'")
        ),
        CubePattern(
            id = 18,
            nameTh = "ยอดเขาคู่",
            nameEn = "Twin Peaks",
            categoryTh = "ภาพลวงตา",
            moves = moves("U L2 D' B F' L2 B' F D' R2 U' F' U' L2 U F")
        ),
        CubePattern(
            id = 19,
            nameTh = "สลับมุม 4 ด้าน",
            nameEn = "Corner Twist",
            categoryTh = "เรขาคณิต",
            moves = moves("U' R2 L2 F2 B2 U' R L F B' U F2 D2 R2 L2 F2 U2 F2 U' F2")
        ),
        CubePattern(
            id = 20,
            nameTh = "งูแบล็กแมมบา",
            nameEn = "Black Mamba",
            categoryTh = "ลายงู",
            moves = moves("R D L F' R L' D R' U D' B U' R' D'")
        ),
        CubePattern(
            id = 21,
            nameTh = "งูกรีนแมมบา",
            nameEn = "Green Mamba",
            categoryTh = "ลายงู",
            moves = moves("R D R F R' F' B D R' U' B' U D2")
        ),
        CubePattern(
            id = 22,
            nameTh = "ลวดลายเลื่อนศูนย์",
            nameEn = "Displaced Motif",
            categoryTh = "ภาพลวงตา",
            moves = moves("L2 B2 D' B2 D L2 U R2 D R2 B U R' F2 R U' B' U'")
        ),
        CubePattern(
            id = 23,
            nameTh = "ระเบียบในความวุ่นวาย",
            nameEn = "Order in Chaos",
            categoryTh = "เรขาคณิต",
            moves = moves("B L2 B' U2 B F2 U L U' B U' R' F' R U'")
        ),
        CubePattern(
            id = 24,
            nameTh = "ตารางไขว้",
            nameEn = "Crosshatch",
            categoryTh = "คลาสสิก",
            moves = moves("U' D R' L F' B U' D R' L F' B")
        ),
        CubePattern(
            id = 25,
            nameTh = "ลายเส้นลวด",
            nameEn = "Wire",
            categoryTh = "เรขาคณิต",
            moves = moves("R L F B R L F B R L F B U2 D2")
        ),
        CubePattern(
            id = 26,
            nameTh = "ลายดอกไม้ 6 ด้าน",
            nameEn = "Flower / Daisy",
            categoryTh = "คลาสสิก",
            moves = moves("E M E' M'")
        ),
        CubePattern(
            id = 27,
            nameTh = "หมากรุกซ้อนลูกบาศก์",
            nameEn = "Checkerboard in Cube",
            categoryTh = "ภาพลวงตา",
            moves = moves("B D F' B' D L2 U L U' B D' R B R D' R L' F U2 D")
        ),
        CubePattern(
            id = 28,
            nameTh = "ลายเสาหิน",
            nameEn = "Pillar",
            categoryTh = "เรขาคณิต",
            moves = moves("M2 S2")
        ),
        CubePattern(
            id = 29,
            nameTh = "ลายซิกแซก",
            nameEn = "Zigzag",
            categoryTh = "ลายงู",
            moves = moves("R L B F R L B F R L B F")
        ),
        CubePattern(
            id = 30,
            nameTh = "ธงยูเนียนแจ็ก",
            nameEn = "Union Jack",
            categoryTh = "เรขาคณิต",
            moves = moves("U F B' L2 U2 L2 F' B U2 L2 U R2 L2 F2 B2 U2 D2")
        ),
        CubePattern(
            id = 31,
            nameTh = "วงแหวนสลับสี",
            nameEn = "Exchanged Rings",
            categoryTh = "ภาพลวงตา",
            moves = moves("B' U' B' L' D B U D2 B U L D' L' U' L2 D")
        ),
        CubePattern(
            id = 32,
            nameTh = "ซูเปอร์ฟลิป (กลับขอบทุกชิ้น)",
            nameEn = "Superflip",
            categoryTh = "ตำนาน",
            moves = moves("U R2 F B R B2 R U2 L B2 R U' D' R2 F R' L B2 U2 F2")
        )
    )

    private val previewCache = mutableMapOf<Int, PuzzleState>()

    fun getPreviewState(pattern: CubePattern): PuzzleState {
        return previewCache.getOrPut(pattern.id) {
            PuzzleEngine.applyMoves(PuzzleEngine.solvedState(PuzzleType.CUBE_3X3), pattern.moves)
        }
    }
}
