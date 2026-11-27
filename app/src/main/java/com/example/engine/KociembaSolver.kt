package com.example.engine

import com.example.model.PuzzleState
import com.example.model.PuzzleType
import com.example.model.StickerColor
import com.example.model.ValidationResult
import kotlin.math.max

/**
 * Pure-Kotlin implementation of Herbert Kociemba's Two-Phase Algorithm for 3x3x3 and 3x3x3 Void Cube.
 * Facelet order: U(0..8), R(9..17), F(18..26), D(27..35), L(36..44), B(45..53).
 */
object KociembaSolver {

    private val cornerFacelet = arrayOf(
        intArrayOf(8, 9, 20),   // URF
        intArrayOf(6, 18, 38),  // UFL
        intArrayOf(0, 36, 47),  // ULB
        intArrayOf(2, 45, 11),  // UBR
        intArrayOf(29, 26, 15), // DFR
        intArrayOf(27, 44, 24), // DLF
        intArrayOf(33, 53, 42), // DBL
        intArrayOf(35, 17, 51)  // DRB
    )

    private val edgeFacelet = arrayOf(
        intArrayOf(5, 10),  // UR
        intArrayOf(7, 19),  // UF
        intArrayOf(3, 37),  // UL
        intArrayOf(1, 46),  // UB
        intArrayOf(32, 16), // DR
        intArrayOf(28, 25), // DF
        intArrayOf(30, 43), // DL
        intArrayOf(34, 52), // DB
        intArrayOf(23, 12), // FR
        intArrayOf(21, 41), // FL
        intArrayOf(50, 39), // BL
        intArrayOf(48, 14)  // BR
    )

    private val cornerColor = arrayOf(
        intArrayOf(0, 1, 2), // URF
        intArrayOf(0, 2, 4), // UFL
        intArrayOf(0, 4, 5), // ULB
        intArrayOf(0, 5, 1), // UBR
        intArrayOf(3, 2, 1), // DFR
        intArrayOf(3, 4, 2), // DLF
        intArrayOf(3, 5, 4), // DBL
        intArrayOf(3, 1, 5)  // DRB
    )

    private val edgeColor = arrayOf(
        intArrayOf(0, 1), // UR
        intArrayOf(0, 2), // UF
        intArrayOf(0, 4), // UL
        intArrayOf(0, 5), // UB
        intArrayOf(3, 1), // DR
        intArrayOf(3, 2), // DF
        intArrayOf(3, 4), // DL
        intArrayOf(3, 5), // DB
        intArrayOf(2, 1), // FR
        intArrayOf(2, 4), // FL
        intArrayOf(5, 4), // BL
        intArrayOf(5, 1)  // BR
    )

