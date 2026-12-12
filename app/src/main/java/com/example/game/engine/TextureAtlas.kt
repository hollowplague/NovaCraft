package com.example.game.engine

import android.graphics.Bitmap
import android.graphics.Color
import android.opengl.GLES20
import android.opengl.GLUtils
import java.util.Random

/**
 * Procedurally generates an authentic, high-fidelity 16x16 pixel-art Minecraft texture atlas
 * with exact classic color palettes, jagged grass fringe, cobblestone cracks, oak bark, and brick courses.
 */
object TextureAtlas {

    const val ATLAS_GRID_SIZE = 8 // 8x8 tiles = 64 tiles
    const val TILE_PIXELS = 16
    const val ATLAS_SIZE = ATLAS_GRID_SIZE * TILE_PIXELS // 128x128 pixels

    const val TILE_STEVE_SLEEVE = 16
    const val TILE_STEVE_SKIN = 17
    const val TILE_CRACK_START = 20 // 20..29: 10 authentic MCPE destruction crack stages

    private var cachedBitmap: Bitmap? = null

    /**
     * Initializes and uploads the texture atlas into OpenGL ES.
     * Returns the GL texture handle.
     */
    fun loadTexture(): Int {
        val textures = IntArray(1)
        GLES20.glGenTextures(1, textures, 0)
        val newTextureId = textures[0]

        val bitmap = cachedBitmap ?: createAtlasBitmap().also { cachedBitmap = it }

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, newTextureId)