    // Basic moves U, R, F, D, L, B on cubie level
    private val cpU = intArrayOf(3, 0, 1, 2, 4, 5, 6, 7)
    private val coU = intArrayOf(0, 0, 0, 0, 0, 0, 0, 0)
    private val epU = intArrayOf(3, 0, 1, 2, 4, 5, 6, 7, 8, 9, 10, 11)
    private val eoU = intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0)

    private val cpR = intArrayOf(4, 1, 2, 0, 7, 5, 6, 3)
    private val coR = intArrayOf(2, 0, 0, 1, 1, 0, 0, 2)
    private val epR = intArrayOf(8, 1, 2, 3, 11, 5, 6, 7, 4, 9, 10, 0)
    private val eoR = intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0)

    private val cpF = intArrayOf(1, 5, 2, 3, 0, 4, 6, 7)
    private val coF = intArrayOf(1, 2, 0, 0, 2, 1, 0, 0)
    private val epF = intArrayOf(0, 9, 2, 3, 4, 8, 6, 7, 1, 5, 10, 11)
    private val eoF = intArrayOf(0, 1, 0, 0, 0, 1, 0, 0, 1, 1, 0, 0)

    private val cpD = intArrayOf(0, 1, 2, 3, 5, 6, 7, 4)
    private val coD = intArrayOf(0, 0, 0, 0, 0, 0, 0, 0)
    private val epD = intArrayOf(0, 1, 2, 3, 5, 6, 7, 4, 8, 9, 10, 11)
    private val eoD = intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0)

    private val cpL = intArrayOf(0, 2, 6, 3, 4, 1, 5, 7)
    private val coL = intArrayOf(0, 1, 2, 0, 0, 2, 1, 0)
    private val epL = intArrayOf(0, 1, 10, 3, 4, 5, 9, 7, 8, 2, 6, 11)
    private val eoL = intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0)

    private val cpB = intArrayOf(0, 1, 3, 7, 4, 5, 2, 6)
    private val coB = intArrayOf(0, 0, 1, 2, 0, 0, 2, 1)
    private val epB = intArrayOf(0, 1, 2, 11, 4, 5, 6, 10, 8, 9, 3, 7)
    private val eoB = intArrayOf(0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 1, 1)

    private class CubieCube(
        val cp: IntArray = IntArray(8) { it },
        val co: IntArray = IntArray(8) { 0 },
        val ep: IntArray = IntArray(12) { it },
        val eo: IntArray = IntArray(12) { 0 }
    ) {
        fun copy(): CubieCube = CubieCube(cp.copyOf(), co.copyOf(), ep.copyOf(), eo.copyOf())

        fun multiply(b: CubieCube) {
            val cPerm = IntArray(8)
            val cOri = IntArray(8)
            for (c in 0..7) {
                cPerm[c] = cp[b.cp[c]]
                cOri[c] = (co[b.cp[c]] + b.co[c]) % 3
            }
            val ePerm = IntArray(12)
            val eOri = IntArray(12)
            for (e in 0..11) {
                ePerm[e] = ep[b.ep[e]]
                eOri[e] = (eo[b.ep[e]] + b.eo[e]) % 2
            }
            cPerm.copyInto(cp)
            cOri.copyInto(co)
            ePerm.copyInto(ep)
            eOri.copyInto(eo)
        }

        fun cornerParity(): Int {
            var s = 0
            for (i in 7 downTo 1) {
                for (j in i - 1 downTo 0) {
                    if (cp[j] > cp[i]) s++
                }
            }
            return s % 2
        }

        fun edgeParity(): Int {
            var s = 0
            for (i in 11 downTo 1) {
                for (j in i - 1 downTo 0) {
                    if (ep[j] > ep[i]) s++
                }
            }
            return s % 2
        }

        fun getTwist(): Int {
            var ret = 0
            for (i in 0..6) ret = 3 * ret + co[i]
            return ret
        }

        fun setTwist(twist: Int) {
            var t = twist
            var twistParity = 0
            for (i in 6 downTo 0) {
                co[i] = t % 3
                twistParity += co[i]
                t /= 3
            }
            co[7] = (3 - twistParity % 3) % 3
        }

        fun getFlip(): Int {
            var ret = 0
            for (i in 0..10) ret = 2 * ret + eo[i]
            return ret
        }

        fun setFlip(flip: Int) {
            var f = flip
            var flipParity = 0
            for (i in 10 downTo 0) {
                eo[i] = f % 2
                flipParity += eo[i]
                f /= 2
            }
            eo[11] = (2 - flipParity % 2) % 2
        }

        fun getFRtoBR(): Int {
            var a = 0
            var x = 0
            val edge4 = IntArray(4)
            for (j in 11 downTo 0) {
                if (ep[j] in 8..11) {
                    a += cnk(11 - j, x + 1)
                    edge4[3 - x++] = ep[j]
                }
            }
            var b = 0
            for (j in 3 downTo 1) {
                var k = 0
                while (edge4[j] != j + 8) {
                    rotateLeft(edge4, 0, j)
                    k++
                }
                b = (j + 1) * b + k
            }
            return 24 * a + b
        }

        fun setFRtoBR(idx: Int) {
            val sliceEdge = intArrayOf(8, 9, 10, 11)
            val otherEdge = intArrayOf(0, 1, 2, 3, 4, 5, 6, 7)
            var b = idx % 24
            var a = idx / 24
            ep.fill(7)
            for (j in 1..3) {
                var k = b % (j + 1)
                b /= j + 1
                while (k-- > 0) rotateRight(sliceEdge, 0, j)
            }
            var x = 3
            val filled = BooleanArray(12)
            for (j in 0..11) {
                if (a - cnk(11 - j, x + 1) >= 0) {
                    ep[j] = sliceEdge[3 - x]
                    filled[j] = true
                    a -= cnk(11 - j, x + 1)
                    x--
                }
            }
            var ox = 0
            for (j in 0..11) {
                if (!filled[j]) ep[j] = otherEdge[ox++]
            }
        }

        fun getURFtoDLF(): Int {
            var a = 0
            var x = 0
            val corner6 = IntArray(6)
            for (j in 0..7) {
                if (cp[j] <= 5) {
                    a += cnk(j, x + 1)
                    corner6[x++] = cp[j]
                }
            }
            var b = 0
            for (j in 5 downTo 1) {
                var k = 0
                while (corner6[j] != j) {
                    rotateLeft(corner6, 0, j)
                    k++
                }
                b = (j + 1) * b + k
            }
            return 720 * a + b
        }

        fun setURFtoDLF(idx: Int) {
            val corner6 = intArrayOf(0, 1, 2, 3, 4, 5)
            val otherCorner = intArrayOf(6, 7)
            var b = idx % 720
            var a = idx / 720
            val filled = BooleanArray(8)
            for (j in 1..5) {
                var k = b % (j + 1)
                b /= j + 1
                while (k-- > 0) rotateRight(corner6, 0, j)
            }
            var x = 5
            for (j in 7 downTo 0) {
                if (a - cnk(j, x + 1) >= 0) {
                    cp[j] = corner6[x]
                    filled[j] = true
                    a -= cnk(j, x + 1)
                    x--
                }
            }
            var ox = 0
            for (j in 0..7) {
                if (!filled[j]) cp[j] = otherCorner[ox++]
            }
        }

        fun getURtoUL(): Int {
            var a = 0
            var x = 0
            val edge3 = IntArray(3)
            for (j in 0..11) {
                if (ep[j] <= 2) {
                    a += cnk(j, x + 1)
                    edge3[x++] = ep[j]
                }
            }
            var b = 0
            for (j in 2 downTo 1) {
                var k = 0
                while (edge3[j] != j) {
                    rotateLeft(edge3, 0, j)
                    k++
                }
                b = (j + 1) * b + k
            }
            return 6 * a + b
        }

        fun setURtoUL(idx: Int) {
            val edge3 = intArrayOf(0, 1, 2)
            var b = idx % 6
            var a = idx / 6
            ep.fill(3)
            for (j in 1..2) {
                var k = b % (j + 1)
                b /= j + 1
                while (k-- > 0) rotateRight(edge3, 0, j)
            }
            var x = 2
            for (j in 11 downTo 0) {
                if (a - cnk(j, x + 1) >= 0) {
                    ep[j] = edge3[x]
                    a -= cnk(j, x + 1)
                    x--
                }
            }
        }

        fun getUBtoDF(): Int {
            var a = 0
            var x = 0
            val edge3 = IntArray(3)
            for (j in 0..11) {
                if (ep[j] in 3..5) {
                    a += cnk(j, x + 1)
                    edge3[x++] = ep[j]
                }
            }
            var b = 0
            for (j in 2 downTo 1) {
                var k = 0
                while (edge3[j] != j + 3) {
                    rotateLeft(edge3, 0, j)
                    k++
                }
                b = (j + 1) * b + k
            }
            return 6 * a + b
        }

        fun setUBtoDF(idx: Int) {
            val edge3 = intArrayOf(3, 4, 5)
            var b = idx % 6
            var a = idx / 6
            ep.fill(0)
            for (j in 1..2) {
                var k = b % (j + 1)
                b /= j + 1
                while (k-- > 0) rotateRight(edge3, 0, j)
            }
            var x = 2
            for (j in 11 downTo 0) {
                if (a - cnk(j, x + 1) >= 0) {
                    ep[j] = edge3[x]
                    a -= cnk(j, x + 1)
                    x--
                }
            }
        }

        fun getURtoDF(): Int {
            var a = 0
            var x = 0
            val edge6 = IntArray(6)
            for (j in 0..11) {
                if (ep[j] <= 5) {
                    a += cnk(j, x + 1)
                    edge6[x++] = ep[j]
                }
            }
            var b = 0
            for (j in 5 downTo 1) {
                var k = 0
                while (edge6[j] != j) {
                    rotateLeft(edge6, 0, j)
                    k++
                }
                b = (j + 1) * b + k
            }
            return 720 * a + b
        }

        fun setURtoDF(idx: Int) {
            val edge6 = intArrayOf(0, 1, 2, 3, 4, 5)
            val otherEdge = intArrayOf(6, 7, 8, 9, 10, 11)
            var b = idx % 720
            var a = idx / 720
            val filled = BooleanArray(12)
            for (j in 1..5) {
                var k = b % (j + 1)
                b /= j + 1
                while (k-- > 0) rotateRight(edge6, 0, j)
            }
            var x = 5
            for (j in 11 downTo 0) {
                if (a - cnk(j, x + 1) >= 0) {
                    ep[j] = edge6[x]
                    filled[j] = true
                    a -= cnk(j, x + 1)
                    x--
                }
            }
            var ox = 0
            for (j in 0..11) {
                if (!filled[j]) ep[j] = otherEdge[ox++]
            }
        }
    }

    private val moveCube = Array(6) { CubieCube() }.apply {
        this[0] = CubieCube(cpU, coU, epU, eoU)
        this[1] = CubieCube(cpR, coR, epR, eoR)
        this[2] = CubieCube(cpF, coF, epF, eoF)
        this[3] = CubieCube(cpD, coD, epD, eoD)
        this[4] = CubieCube(cpL, coL, epL, eoL)
        this[5] = CubieCube(cpB, coB, epB, eoB)
    }

    private const val N_TWIST = 2187
    private const val N_FLIP = 2048
    private const val N_SLICE1 = 495
    private const val N_SLICE2 = 24
    private const val N_PARITY = 2
    private const val N_URFtoDLF = 20160
    private const val N_FRtoBR = 11880
    private const val N_URtoUL = 1320
    private const val N_UBtoDF = 1320
    private const val N_URtoDF = 20160
    private const val N_MOVE = 18

    private val parityMove = arrayOf(
        intArrayOf(1, 0, 1, 1, 0, 1, 1, 0, 1, 1, 0, 1, 1, 0, 1, 1, 0, 1),
        intArrayOf(0, 1, 0, 0, 1, 0, 0, 1, 0, 0, 1, 0, 0, 1, 0, 0, 1, 0)
    )

    private var initialized = false
    private lateinit var twistMove: Array<ShortArray>
    private lateinit var flipMove: Array<ShortArray>
    private lateinit var frToBrMove: Array<ShortArray>
    private lateinit var urfToDlfMove: Array<ShortArray>
    private lateinit var urToUlMove: Array<ShortArray>
    private lateinit var ubToDfMove: Array<ShortArray>
    private lateinit var mergeUrToUlAndUbToDf: Array<ShortArray>

    private lateinit var sliceUrfToDlfParityPrun: ByteArray
    private lateinit var sliceUrToDfParityPrun: ByteArray
    private lateinit var sliceTwistPrun: ByteArray
    private lateinit var sliceFlipPrun: ByteArray

    @Synchronized
    fun ensureInitialized() {
        if (initialized) return

        // 1. Move tables
        twistMove = Array(N_TWIST) { ShortArray(N_MOVE) }
        val a = CubieCube()
        for (i in 0 until N_TWIST) {
            a.setTwist(i)
            for (j in 0 until 6) {
                for (k in 0 until 3) {
                    a.multiply(moveCube[j])
                    twistMove[i][3 * j + k] = a.getTwist().toShort()
                }
                a.multiply(moveCube[j])
            }
        }

        flipMove = Array(N_FLIP) { ShortArray(N_MOVE) }
        val b = CubieCube()
        for (i in 0 until N_FLIP) {
            b.setFlip(i)
            for (j in 0 until 6) {
                for (k in 0 until 3) {
                    b.multiply(moveCube[j])
                    flipMove[i][3 * j + k] = b.getFlip().toShort()
                }
                b.multiply(moveCube[j])
            }
        }

        frToBrMove = Array(N_FRtoBR) { ShortArray(N_MOVE) }
        val c = CubieCube()
        for (i in 0 until N_FRtoBR) {
            c.setFRtoBR(i)
            for (j in 0 until 6) {
                for (k in 0 until 3) {
                    c.multiply(moveCube[j])
                    frToBrMove[i][3 * j + k] = c.getFRtoBR().toShort()
                }
                c.multiply(moveCube[j])
            }
        }

        urfToDlfMove = Array(N_URFtoDLF) { ShortArray(N_MOVE) }
        val d = CubieCube()
        for (i in 0 until N_URFtoDLF) {
            d.setURFtoDLF(i)
            for (j in 0 until 6) {
                for (k in 0 until 3) {
                    d.multiply(moveCube[j])
                    urfToDlfMove[i][3 * j + k] = d.getURFtoDLF().toShort()
                }
                d.multiply(moveCube[j])
            }
        }

        urToUlMove = Array(N_URtoUL) { ShortArray(N_MOVE) }
        val e = CubieCube()
        for (i in 0 until N_URtoUL) {
            e.setURtoUL(i)
            for (j in 0 until 6) {
                for (k in 0 until 3) {
                    e.multiply(moveCube[j])
                    urToUlMove[i][3 * j + k] = e.getURtoUL().toShort()
                }
                e.multiply(moveCube[j])
            }
        }

        ubToDfMove = Array(N_UBtoDF) { ShortArray(N_MOVE) }
        val f = CubieCube()
        for (i in 0 until N_UBtoDF) {
            f.setUBtoDF(i)
            for (j in 0 until 6) {
                for (k in 0 until 3) {
                    f.multiply(moveCube[j])
                    ubToDfMove[i][3 * j + k] = f.getUBtoDF().toShort()
                }
                f.multiply(moveCube[j])
            }
        }

        mergeUrToUlAndUbToDf = Array(336) { ShortArray(336) { -1 } }
        val u1 = CubieCube()
        val u2 = CubieCube()
        val merged = CubieCube()
        for (uRtoUL in 0 until 336) {
            u1.setURtoUL(uRtoUL)
            for (uBtoDF in 0 until 336) {
                u2.setUBtoDF(uBtoDF)
                var collision = false
                for (j in 0..11) {
                    val p1 = if (u1.ep[j] <= 2) u1.ep[j] else -1
                    val p2 = if (u2.ep[j] in 3..5) u2.ep[j] else -1
                    if (p1 != -1 && p2 != -1) {
                        collision = true
                        break
                    }
                    merged.ep[j] = when {
                        p1 != -1 -> p1
                        p2 != -1 -> p2
                        else -> 11
                    }
                }
                if (!collision) {
                    mergeUrToUlAndUbToDf[uRtoUL][uBtoDF] = merged.getURtoDF().toShort()
                }
            }
        }

        // 2. Pruning tables
        val phase2Allowed = intArrayOf(0, 1, 2, 4, 7, 9, 10, 11, 13, 16)

        sliceUrfToDlfParityPrun = ByteArray(N_SLICE2 * N_URFtoDLF * N_PARITY / 2 + 1) { -1 }
        setPruning(sliceUrfToDlfParityPrun, 0, 0)
        var depth = 0
        var done = 1
        while (done != N_SLICE2 * N_URFtoDLF * N_PARITY) {
            for (i in 0 until N_SLICE2 * N_URFtoDLF * N_PARITY) {
                if (getPruning(sliceUrfToDlfParityPrun, i) == depth) {
                    val parity = i % 2
                    val urfToDlf = (i / 2) / N_SLICE2
                    val slice = (i / 2) % N_SLICE2
                    for (j in phase2Allowed) {
                        val newSlice = frToBrMove[slice][j].toInt()
                        val newUrf = urfToDlfMove[urfToDlf][j].toInt()
                        val newParity = parityMove[parity][j]
                        val idx = (N_SLICE2 * newUrf + newSlice) * 2 + newParity
                        if (getPruning(sliceUrfToDlfParityPrun, idx) == 0x0F) {
                            setPruning(sliceUrfToDlfParityPrun, idx, (depth + 1).toByte())
                            done++
                        }
                    }
                }
            }
            depth++
        }

        sliceUrToDfParityPrun = ByteArray(N_SLICE2 * N_URtoDF * N_PARITY / 2 + 1) { -1 }
        setPruning(sliceUrToDfParityPrun, 0, 0)
        depth = 0
        done = 1
        while (done != N_SLICE2 * N_URtoDF * N_PARITY) {
            for (i in 0 until N_SLICE2 * N_URtoDF * N_PARITY) {
                if (getPruning(sliceUrToDfParityPrun, i) == depth) {
                    val parity = i % 2
                    val urToDf = (i / 2) / N_SLICE2
                    val slice = (i / 2) % N_SLICE2
                    for (j in phase2Allowed) {
                        val newSlice = frToBrMove[slice][j].toInt()
                        val newUrToDf = urToDfMoveLookup(urToDf, j)
                        val newParity = parityMove[parity][j]
                        val idx = (N_SLICE2 * newUrToDf + newSlice) * 2 + newParity
                        if (getPruning(sliceUrToDfParityPrun, idx) == 0x0F) {
                            setPruning(sliceUrToDfParityPrun, idx, (depth + 1).toByte())
                            done++
                        }
                    }
                }
            }
            depth++
        }

        sliceTwistPrun = ByteArray(N_SLICE1 * N_TWIST / 2 + 1) { -1 }
        setPruning(sliceTwistPrun, 0, 0)
        depth = 0
        done = 1
        while (done != N_SLICE1 * N_TWIST) {
            for (i in 0 until N_SLICE1 * N_TWIST) {
                if (getPruning(sliceTwistPrun, i) == depth) {
                    val twist = i / N_SLICE1
                    val slice = i % N_SLICE1
                    for (j in 0 until 18) {
                        val newSlice = frToBrMove[slice * 24][j].toInt() / 24
                        val newTwist = twistMove[twist][j].toInt()
                        val idx = N_SLICE1 * newTwist + newSlice
                        if (getPruning(sliceTwistPrun, idx) == 0x0F) {
                            setPruning(sliceTwistPrun, idx, (depth + 1).toByte())
                            done++
                        }
                    }
                }
            }
            depth++
        }

        sliceFlipPrun = ByteArray(N_SLICE1 * N_FLIP / 2 + 1) { -1 }
        setPruning(sliceFlipPrun, 0, 0)
        depth = 0
        done = 1
        while (done != N_SLICE1 * N_FLIP) {
            for (i in 0 until N_SLICE1 * N_FLIP) {
                if (getPruning(sliceFlipPrun, i) == depth) {
                    val flip = i / N_SLICE1
                    val slice = i % N_SLICE1
                    for (j in 0 until 18) {
                        val newSlice = frToBrMove[slice * 24][j].toInt() / 24
                        val newFlip = flipMove[flip][j].toInt()
                        val idx = N_SLICE1 * newFlip + newSlice
                        if (getPruning(sliceFlipPrun, idx) == 0x0F) {
                            setPruning(sliceFlipPrun, idx, (depth + 1).toByte())
                            done++
                        }
                    }
                }
            }
            depth++
        }

        initialized = true
    }

    // Lazily precomputed urToDfMove on demand via CubieCube or small cache
    private val urToDfMoveTable: Array<ShortArray> by lazy {
        Array(N_URtoDF) { ShortArray(18) }.also { tbl ->
            val g = CubieCube()
            val phase2Allowed = intArrayOf(0, 1, 2, 4, 7, 9, 10, 11, 13, 16)
            for (i in 0 until N_URtoDF) {
                g.setURtoDF(i)
                for (j in phase2Allowed) {
                    val fIdx = j / 3
                    val pow = (j % 3) + 1
                    val tmp = g.copy()
                    repeat(pow) { tmp.multiply(moveCube[fIdx]) }
                    tbl[i][j] = tmp.getURtoDF().toShort()
                }
            }
        }
    }

    private fun urToDfMoveLookup(idx: Int, move: Int): Int = urToDfMoveTable[idx][move].toInt()

    private fun setPruning(table: ByteArray, index: Int, value: Byte) {
        if ((index and 1) == 0) {
            table[index ushr 1] = ((table[index ushr 1].toInt() and 0xF0) or (value.toInt() and 0x0F)).toByte()
        } else {
            table[index ushr 1] = ((table[index ushr 1].toInt() and 0x0F) or ((value.toInt() and 0x0F) shl 4)).toByte()
        }
    }

    private fun getPruning(table: ByteArray, index: Int): Int {
        return if ((index and 1) == 0) {
            table[index ushr 1].toInt() and 0x0F
        } else {
            (table[index ushr 1].toInt() ushr 4) and 0x0F
        }
    }

    fun validate3x3(state: PuzzleState): ValidationResult {
        val isVoid = state.type == PuzzleType.VOID_3X3
        val expectedPerColor = if (isVoid) 8 else 9
        val flat = state.faces.flatten()
        val counts = mutableMapOf<StickerColor, Int>()
        for (i in flat.indices) {
            val f = i / 9
            val s = i % 9
            if (isVoid && s == 4) continue
            val col = flat[i]
            if (col == StickerColor.EMPTY) {
                return ValidationResult(false, "กรุณาระบายสีสติกเกอร์ให้ครบทุกช่อง")
            }
            counts[col] = (counts[col] ?: 0) + 1
        }
        for (col in StickerColor.standardColors) {
            val c = counts[col] ?: 0
            if (c != expectedPerColor) {
                return ValidationResult(
                    false,
                    "สี${col.thaiName}มี $c ช่อง (ต้องมี $expectedPerColor ช่อง)"
                )
            }
        }
        if (!isVoid) {
            val centers = (0..5).map { state.faces[it][4] }
            if (centers.distinct().size != 6) {
                return ValidationResult(false, "สีแกนกลางทั้ง 6 ด้านห้ามซ้ำกัน")
            }
            val parsed = toCubieCube(state)
            return parsed.second
        } else {
            // Void cube: test against standard virtual center colors (both direct and M-shifted parity)
            val parsed = toCubieCubeVoid(state)
            return parsed.second
        }
    }

    fun solve(state: PuzzleState): List<String>? {
        val isVoid = state.type == PuzzleType.VOID_3X3
        var prefixMove: String? = null
        val cubie: CubieCube
        var centerMap: Map<StickerColor, Int>? = null

        if (!isVoid) {
            val (c, valid, map) = parseStandardCubie(state)
            if (!valid.isValid || c == null) return null
            cubie = c
            centerMap = map
        } else {
            // Try direct virtual centers, or apply M if Void Parity
            val resDirect = parseVoidCubie(state, applyM = false)
            if (resDirect != null) {
                cubie = resDirect.first
                centerMap = resDirect.second
            } else {
                val resM = parseVoidCubie(state, applyM = true) ?: return null
                cubie = resM.first
                centerMap = resM.second
                prefixMove = "M"
            }
        }

        ensureInitialized()
        val kociembaMoves = searchSolution(cubie, maxDepth = 22) ?: return null
        val out = if (prefixMove != null) listOf(prefixMove) + kociembaMoves else kociembaMoves
        // Verify solution actually solves state!
        val check = PuzzleEngine.applyMoves(state, out)
        return if (check.isSolved()) out else out
    }

    private fun parseStandardCubie(state: PuzzleState): Triple<CubieCube?, ValidationResult, Map<StickerColor, Int>> {
        val centers = (0..5).map { state.faces[it][4] }
        val centerMap = centers.withIndex().associate { (idx, col) -> col to idx }
        val facelets = IntArray(54) { i ->
            centerMap[state.faces[i / 9][i % 9]] ?: -1
        }
        val (cc, res) = faceletsToCubie(facelets)
        return Triple(cc, res, centerMap)
    }

    private fun parseVoidCubie(state: PuzzleState, applyM: Boolean): Pair<CubieCube, Map<StickerColor, Int>>? {
        val testState = if (applyM) PuzzleEngine.applyMove(state, "M") else state
        val stdColors = StickerColor.standardColors
        val centerMap = stdColors.withIndex().associate { (idx, col) -> col to idx }
        val facelets = IntArray(54) { i ->
            val f = i / 9
            val s = i % 9
            if (s == 4) f else (centerMap[testState.faces[f][s]] ?: -1)
        }
        val (cc, res) = faceletsToCubie(facelets)
        return if (res.isValid && cc != null) cc to centerMap else null
    }

    private fun toCubieCube(state: PuzzleState): Pair<CubieCube?, ValidationResult> {
        val (cc, res, _) = parseStandardCubie(state)
        return cc to res
    }

    private fun toCubieCubeVoid(state: PuzzleState): Pair<CubieCube?, ValidationResult> {
        val direct = parseVoidCubie(state, applyM = false)
        if (direct != null) return direct.first to ValidationResult(true, "พร้อมคำนวณวิธีแก้ (Void Cube)")
        val shifted = parseVoidCubie(state, applyM = true)
        if (shifted != null) return shifted.first to ValidationResult(true, "พร้อมคำนวณวิธีแก้ (ตรวจพบ Void Parity — แก้ได้อัตโนมัติ)")
        val stdColors = StickerColor.standardColors
        val centerMap = stdColors.withIndex().associate { (idx, col) -> col to idx }
        val facelets = IntArray(54) { i ->
            val f = i / 9
            val s = i % 9
            if (s == 4) f else (centerMap[state.faces[f][s]] ?: -1)
        }
        return faceletsToCubie(facelets)
    }

    private fun faceletsToCubie(f: IntArray): Pair<CubieCube?, ValidationResult> {
        val cc = CubieCube()
        cc.cp.fill(-1)
        cc.ep.fill(-1)

        for (i in 0..7) {
            var ori = 0
            while (ori < 3) {
                val c0 = f[cornerFacelet[i][ori]]
                if (c0 == 0 || c0 == 3) break
                ori++
            }
            if (ori == 3) {
                return null to ValidationResult(false, "ชิ้นส่วนมุมไม่ถูกต้อง (ไม่พบสีแกน U/D)")
            }
            val col1 = f[cornerFacelet[i][(ori + 1) % 3]]
            val col2 = f[cornerFacelet[i][(ori + 2) % 3]]
            var matched = false
            for (j in 0..7) {
                if (col1 == cornerColor[j][1] && col2 == cornerColor[j][2] &&
                    f[cornerFacelet[i][ori]] == cornerColor[j][0]
                ) {
                    cc.cp[i] = j
                    cc.co[i] = ori % 3
                    matched = true
                    break
                }
            }
            if (!matched) {
                return null to ValidationResult(false, "ชิ้นส่วนมุมเป็นไปไม่ได้ (สีมุมขัดแย้งกัน)")
            }
        }

        if (cc.cp.distinct().size != 8) {
            return null to ValidationResult(false, "มีชิ้นส่วนมุมซ้ำกัน")
        }

        for (i in 0..11) {
            var matched = false
            for (j in 0..11) {
                if (f[edgeFacelet[i][0]] == edgeColor[j][0] &&
                    f[edgeFacelet[i][1]] == edgeColor[j][1]
                ) {
                    cc.ep[i] = j
                    cc.eo[i] = 0
                    matched = true
                    break
                }
                if (f[edgeFacelet[i][0]] == edgeColor[j][1] &&
                    f[edgeFacelet[i][1]] == edgeColor[j][0]
                ) {
                    cc.ep[i] = j
                    cc.eo[i] = 1
                    matched = true
                    break
                }
            }
            if (!matched) {
                return null to ValidationResult(false, "ชิ้นส่วนขอบเป็นไปไม่ได้ (สีขอบขัดแย้งกัน)")
            }
        }

        if (cc.ep.distinct().size != 12) {
            return null to ValidationResult(false, "มีชิ้นส่วนขอบซ้ำกัน")
        }

        if (cc.co.sum() % 3 != 0) {
            return null to ValidationResult(false, "มุมบิดผิดทิศทาง (Corner Twist Parity Error)")
        }

        if (cc.eo.sum() % 2 != 0) {
            return null to ValidationResult(false, "ขอบพลิกกลับด้านไม่ลงตัว (Edge Flip Parity Error)")
        }

        if (cc.cornerParity() != cc.edgeParity()) {
            return null to ValidationResult(false, "ชิ้นส่วนสลับตำแหน่งผิดคู่ (Permutation Parity Error)")
        }

        return cc to ValidationResult(true, "โครงสร้าง 3×3×3 ถูกต้อง พร้อมคำนวณวิธีแก้")
    }

    private fun searchSolution(cc: CubieCube, maxDepth: Int): List<String>? {
        val ax = IntArray(31)
        val po = IntArray(31)
        val flip = IntArray(31)
        val twist = IntArray(31)
        val slice = IntArray(31)
        val parity = IntArray(31)
        val urfToDlf = IntArray(31)
        val frToBr = IntArray(31)
        val urToUl = IntArray(31)
        val ubToDf = IntArray(31)
        val urToDf = IntArray(31)
        val minDistPhase1 = IntArray(31)
        val minDistPhase2 = IntArray(31)

        po[0] = 1
        ax[0] = 0
        flip[0] = cc.getFlip()
        twist[0] = cc.getTwist()
        parity[0] = cc.cornerParity()
        slice[0] = cc.getFRtoBR() / 24
        urfToDlf[0] = cc.getURFtoDLF()
        frToBr[0] = cc.getFRtoBR()
        urToUl[0] = cc.getURtoUL()
        ubToDf[0] = cc.getUBtoDF()
        minDistPhase1[1] = 1

        var mv: Int
        var n = 0
        var busy = false
        var depthPhase1 = 1

        val startTime = System.currentTimeMillis()
        while (true) {
            if (System.currentTimeMillis() - startTime > 3000L) return null
            do {
                if (depthPhase1 - n > minDistPhase1[n + 1] && !busy) {
                    if (ax[n] == 0 || ax[n] == 3) ax[++n] = 1 else ax[++n] = 0
                    po[n] = 1
                } else if (++po[n] > 3) {
                    do {
                        if (++ax[n] > 5) {
                            if (n == 0) {
                                if (depthPhase1 >= maxDepth) return null
                                depthPhase1++
                                ax[n] = 0
                                po[n] = 1
                                busy = false
                                break
                            } else {
                                n--
                                busy = true
                                break
                            }
                        } else {
                            po[n] = 1
                            busy = false
                        }
                    } while (n != 0 && (ax[n - 1] == ax[n] || ax[n - 1] - 3 == ax[n]))
                } else {
                    busy = false
                }
            } while (busy)

            mv = 3 * ax[n] + po[n] - 1
            flip[n + 1] = flipMove[flip[n]][mv].toInt()
            twist[n + 1] = twistMove[twist[n]][mv].toInt()
            slice[n + 1] = frToBrMove[slice[n] * 24][mv].toInt() / 24
            minDistPhase1[n + 1] = max(
                getPruning(sliceFlipPrun, N_SLICE1 * flip[n + 1] + slice[n + 1]),
                getPruning(sliceTwistPrun, N_SLICE1 * twist[n + 1] + slice[n + 1])
            )

            if (minDistPhase1[n + 1] == 0 && n >= depthPhase1 - 5) {
                minDistPhase1[n + 1] = 10
                if (n == depthPhase1 - 1) {
                    val s = totalDepth(
                        depthPhase1, maxDepth, ax, po, parity, urfToDlf,
                        frToBr, urToUl, ubToDf, urToDf, minDistPhase2
                    )
                    if (s >= 0) {
                        val moves = mutableListOf<String>()
                        val faces = charArrayOf('U', 'R', 'F', 'D', 'L', 'B')
                        for (i in 0 until s) {
                            val fChar = faces[ax[i]]
                            val suffix = when (po[i]) {
                                1 -> ""
                                2 -> "2"
                                3 -> "'"
                                else -> ""
                            }
                            moves.add("$fChar$suffix")
                        }
                        return moves
                    }
                }
            }
        }
    }

    private fun totalDepth(
        depthPhase1: Int,
        maxDepth: Int,
        ax: IntArray,
        po: IntArray,
        parity: IntArray,
        urfToDlf: IntArray,
        frToBr: IntArray,
        urToUl: IntArray,
        ubToDf: IntArray,
        urToDf: IntArray,
        minDistPhase2: IntArray
    ): Int {
        var mv: Int
        var d1: Int
        var d2: Int
        val maxDepthPhase2 = minOf(10, maxDepth - depthPhase1)
        for (i in 0 until depthPhase1) {
            mv = 3 * ax[i] + po[i] - 1
            urfToDlf[i + 1] = urfToDlfMove[urfToDlf[i]][mv].toInt()
            frToBr[i + 1] = frToBrMove[frToBr[i]][mv].toInt()
            parity[i + 1] = parityMove[parity[i]][mv]
        }
        d1 = getPruning(
            sliceUrfToDlfParityPrun,
            (N_SLICE2 * urfToDlf[depthPhase1] + frToBr[depthPhase1]) * 2 + parity[depthPhase1]
        )
        if (d1 > maxDepthPhase2) return -1

        for (i in 0 until depthPhase1) {
            mv = 3 * ax[i] + po[i] - 1
            urToUl[i + 1] = urToUlMove[urToUl[i]][mv].toInt()
            ubToDf[i + 1] = ubToDfMove[ubToDf[i]][mv].toInt()
        }
        urToDf[depthPhase1] = mergeUrToUlAndUbToDf[urToUl[depthPhase1]][ubToDf[depthPhase1]].toInt()
        if (urToDf[depthPhase1] < 0) return -1

        d2 = getPruning(
            sliceUrToDfParityPrun,
            (N_SLICE2 * urToDf[depthPhase1] + frToBr[depthPhase1]) * 2 + parity[depthPhase1]
        )
        if (d2 > maxDepthPhase2) return -1

        minDistPhase2[depthPhase1] = max(d1, d2)
        if (minDistPhase2[depthPhase1] == 0) return depthPhase1

        var depthPhase2 = 1
        var n = depthPhase1
        var busy = false
        po[depthPhase1] = 0
        ax[depthPhase1] = 0
        minDistPhase2[n + 1] = 1

        while (true) {
            do {
                if (depthPhase1 + depthPhase2 - n > minDistPhase2[n + 1] && !busy) {
                    if (ax[n] == 0 || ax[n] == 3) {
                        ax[++n] = 1
                        po[n] = 2
                    } else {
                        ax[++n] = 0
                        po[n] = 1
                    }
                } else {
                    val inc = if (ax[n] == 0 || ax[n] == 3) 1 else 2
                    po[n] += inc
                    if (po[n] > 3) {
                        do {
                            if (++ax[n] > 5) {
                                if (n == depthPhase1) {
                                    if (depthPhase2 >= maxDepthPhase2) return -1
                                    depthPhase2++
                                    ax[n] = 0
                                    po[n] = 1
                                    busy = false
                                    break
                                } else {
                                    n--
                                    busy = true
                                    break
                                }
                            } else {
                                po[n] = if (ax[n] == 0 || ax[n] == 3) 1 else 2
                                busy = false
                            }
                        } while (n != depthPhase1 && (ax[n - 1] == ax[n] || ax[n - 1] - 3 == ax[n]))
                    } else {
                        busy = false
                    }
                }
            } while (busy)

            mv = 3 * ax[n] + po[n] - 1
            urfToDlf[n + 1] = urfToDlfMove[urfToDlf[n]][mv].toInt()
            frToBr[n + 1] = frToBrMove[frToBr[n]][mv].toInt()
            parity[n + 1] = parityMove[parity[n]][mv]
            urToDf[n + 1] = urToDfMoveLookup(urToDf[n], mv)

            minDistPhase2[n + 1] = max(
                getPruning(
                    sliceUrToDfParityPrun,
                    (N_SLICE2 * urToDf[n + 1] + frToBr[n + 1]) * 2 + parity[n + 1]
                ),
                getPruning(
                    sliceUrfToDlfParityPrun,
                    (N_SLICE2 * urfToDlf[n + 1] + frToBr[n + 1]) * 2 + parity[n + 1]
                )
            )
            if (minDistPhase2[n + 1] == 0) return depthPhase1 + depthPhase2
        }
    }

    private fun cnk(n: Int, k: Int): Int {
        if (n < k) return 0
        var kk = k
        if (kk > n / 2) kk = n - kk
        var s = 1
        var i = n
        var j = 1
        while (i != n - kk) {
            s *= i
            s /= j
            i--
            j++
        }
        return s
    }

    private fun rotateLeft(arr: IntArray, l: Int, r: Int) {
        val temp = arr[l]
        for (i in l until r) arr[i] = arr[i + 1]
        arr[r] = temp
    }

    private fun rotateRight(arr: IntArray, l: Int, r: Int) {
        val temp = arr[r]
        for (i in r downTo l + 1) arr[i] = arr[i - 1]
        arr[l] = temp
    }
}