        // GL_NEAREST preserves crisp Minecraft pixel art without blurry bilinear filtering
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_NEAREST)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)

        return newTextureId
    }

    /**
     * Calculates UV coordinates for a given tile index (0..15).
     * Incorporates sub-texel insets to completely prevent adjacent tile bleeding on GPUs.
     * Returns float array [uMin, vMin, uMax, vMax].
     */
    fun getTileUV(tileIndex: Int): FloatArray {
        val col = tileIndex % ATLAS_GRID_SIZE
        val row = tileIndex / ATLAS_GRID_SIZE
        val step = 1.0f / ATLAS_GRID_SIZE
        // Use microscopic epsilon (< 0.05 texel) only to avoid floating point precision overflow,
        // ensuring full 16x16 pixels with no half-pixel corner clipping!
        val subTexel = 0.05f / ATLAS_SIZE

        val uMin = col * step + subTexel
        val vMin = row * step + subTexel
        val uMax = (col + 1) * step - subTexel
        val vMax = (row + 1) * step - subTexel

        return floatArrayOf(uMin, vMin, uMax, vMax)
    }

    private fun createAtlasBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(ATLAS_SIZE, ATLAS_SIZE, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(ATLAS_SIZE * ATLAS_SIZE)

        for (tileIndex in 0 until 60) {
            val tilePixels = generateTilePixels(tileIndex)
            val tileCol = tileIndex % ATLAS_GRID_SIZE
            val tileRow = tileIndex / ATLAS_GRID_SIZE
            val startX = tileCol * TILE_PIXELS
            val startY = tileRow * TILE_PIXELS

            for (y in 0 until TILE_PIXELS) {
                for (x in 0 until TILE_PIXELS) {
                    val atlasX = startX + x
                    val atlasY = startY + y
                    pixels[atlasY * ATLAS_SIZE + atlasX] = tilePixels[y * TILE_PIXELS + x]
                }
            }
        }

        bmp.setPixels(pixels, 0, ATLAS_SIZE, 0, 0, ATLAS_SIZE, ATLAS_SIZE)
        return bmp
    }

    private val cachedTilePixels = HashMap<Int, IntArray>()

    fun getTilePixels(tileIndex: Int): IntArray {
        return cachedTilePixels.getOrPut(tileIndex) {
            generateTilePixels(tileIndex)
        }
    }

    private fun generateTilePixels(tileIndex: Int): IntArray {
        val p = IntArray(TILE_PIXELS * TILE_PIXELS)
        val rng = Random((tileIndex * 19937 + 777).toLong())

        when (tileIndex) {
            0 -> { // 0: Grass Top (Authentic classic Minecraft dithered lush green)
                val greens = intArrayOf(
                    Color.rgb(89, 147, 43),   // #59932B base
                    Color.rgb(76, 124, 35),   // #4C7C23 dark
                    Color.rgb(102, 161, 48),  // #66A130 highlight
                    Color.rgb(62, 102, 27),   // #3E661B shadow
                    Color.rgb(115, 179, 54)   // #73B336 light
                )
                for (i in p.indices) {
                    p[i] = greens[rng.nextInt(greens.size)]
                }
            }
            1 -> { // 1: Grass Side (Iconic stepped grass fringe dripping over rich brown dirt)
                // Authentic Minecraft stepped fringe depths per column (x: 0..15)
                val fringeDepths = intArrayOf(2, 3, 4, 3, 2, 4, 5, 4, 3, 2, 3, 4, 5, 4, 3, 2)
                val dirtColors = intArrayOf(
                    Color.rgb(134, 96, 67),   // #866043 base dirt
                    Color.rgb(115, 81, 56),   // #735138 medium dirt
                    Color.rgb(90, 61, 38),    // #5A3D26 pebble
                    Color.rgb(150, 109, 76)   // #966D4C light pebble
                )
                val grassColors = intArrayOf(
                    Color.rgb(89, 147, 43),
                    Color.rgb(102, 161, 48),
                    Color.rgb(76, 124, 35)
                )
                val borderGreen = Color.rgb(62, 102, 27)

                for (y in 0 until TILE_PIXELS) {
                    for (x in 0 until TILE_PIXELS) {
                        val maxFringe = fringeDepths[x]
                        if (y < maxFringe - 1) {
                            p[y * 16 + x] = grassColors[rng.nextInt(grassColors.size)]
                        } else if (y == maxFringe - 1) {
                            p[y * 16 + x] = borderGreen // Dark grass border before dirt
                        } else {
                            p[y * 16 + x] = dirtColors[rng.nextInt(dirtColors.size)]
                        }
                    }
                }
            }
            2 -> { // 2: Dirt (Classic earthy pebbled dirt)
                val dirtColors = intArrayOf(
                    Color.rgb(134, 96, 67),   // #866043
                    Color.rgb(115, 81, 56),   // #735138
                    Color.rgb(90, 61, 38),    // #5A3D26
                    Color.rgb(153, 112, 78)   // #99704E
                )
                for (i in p.indices) {
                    p[i] = dirtColors[rng.nextInt(dirtColors.size)]
                }
            }
            3 -> { // 3: Stone (Mottled neutral gray with mineral flecks)
                val stoneColors = intArrayOf(
                    Color.rgb(115, 115, 115), // #737373
                    Color.rgb(90, 90, 90),     // #5A5A5A
                    Color.rgb(140, 140, 140), // #8C8C8C
                    Color.rgb(104, 104, 104)  // #686868
                )
                for (i in p.indices) {
                    p[i] = stoneColors[rng.nextInt(stoneColors.size)]
                }
            }
            4 -> { // 4: Cobblestone (Interlocking stone boulders with dark cracks)
                val crackColor = Color.rgb(60, 60, 60)
                val darkStone = Color.rgb(85, 85, 85)
                val midStone = Color.rgb(118, 118, 118)
                val lightStone = Color.rgb(148, 148, 148)

                for (y in 0 until TILE_PIXELS) {
                    for (x in 0 until TILE_PIXELS) {
                        // Irregular boulder mortar lines
                        val isMortar = (y % 4 == 0 && (x + y * 2) % 3 != 0) ||
                                (x % 5 == 0 && (y + x) % 4 == 0) ||
                                (x == 8 && y in 1..4) ||
                                (x == 3 && y in 5..8) ||
                                (x == 12 && y in 9..13)
                        if (isMortar) {
                            p[y * 16 + x] = crackColor
                        } else {
                            val isHighlight = ((x + 1) % 5 == 0) || ((y + 1) % 4 == 0 && rng.nextBoolean())
                            val isShadow = (x % 5 == 1) || (y % 4 == 1)
                            p[y * 16 + x] = when {
                                isHighlight -> lightStone
                                isShadow -> darkStone
                                else -> midStone
                            }
                        }
                    }
                }
            }
            5 -> { // 5: Oak Wood Log Side (Vertical tree bark ridges)
                val barkGroove = Color.rgb(66, 48, 26)   // #42301A
                val barkDark = Color.rgb(85, 62, 34)     // #553E22
                val barkMid = Color.rgb(104, 75, 41)     // #684B29
                val barkLight = Color.rgb(125, 91, 50)   // #7D5B32

                for (y in 0 until TILE_PIXELS) {
                    for (x in 0 until TILE_PIXELS) {
                        // Longitudinal bark channels running strictly vertically
                        val isGroove = (x == 0 || x == 4 || x == 9 || x == 13)
                        val isAdjacent = (x == 1 || x == 5 || x == 10 || x == 14)
                        p[y * 16 + x] = when {
                            isGroove -> if ((y + x) % 3 == 0) barkGroove else barkDark
                            isAdjacent -> barkMid
                            else -> if ((y * 3 + x) % 5 == 0) barkLight else barkMid
                        }
                    }
                }
            }
            6 -> { // 6: Oak Wood Log Top/Bottom (Tree cross-section annual rings)
                val barkRing = Color.rgb(66, 48, 26)
                val ringLine1 = Color.rgb(133, 102, 55)
                val ringLine2 = Color.rgb(145, 112, 62)
                val woodBase = Color.rgb(166, 133, 80)
                val woodLight = Color.rgb(184, 151, 95)
                val heartwood = Color.rgb(125, 91, 50)

                for (y in 0 until TILE_PIXELS) {
                    for (x in 0 until TILE_PIXELS) {
                        val dx = x - 7.5
                        val dy = y - 7.5
                        val r = Math.sqrt(dx * dx + dy * dy)
                        p[y * 16 + x] = when {
                            r > 6.2 -> barkRing
                            r in 4.8..5.6 -> ringLine1
                            r in 2.8..3.4 -> ringLine2
                            r < 1.6 -> heartwood
                            r in 3.4..4.8 -> woodLight
                            else -> woodBase
                        }
                    }
                }
            }
            7 -> { // 7: Oak Leaves (Foliage with transparent gaps)
                val leafColors = intArrayOf(
                    Color.argb(255, 56, 102, 24),   // #386618
                    Color.argb(255, 74, 128, 34),   // #4A8022
                    Color.argb(255, 89, 150, 42),   // #59962A
                    Color.argb(255, 43, 80, 17)     // #2B5011
                )
                for (y in 0 until TILE_PIXELS) {
                    for (x in 0 until TILE_PIXELS) {
                        // Patterned cutout holes (~25% of pixels)
                        val isHole = (x % 4 == 1 && y % 4 == 2) || (x % 4 == 3 && y % 4 == 0)
                        if (isHole) {
                            p[y * 16 + x] = Color.argb(0, 0, 0, 0)
                        } else {
                            p[y * 16 + x] = leafColors[rng.nextInt(leafColors.size)]
                        }
                    }
                }
            }
            8 -> { // 8: Wood Planks (4 horizontal wooden boards with nail details)
                val seamColor = Color.rgb(76, 55, 29)    // #4C371D
                val plankDark = Color.rgb(142, 107, 64)  // #8E6B40
                val plankMid = Color.rgb(161, 124, 77)   // #A17C4D
                val plankLight = Color.rgb(181, 142, 89) // #B58E59

                for (y in 0 until TILE_PIXELS) {
                    val isHorizontalSeam = (y == 3 || y == 7 || y == 11 || y == 15)
                    for (x in 0 until TILE_PIXELS) {
                        // Staggered vertical dividing seams between boards
                        val isVerticalSeam = (y < 4 && x == 8) ||
                                (y in 4..7 && (x == 3 || x == 13)) ||
                                (y in 8..11 && x == 9) ||
                                (y in 12..15 && (x == 4 || x == 14))
                        if (isHorizontalSeam || isVerticalSeam) {
                            p[y * 16 + x] = seamColor
                        } else {
                            val v = rng.nextInt(3)
                            p[y * 16 + x] = when (v) {
                                0 -> plankLight
                                1 -> plankDark
                                else -> plankMid
                            }
                        }
                    }
                }
            }
            9 -> { // 9: Bricks (4 rows of offset clay bricks with mortar lines)
                val mortar = Color.rgb(216, 207, 188)   // #D8CFBC
                val brickRed = Color.rgb(156, 67, 54)    // #9C4336
                val brickDark = Color.rgb(138, 56, 44)   // #8A382C
                val brickLight = Color.rgb(176, 81, 68)  // #B05144

                for (y in 0 until TILE_PIXELS) {
                    val row = y / 4
                    val isHorizontalMortar = (y % 4 == 3)
                    val offset = if (row % 2 == 0) 0 else 4
                    for (x in 0 until TILE_PIXELS) {
                        val isVerticalMortar = ((x + offset) % 8 == 7)
                        if (isHorizontalMortar || isVerticalMortar) {
                            p[y * 16 + x] = mortar
                        } else {
                            val v = rng.nextInt(3)
                            p[y * 16 + x] = when (v) {
                                0 -> brickLight
                                1 -> brickDark
                                else -> brickRed
                            }
                        }
                    }
                }
            }
            10 -> { // 10: Sand (Warm golden sand grains)
                val sandColors = intArrayOf(
                    Color.rgb(219, 211, 160), // #DBD3A0
                    Color.rgb(206, 191, 139), // #CEBF8B
                    Color.rgb(229, 221, 175), // #E5DDAF
                    Color.rgb(191, 176, 120)  // #BFB078
                )
                for (i in p.indices) {
                    p[i] = sandColors[rng.nextInt(sandColors.size)]
                }
            }
            11 -> { // 11: Glass (Clear beveled frame with glint streaks)
                val frameColor = Color.argb(220, 181, 214, 235)
                val glintColor = Color.argb(190, 255, 255, 255)
                val paneColor = Color.argb(25, 200, 228, 248)

                for (y in 0 until TILE_PIXELS) {
                    for (x in 0 until TILE_PIXELS) {
                        val isBorder = (x == 0 || x == 15 || y == 0 || y == 15)
                        val isGlint = (x == y + 3 && x in 4..7) || (x == y + 8 && x in 9..13)
                        p[y * 16 + x] = when {
                            isBorder -> frameColor
                            isGlint -> glintColor
                            else -> paneColor
                        }
                    }
                }
            }
            12 -> { // 12: Water (Classic ocean wave bands)
                val waterBands = intArrayOf(
                    Color.argb(195, 46, 92, 230),  // #2E5CE6
                    Color.argb(195, 59, 107, 240), // #3B6BF0
                    Color.argb(195, 34, 72, 202)   // #2248CA
                )
                for (y in 0 until TILE_PIXELS) {
                    for (x in 0 until TILE_PIXELS) {
                        val wave = (x + y * 2) % waterBands.size
                        p[y * 16 + x] = waterBands[wave]
                    }
                }
            }
            13 -> { // 13: Glowstone (Amber crystal clusters with white-hot centers)
                val glowBase = Color.rgb(184, 138, 56)   // #B88A38
                val glowGold = Color.rgb(245, 202, 74)   // #F5CA4A
                val glowCenter = Color.rgb(255, 246, 184) // #FFF6B8

                for (y in 0 until TILE_PIXELS) {
                    for (x in 0 until TILE_PIXELS) {
                        val isCenter = (x in 3..5 && y in 3..5) || (x in 10..12 && y in 9..11)
                        val isGold = (x in 2..6 && y in 2..6) || (x in 9..13 && y in 8..12)
                        p[y * 16 + x] = when {
                            isCenter -> glowCenter
                            isGold -> if (rng.nextBoolean()) glowGold else glowBase
                            else -> if (rng.nextInt(4) == 0) glowGold else glowBase
                        }
                    }
                }
            }
            14 -> { // 14: Bedrock (Dark obsidian / slate matrix)
                val bedrockColors = intArrayOf(
                    Color.rgb(24, 24, 24),
                    Color.rgb(48, 48, 48),
                    Color.rgb(72, 72, 72),
                    Color.rgb(32, 32, 32)
                )
                for (i in p.indices) {
                    p[i] = bedrockColors[rng.nextInt(bedrockColors.size)]
                }
            }
            15 -> { // 15: Bookshelf (Oak frame with red, blue, green book spines)
                val oakBorder = Color.rgb(142, 107, 64)
                val shelfSeam = Color.rgb(76, 55, 29)
                val redBook = Color.rgb(168, 45, 45)
                val blueBook = Color.rgb(45, 95, 168)
                val greenBook = Color.rgb(45, 145, 65)
                val goldBook = Color.rgb(185, 145, 45)

                for (y in 0 until TILE_PIXELS) {
                    for (x in 0 until TILE_PIXELS) {
                        val isBorder = (y in 0..1 || y in 7..8 || y in 14..15 || x == 0 || x == 15)
                        if (isBorder) {
                            p[y * 16 + x] = if (y == 7 || y == 14) shelfSeam else oakBorder
                        } else {
                            val bookSlot = (x / 2) % 4
                            p[y * 16 + x] = when (bookSlot) {
                                0 -> redBook
                                1 -> blueBook
                                2 -> greenBook
                                else -> goldBook
                            }
                        }
                    }
                }
            }
            16 -> { // 16: Steve classic cyan sleeve (#00A8A8 fabric with #008080 shading and cuff)
                val baseCyan = Color.rgb(0, 168, 168)
                val darkCyan = Color.rgb(0, 128, 128)
                val lightCyan = Color.rgb(18, 185, 185)
                val cuffCyan = Color.rgb(0, 105, 105)
                for (y in 0 until TILE_PIXELS) {
                    for (x in 0 until TILE_PIXELS) {
                        p[y * 16 + x] = when {
                            y >= 14 -> cuffCyan // Sleeve seam / cuff at wrist boundary
                            (x + y) % 3 == 0 -> lightCyan
                            (x * 3 + y * 7) % 5 == 0 -> darkCyan
                            else -> baseCyan
                        }
                    }
                }
            }
            17 -> { // 17: Steve classic skin hand (#C88E68 peach skin with #AF744E knuckle/finger detailing)
                val baseSkin = Color.rgb(200, 142, 104)
                val darkSkin = Color.rgb(175, 116, 78)
                val lightSkin = Color.rgb(215, 158, 120)
                val shadowSkin = Color.rgb(150, 96, 62)
                for (y in 0 until TILE_PIXELS) {
                    for (x in 0 until TILE_PIXELS) {
                        p[y * 16 + x] = when {
                            y in 6..7 && x % 4 == 0 -> shadowSkin // Knuckle / finger creases
                            y in 12..14 && x in 4..11 -> darkSkin // Palm / hand shading
                            (x + y) % 4 == 0 -> lightSkin
                            else -> baseSkin
                        }
                    }
                }
            }
            in 20..29 -> { // 20..29: Authentic Minecraft destroy_stage_0 through destroy_stage_9
                val stage = tileIndex - 20 // 0 to 9
                // Authentic Minecraft black crack lines with subtle alpha edges
                val crackBlack = Color.argb(220, 20, 20, 20)
                val crackShadow = Color.argb(140, 10, 10, 10)
                val transparent = Color.argb(0, 0, 0, 0)

                // Fill with transparency initially
                for (i in p.indices) p[i] = transparent

                // Spiderweb crack branching pattern from center (8, 8)
                val branches = listOf(
                    // branch: points (x, y) with the stage at which they appear
                    Pair(8, 8) to 0, Pair(7, 7) to 0, Pair(9, 7) to 0, Pair(8, 9) to 0,
                    Pair(6, 6) to 1, Pair(10, 6) to 1, Pair(7, 10) to 1, Pair(9, 10) to 1,
                    Pair(5, 5) to 2, Pair(6, 4) to 2, Pair(11, 5) to 2, Pair(10, 4) to 2,
                    Pair(6, 11) to 2, Pair(7, 12) to 2, Pair(10, 11) to 2, Pair(11, 12) to 2,
                    Pair(4, 4) to 3, Pair(5, 3) to 3, Pair(12, 4) to 3, Pair(11, 3) to 3,
                    Pair(5, 12) to 3, Pair(6, 13) to 3, Pair(12, 11) to 3, Pair(13, 10) to 3,
                    Pair(3, 3) to 4, Pair(4, 2) to 4, Pair(13, 3) to 4, Pair(12, 2) to 4,
                    Pair(4, 13) to 4, Pair(5, 14) to 4, Pair(13, 12) to 4, Pair(14, 11) to 4,
                    Pair(2, 2) to 5, Pair(3, 1) to 5, Pair(14, 2) to 5, Pair(13, 1) to 5,
                    Pair(3, 14) to 5, Pair(4, 15) to 5, Pair(14, 13) to 5, Pair(15, 12) to 5,
                    Pair(1, 1) to 6, Pair(2, 0) to 6, Pair(15, 1) to 6, Pair(14, 0) to 6,
                    Pair(2, 15) to 6, Pair(8, 5) to 6, Pair(8, 11) to 6, Pair(5, 8) to 6, Pair(11, 8) to 6,
                    Pair(0, 0) to 7, Pair(15, 0) to 7, Pair(0, 15) to 7, Pair(15, 15) to 7,
                    Pair(8, 3) to 7, Pair(8, 13) to 7, Pair(3, 8) to 7, Pair(13, 8) to 7,
                    Pair(1, 8) to 8, Pair(14, 8) to 8, Pair(8, 1) to 8, Pair(8, 14) to 8,
                    Pair(4, 7) to 8, Pair(12, 7) to 8, Pair(7, 4) to 8, Pair(7, 12) to 8,
                    Pair(0, 8) to 9, Pair(15, 8) to 9, Pair(8, 0) to 9, Pair(8, 15) to 9,
                    Pair(3, 6) to 9, Pair(12, 6) to 9, Pair(6, 3) to 9, Pair(6, 12) to 9
                )

                for ((pt, reqStage) in branches) {
                    if (stage >= reqStage) {
                        val (x, y) = pt
                        if (x in 0 until 16 && y in 0 until 16) {
                            p[y * 16 + x] = crackBlack
                            // Add adjacent translucent shadow to thicken crack
                            if (x + 1 < 16 && p[y * 16 + x + 1] == transparent) p[y * 16 + x + 1] = crackShadow
                            if (y + 1 < 16 && p[(y + 1) * 16 + x] == transparent) p[(y + 1) * 16 + x] = crackShadow
                        }
                    }
                }
            }
            30 -> { // 30: Birch Log Side (Creamy white bark with charcoal horizontal knots)
                val whiteBase = Color.rgb(228, 224, 217)
                val creamShade = Color.rgb(208, 203, 194)
                val knotDark = Color.rgb(55, 52, 48)
                val knotMid = Color.rgb(112, 108, 100)
                for (y in 0 until TILE_PIXELS) {
                    for (x in 0 until TILE_PIXELS) {
                        val isDarkKnot = (y == 2 && x in 2..5) || (y == 5 && x in 10..14) ||
                                (y == 9 && x in 4..8) || (y == 13 && x in 1..4) || (y == 12 && x in 11..13)
                        val isMidKnot = (y == 3 && x in 3..4) || (y == 8 && x in 12..14) || (y == 14 && x in 6..9)
                        p[y * 16 + x] = when {
                            isDarkKnot -> knotDark
                            isMidKnot -> knotMid
                            rng.nextInt(4) == 0 -> creamShade
                            else -> whiteBase
                        }
                    }
                }
            }
            31 -> { // 31: Birch Log Top/Bottom
                val barkEdge = Color.rgb(218, 214, 206)
                val ringColor = Color.rgb(168, 148, 102)
                val woodBase = Color.rgb(198, 179, 130)
                val heart = Color.rgb(148, 128, 86)
                for (y in 0 until TILE_PIXELS) {
                    for (x in 0 until TILE_PIXELS) {
                        val dx = x - 7.5
                        val dy = y - 7.5
                        val r = Math.sqrt(dx * dx + dy * dy)
                        p[y * 16 + x] = when {
                            r > 6.3 -> barkEdge
                            r in 4.6..5.4 || r in 2.6..3.2 -> ringColor
                            r < 1.5 -> heart
                            else -> woodBase
                        }
                    }
                }
            }
            32 -> { // 32: Birch Leaves (Bright lime-green dappled foliage)
                val leafColors = intArrayOf(
                    Color.argb(255, 92, 138, 56),
                    Color.argb(255, 112, 158, 72),
                    Color.argb(255, 76, 118, 44),
                    Color.argb(255, 125, 170, 82)
                )
                for (y in 0 until TILE_PIXELS) {
                    for (x in 0 until TILE_PIXELS) {
                        val isHole = (x % 4 == 1 && y % 4 == 1) || (x % 4 == 3 && y % 4 == 3)
                        p[y * 16 + x] = if (isHole) Color.argb(0, 0, 0, 0) else leafColors[rng.nextInt(leafColors.size)]
                    }
                }
            }
            33 -> { // 33: Birch Planks (Pale cream boards)
                generatePlanksTile(
                    p, rng,
                    seam = Color.rgb(148, 134, 94),
                    dark = Color.rgb(186, 172, 120),
                    mid = Color.rgb(202, 187, 132),
                    light = Color.rgb(216, 202, 145)
                )
            }
            34 -> { // 34: Spruce Log Side (Rich dark evergreen bark)
                val groove = Color.rgb(38, 25, 14)
                val dark = Color.rgb(55, 37, 20)
                val mid = Color.rgb(71, 48, 26)
                val light = Color.rgb(86, 59, 32)
                for (y in 0 until TILE_PIXELS) {
                    for (x in 0 until TILE_PIXELS) {
                        val isGroove = (x == 1 || x == 5 || x == 10 || x == 14)
                        p[y * 16 + x] = when {
                            isGroove -> if ((y + x) % 3 == 0) groove else dark
                            (y * 5 + x) % 4 == 0 -> light
                            else -> mid
                        }
                    }
                }
            }
            35 -> { // 35: Spruce Log Top/Bottom
                val barkEdge = Color.rgb(55, 37, 20)
                val ringColor = Color.rgb(98, 69, 39)
                val woodBase = Color.rgb(122, 89, 52)
                val heart = Color.rgb(84, 58, 32)
                for (y in 0 until TILE_PIXELS) {
                    for (x in 0 until TILE_PIXELS) {
                        val dx = x - 7.5
                        val dy = y - 7.5
                        val r = Math.sqrt(dx * dx + dy * dy)
                        p[y * 16 + x] = when {
                            r > 6.3 -> barkEdge
                            r in 4.6..5.4 || r in 2.6..3.2 -> ringColor
                            r < 1.5 -> heart
                            else -> woodBase
                        }
                    }
                }
            }
            36 -> { // 36: Spruce Leaves (Deep pine needles)
                val leafColors = intArrayOf(
                    Color.argb(255, 42, 74, 44),
                    Color.argb(255, 52, 90, 54),
                    Color.argb(255, 32, 58, 34),
                    Color.argb(255, 62, 102, 64)
                )
                for (y in 0 until TILE_PIXELS) {
                    for (x in 0 until TILE_PIXELS) {
                        val isHole = (x % 4 == 2 && y % 4 == 1) || (x % 4 == 0 && y % 4 == 3)
                        p[y * 16 + x] = if (isHole) Color.argb(0, 0, 0, 0) else leafColors[rng.nextInt(leafColors.size)]
                    }
                }
            }
            37 -> { // 37: Spruce Planks (Warm rich brown boards)
                generatePlanksTile(
                    p, rng,
                    seam = Color.rgb(66, 44, 24),
                    dark = Color.rgb(104, 72, 42),
                    mid = Color.rgb(118, 82, 48),
                    light = Color.rgb(132, 94, 56)
                )
            }
            38 -> { // 38: Dark Oak Log Side (Deep espresso bark)
                val groove = Color.rgb(26, 18, 10)
                val dark = Color.rgb(42, 29, 17)
                val mid = Color.rgb(54, 38, 22)
                for (y in 0 until TILE_PIXELS) {
                    for (x in 0 until TILE_PIXELS) {
                        val isGroove = (x == 0 || x == 3 || x == 8 || x == 12)
                        p[y * 16 + x] = if (isGroove) groove else if ((x + y * 3) % 5 == 0) dark else mid
                    }
                }
            }
            39 -> { // 39: Dark Oak Log Top/Bottom
                val barkEdge = Color.rgb(40, 28, 16)
                val ringColor = Color.rgb(62, 42, 23)
                val woodBase = Color.rgb(78, 53, 30)
                for (y in 0 until TILE_PIXELS) {
                    for (x in 0 until TILE_PIXELS) {
                        val dx = x - 7.5
                        val dy = y - 7.5
                        val r = Math.sqrt(dx * dx + dy * dy)
                        p[y * 16 + x] = when {
                            r > 6.3 -> barkEdge
                            r in 4.4..5.2 || r in 2.4..3.1 -> ringColor
                            else -> woodBase
                        }
                    }
                }
            }
            40 -> { // 40: Dark Oak Leaves (Rich dark emerald forest canopy)
                val leafColors = intArrayOf(
                    Color.argb(255, 36, 74, 22),
                    Color.argb(255, 48, 92, 28),
                    Color.argb(255, 28, 58, 16),
                    Color.argb(255, 58, 106, 36)
                )
                for (y in 0 until TILE_PIXELS) {
                    for (x in 0 until TILE_PIXELS) {
                        val isHole = (x % 4 == 1 && y % 4 == 2) || (x % 4 == 3 && y % 4 == 0)
                        p[y * 16 + x] = if (isHole) Color.argb(0, 0, 0, 0) else leafColors[rng.nextInt(leafColors.size)]
                    }
                }
            }
            41 -> { // 41: Dark Oak Planks (Deep chocolate boards)
                generatePlanksTile(
                    p, rng,
                    seam = Color.rgb(34, 21, 11),
                    dark = Color.rgb(62, 40, 21),
                    mid = Color.rgb(72, 47, 25),
                    light = Color.rgb(84, 55, 30)
                )
            }
            42 -> { // 42: Chest Top/Bottom (Framed oak chest lid)
                val frame = Color.rgb(58, 40, 18)
                val darkWood = Color.rgb(132, 92, 42)
                val midWood = Color.rgb(164, 116, 54)
                val lightWood = Color.rgb(184, 134, 66)
                for (y in 0 until TILE_PIXELS) {
                    for (x in 0 until TILE_PIXELS) {
                        val isOuter = (x == 0 || x == 15 || y == 0 || y == 15)
                        val isInnerTrim = (x == 1 || x == 14 || y == 1 || y == 14)
                        p[y * 16 + x] = when {
                            isOuter -> frame
                            isInnerTrim -> darkWood
                            (x + y) % 5 == 0 -> lightWood
                            else -> midWood
                        }
                    }
                }
            }
            43 -> { // 43: Chest Side (Oak panels + lid seam)
                val frame = Color.rgb(58, 40, 18)
                val darkWood = Color.rgb(122, 84, 38)
                val midWood = Color.rgb(160, 112, 52)
                for (y in 0 until TILE_PIXELS) {
                    for (x in 0 until TILE_PIXELS) {
                        val isBorder = (x == 0 || x == 15 || y == 0 || y == 15 || y == 5)
                        p[y * 16 + x] = when {
                            isBorder -> frame
                            y == 4 || y == 6 -> darkWood
                            else -> midWood
                        }
                    }
                }
            }
            44 -> { // 44: Chest Front (Lid seam + silver/gold clasp latch)
                val frame = Color.rgb(58, 40, 18)
                val darkWood = Color.rgb(122, 84, 38)
                val midWood = Color.rgb(164, 116, 54)
                val latchSilver = Color.rgb(218, 222, 226)
                val latchShade = Color.rgb(138, 144, 152)
                for (y in 0 until TILE_PIXELS) {
                    for (x in 0 until TILE_PIXELS) {
                        val isLatch = (x in 6..9 && y in 4..7)
                        val isLatchCore = (x in 7..8 && y in 5..6)
                        val isBorder = (x == 0 || x == 15 || y == 0 || y == 15 || y == 5)
                        p[y * 16 + x] = when {
                            isLatchCore -> latchSilver
                            isLatch -> latchShade
                            isBorder -> frame
                            y == 4 || y == 6 -> darkWood
                            else -> midWood
                        }
                    }
                }
            }
            45 -> { // 45: Crafting Table Top (Classic 3x3 crafting grid)
                val borderWood = Color.rgb(108, 72, 36)
                val gridLine = Color.rgb(66, 42, 18)
                val squareLight = Color.rgb(172, 128, 76)
                val squareMid = Color.rgb(154, 112, 62)
                for (y in 0 until TILE_PIXELS) {
                    for (x in 0 until TILE_PIXELS) {
                        val isOuter = (x in 0..1 || x in 14..15 || y in 0..1 || y in 14..15)
                        val isGrid = (!isOuter) && ((x - 2) % 4 == 3 || (y - 2) % 4 == 3)
                        p[y * 16 + x] = when {
                            isOuter -> borderWood
                            isGrid -> gridLine
                            (x + y) % 2 == 0 -> squareLight
                            else -> squareMid
                        }
                    }
                }
            }
            46, 47 -> { // 46/47: Crafting Table Side & Front (Oak planks with tools)
                val frame = Color.rgb(88, 58, 28)
                val wood = Color.rgb(152, 112, 66)
                val ironTool = Color.rgb(198, 204, 210)
                val darkIron = Color.rgb(108, 114, 120)
                for (y in 0 until TILE_PIXELS) {
                    for (x in 0 until TILE_PIXELS) {
                        val isFrame = (y in 0..2 || x == 0 || x == 15 || y == 15)
                        val isSaw = (x in 3..5 && y in 5..11)
                        val isHammer = (x in 9..13 && y in 5..7) || (x == 11 && y in 8..12)
                        p[y * 16 + x] = when {
                            isFrame -> frame
                            isSaw -> ironTool
                            isHammer -> if (y <= 7) darkIron else frame
                            else -> wood
                        }
                    }
                }
            }
            48 -> { // 48: Furnace Top/Bottom (Framed stone slab)
                val border = Color.rgb(74, 74, 74)
                val stone = Color.rgb(114, 114, 114)
                val light = Color.rgb(138, 138, 138)
                for (y in 0 until TILE_PIXELS) {
                    for (x in 0 until TILE_PIXELS) {
                        val isEdge = (x == 0 || x == 15 || y == 0 || y == 15)
                        p[y * 16 + x] = if (isEdge) border else if ((x * 3 + y) % 5 == 0) light else stone
                    }
                }
            }
            49 -> { // 49: Furnace Side (Tiled stone masonry)
                val dark = Color.rgb(66, 66, 66)
                val mid = Color.rgb(112, 112, 112)
                val light = Color.rgb(136, 136, 136)
                for (y in 0 until TILE_PIXELS) {
                    for (x in 0 until TILE_PIXELS) {
                        val isSeam = (y == 0 || y == 7 || y == 15 || (x == 8 && y < 8) || (x == 4 && y >= 8))
                        p[y * 16 + x] = if (isSeam) dark else if (rng.nextInt(4) == 0) light else mid
                    }
                }
            }
            50 -> { // 50: Furnace Front (Stone arch + dark hearth + ember bed)
                val dark = Color.rgb(64, 64, 64)
                val stone = Color.rgb(116, 116, 116)
                val mouth = Color.rgb(26, 24, 24)
                val ember = Color.rgb(168, 72, 24)
                for (y in 0 until TILE_PIXELS) {
                    for (x in 0 until TILE_PIXELS) {
                        val isTopVent = (y in 3..5 && x in 4..11)
                        val isArch = (y in 9..14 && x in 4..11) && !(y == 9 && (x == 4 || x == 11))
                        val isEmber = (y == 14 && x in 5..10 && (x + y) % 2 == 0)
                        val isBorder = (x == 0 || x == 15 || y == 0 || y == 15 || y == 7)
                        p[y * 16 + x] = when {
                            isEmber -> ember
                            isArch || isTopVent -> mouth
                            isBorder -> dark
                            else -> stone
                        }
                    }
                }
            }
            51 -> { // 51: Stone Bricks (Chiseled gray brick masonry)
                val mortar = Color.rgb(74, 74, 74)
                val brickMid = Color.rgb(124, 124, 124)
                val brickLight = Color.rgb(144, 144, 144)
                val brickDark = Color.rgb(104, 104, 104)
                for (y in 0 until TILE_PIXELS) {
                    val row = y / 4
                    val offset = if (row % 2 == 0) 0 else 4
                    val isH = (y % 4 == 3)
                    for (x in 0 until TILE_PIXELS) {
                        val isV = ((x + offset) % 8 == 7)
                        p[y * 16 + x] = when {
                            isH || isV -> mortar
                            y % 4 == 0 -> brickLight
                            (x + y) % 5 == 0 -> brickDark
                            else -> brickMid
                        }
                    }
                }
            }
            52 -> generateOreTile(p, rng, Color.rgb(34, 34, 34), Color.rgb(52, 52, 52))       // Coal Ore
            53 -> generateOreTile(p, rng, Color.rgb(212, 168, 134), Color.rgb(164, 122, 92))  // Iron Ore
            54 -> generateOreTile(p, rng, Color.rgb(248, 212, 58), Color.rgb(206, 154, 24))   // Gold Ore
            55 -> generateOreTile(p, rng, Color.rgb(66, 236, 232), Color.rgb(32, 184, 188))   // Diamond Ore
            56 -> generateMineralBlockTile(
                p,
                outer = Color.rgb(176, 176, 176),
                bevelLight = Color.rgb(242, 242, 242),
                mid = Color.rgb(218, 218, 218),
                bevelDark = Color.rgb(148, 148, 148)
            ) // Iron Block
            57 -> generateMineralBlockTile(
                p,
                outer = Color.rgb(204, 152, 24),
                bevelLight = Color.rgb(255, 240, 118),
                mid = Color.rgb(246, 206, 52),
                bevelDark = Color.rgb(186, 134, 16)
            ) // Gold Block
            58 -> generateMineralBlockTile(
                p,
                outer = Color.rgb(42, 176, 176),
                bevelLight = Color.rgb(164, 250, 248),
                mid = Color.rgb(92, 228, 224),
                bevelDark = Color.rgb(36, 156, 156)
            ) // Diamond Block
        }
        return p
    }

    private fun generatePlanksTile(p: IntArray, rng: Random, seam: Int, dark: Int, mid: Int, light: Int) {
        for (y in 0 until TILE_PIXELS) {
            val isH = (y == 3 || y == 7 || y == 11 || y == 15)
            for (x in 0 until TILE_PIXELS) {
                val isV = (y < 4 && x == 8) ||
                        (y in 4..7 && (x == 3 || x == 13)) ||
                        (y in 8..11 && x == 9) ||
                        (y in 12..15 && (x == 4 || x == 14))
                p[y * 16 + x] = if (isH || isV) seam else when (rng.nextInt(3)) {
                    0 -> light
                    1 -> dark
                    else -> mid
                }
            }
        }
    }

    private fun generateOreTile(p: IntArray, rng: Random, oreBright: Int, oreShade: Int) {
        val stoneColors = intArrayOf(
            Color.rgb(115, 115, 115),
            Color.rgb(98, 98, 98),
            Color.rgb(132, 132, 132)
        )
        for (i in p.indices) {
            p[i] = stoneColors[rng.nextInt(stoneColors.size)]
        }
        // Classic Minecraft scattered mineral flecks embedded in stone
        val flecks = arrayOf(
            3 to 3, 4 to 3, 4 to 4,
            10 to 2, 11 to 2, 11 to 3, 12 to 3,
            6 to 7, 7 to 7, 7 to 8, 8 to 8,
            2 to 10, 3 to 10, 3 to 11,
            11 to 11, 12 to 11, 12 to 12, 13 to 12,
            7 to 13, 8 to 13, 8 to 14
        )
        for ((idx, pt) in flecks.withIndex()) {
            val (x, y) = pt
            p[y * 16 + x] = if (idx % 3 == 0) oreShade else oreBright
        }
    }

    private fun generateMineralBlockTile(p: IntArray, outer: Int, bevelLight: Int, mid: Int, bevelDark: Int) {
        for (y in 0 until TILE_PIXELS) {
            for (x in 0 until TILE_PIXELS) {
                p[y * 16 + x] = when {
                    x == 0 || x == 15 || y == 0 || y == 15 -> outer
                    x == 1 || y == 1 -> bevelLight
                    x == 14 || y == 14 -> bevelDark
                    (x in 3..5 && y in 3..5) -> bevelLight
                    else -> mid
                }
            }
        }
    }
}
