package com.example.game.engine

/**
 * Defines all 34 voxel block types (14 core + 20 added in 1.1.6),
 * their texture atlas indices, transparency, hardness, and UI metadata.
 */
enum class BlockType(
    val id: Byte,
    val displayName: String,
    val isSolid: Boolean,
    val isTransparent: Boolean,
    val isFluid: Boolean,
    val lightLevel: Int,
    // Atlas coordinates: index (0..63) in 8x8 atlas grid
    val topTex: Int,
    val bottomTex: Int,
    val sideTex: Int,
    val frontTex: Int = sideTex,
    val uiColor: Long
) {
    AIR(
        id = 0,
        displayName = "Air",
        isSolid = false,
        isTransparent = true,
        isFluid = false,
        lightLevel = 0,
        topTex = 0, bottomTex = 0, sideTex = 0,
        uiColor = 0x00000000
    ),
    GRASS(
        id = 1,
        displayName = "Grass Block",
        isSolid = true,
        isTransparent = false,
        isFluid = false,
        lightLevel = 0,
        topTex = 0, bottomTex = 2, sideTex = 1,
        uiColor = 0xFF5B8C33
    ),
    DIRT(
        id = 2,
        displayName = "Dirt",
        isSolid = true,
        isTransparent = false,
        isFluid = false,
        lightLevel = 0,
        topTex = 2, bottomTex = 2, sideTex = 2,
        uiColor = 0xFF866043
    ),
    STONE(
        id = 3,
        displayName = "Stone",
        isSolid = true,
        isTransparent = false,
        isFluid = false,
        lightLevel = 0,
        topTex = 3, bottomTex = 3, sideTex = 3,
        uiColor = 0xFF7A7A7A
    ),
    COBBLESTONE(
        id = 4,
        displayName = "Cobblestone",
        isSolid = true,
        isTransparent = false,
        isFluid = false,
        lightLevel = 0,
        topTex = 4, bottomTex = 4, sideTex = 4,
        uiColor = 0xFF656565
    ),
    OAK_WOOD(
        id = 5,
        displayName = "Oak Log",
        isSolid = true,
        isTransparent = false,
        isFluid = false,
        lightLevel = 0,
        topTex = 6, bottomTex = 6, sideTex = 5,
        uiColor = 0xFF6C5331
    ),
    OAK_LEAVES(
        id = 6,
        displayName = "Oak Leaves",
        isSolid = true,
        isTransparent = true,
        isFluid = false,
        lightLevel = 0,
        topTex = 7, bottomTex = 7, sideTex = 7,
        uiColor = 0xFF355E1B
    ),
    WOOD_PLANKS(
        id = 7,
        displayName = "Oak Planks",
        isSolid = true,
        isTransparent = false,
        isFluid = false,
        lightLevel = 0,
        topTex = 8, bottomTex = 8, sideTex = 8,
        uiColor = 0xFFA17C4D
    ),
    BRICK(
        id = 8,
        displayName = "Bricks",
        isSolid = true,
        isTransparent = false,
        isFluid = false,
        lightLevel = 0,
        topTex = 9, bottomTex = 9, sideTex = 9,
        uiColor = 0xFF994E3E
    ),
    SAND(
        id = 9,
        displayName = "Sand",
        isSolid = true,
        isTransparent = false,
        isFluid = false,
        lightLevel = 0,
        topTex = 10, bottomTex = 10, sideTex = 10,
        uiColor = 0xFFD8CF9B
    ),
    GLASS(
        id = 10,
        displayName = "Glass",
        isSolid = true,
        isTransparent = true,
        isFluid = false,
        lightLevel = 0,
        topTex = 11, bottomTex = 11, sideTex = 11,
        uiColor = 0x88C4E8FF
    ),
    WATER(
        id = 11,
        displayName = "Water",
        isSolid = false,
        isTransparent = true,
        isFluid = true,
        lightLevel = 0,
        topTex = 12, bottomTex = 12, sideTex = 12,
        uiColor = 0xAA2B65EC
    ),
    GLOWSTONE(
        id = 12,
        displayName = "Glowstone",
        isSolid = true,
        isTransparent = false,
        isFluid = false,
        lightLevel = 15,
        topTex = 13, bottomTex = 13, sideTex = 13,
        uiColor = 0xFFFFDA68
    ),
    BEDROCK(
        id = 13,
        displayName = "Bedrock",
        isSolid = true,
        isTransparent = false,
        isFluid = false,
        lightLevel = 0,
        topTex = 14, bottomTex = 14, sideTex = 14,
        uiColor = 0xFF333333
    ),
    BOOKSHELF(
        id = 14,
        displayName = "Bookshelf",
        isSolid = true,
        isTransparent = false,
        isFluid = false,
        lightLevel = 0,
        topTex = 8, bottomTex = 8, sideTex = 15,
        uiColor = 0xFF8A5A36
    ),

    // ---------------- 20 NEW BLOCKS IN 1.1.6 ----------------
    BIRCH_LOG(
        id = 15,
        displayName = "Birch Log",
        isSolid = true,
        isTransparent = false,
        isFluid = false,
        lightLevel = 0,
        topTex = 31, bottomTex = 31, sideTex = 30,
        uiColor = 0xFFDAD5CE
    ),
    BIRCH_PLANKS(
        id = 16,
        displayName = "Birch Planks",
        isSolid = true,
        isTransparent = false,
        isFluid = false,
        lightLevel = 0,
        topTex = 33, bottomTex = 33, sideTex = 33,
        uiColor = 0xFFC8B77E
    ),
    BIRCH_LEAVES(
        id = 17,
        displayName = "Birch Leaves",
        isSolid = true,
        isTransparent = true,
        isFluid = false,
        lightLevel = 0,
        topTex = 32, bottomTex = 32, sideTex = 32,
        uiColor = 0xFF638A3E
    ),
    SPRUCE_LOG(
        id = 18,
        displayName = "Spruce Log",
        isSolid = true,
        isTransparent = false,
        isFluid = false,
        lightLevel = 0,
        topTex = 35, bottomTex = 35, sideTex = 34,
        uiColor = 0xFF422C17
    ),
    SPRUCE_PLANKS(
        id = 19,
        displayName = "Spruce Planks",
        isSolid = true,
        isTransparent = false,
        isFluid = false,
        lightLevel = 0,
        topTex = 37, bottomTex = 37, sideTex = 37,
        uiColor = 0xFF75522F
    ),
    SPRUCE_LEAVES(
        id = 20,
        displayName = "Spruce Leaves",
        isSolid = true,
        isTransparent = true,
        isFluid = false,
        lightLevel = 0,
        topTex = 36, bottomTex = 36, sideTex = 36,
        uiColor = 0xFF2B4D2B
    ),
    DARK_OAK_LOG(
        id = 21,
        displayName = "Dark Oak Log",
        isSolid = true,
        isTransparent = false,
        isFluid = false,
        lightLevel = 0,
        topTex = 39, bottomTex = 39, sideTex = 38,
        uiColor = 0xFF332415
    ),
    DARK_OAK_PLANKS(
        id = 22,
        displayName = "Dark Oak Planks",
        isSolid = true,
        isTransparent = false,
        isFluid = false,
        lightLevel = 0,
        topTex = 41, bottomTex = 41, sideTex = 41,
        uiColor = 0xFF472E19
    ),
    DARK_OAK_LEAVES(
        id = 23,
        displayName = "Dark Oak Leaves",
        isSolid = true,
        isTransparent = true,
        isFluid = false,
        lightLevel = 0,
        topTex = 40, bottomTex = 40, sideTex = 40,
        uiColor = 0xFF284D18
    ),
    CHEST(
        id = 24,
        displayName = "Chest",
        isSolid = true,
        isTransparent = false,
        isFluid = false,
        lightLevel = 0,
        topTex = 42, bottomTex = 42, sideTex = 43, frontTex = 44,
        uiColor = 0xFFA57232
    ),
    CRAFTING_TABLE(
        id = 25,
        displayName = "Crafting Table",
        isSolid = true,
        isTransparent = false,
        isFluid = false,
        lightLevel = 0,
        topTex = 45, bottomTex = 8, sideTex = 46, frontTex = 47,
        uiColor = 0xFF9C6938
    ),
    FURNACE(
        id = 26,
        displayName = "Furnace",
        isSolid = true,
        isTransparent = false,
        isFluid = false,
        lightLevel = 0,
        topTex = 48, bottomTex = 48, sideTex = 49, frontTex = 50,
        uiColor = 0xFF686868
    ),
    STONE_BRICKS(
        id = 27,
        displayName = "Stone Bricks",
        isSolid = true,
        isTransparent = false,
        isFluid = false,
        lightLevel = 0,
        topTex = 51, bottomTex = 51, sideTex = 51,
        uiColor = 0xFF7B7B7B
    ),
    COAL_ORE(
        id = 28,
        displayName = "Coal Ore",
        isSolid = true,
        isTransparent = false,
        isFluid = false,
        lightLevel = 0,
        topTex = 52, bottomTex = 52, sideTex = 52,
        uiColor = 0xFF424242
    ),
    IRON_ORE(
        id = 29,
        displayName = "Iron Ore",
        isSolid = true,
        isTransparent = false,
        isFluid = false,
        lightLevel = 0,
        topTex = 53, bottomTex = 53, sideTex = 53,
        uiColor = 0xFFA88E79
    ),
    GOLD_ORE(
        id = 30,
        displayName = "Gold Ore",
        isSolid = true,
        isTransparent = false,
        isFluid = false,
        lightLevel = 0,
        topTex = 54, bottomTex = 54, sideTex = 54,
        uiColor = 0xFFE6C545
    ),
    DIAMOND_ORE(
        id = 31,
        displayName = "Diamond Ore",
        isSolid = true,
        isTransparent = false,
        isFluid = false,
        lightLevel = 0,
        topTex = 55, bottomTex = 55, sideTex = 55,
        uiColor = 0xFF4CE1E1
    ),
    IRON_BLOCK(
        id = 32,
        displayName = "Iron Block",
        isSolid = true,
        isTransparent = false,
        isFluid = false,
        lightLevel = 0,
        topTex = 56, bottomTex = 56, sideTex = 56,
        uiColor = 0xFFD9D9D9
    ),
    GOLD_BLOCK(
        id = 33,
        displayName = "Gold Block",
        isSolid = true,
        isTransparent = false,
        isFluid = false,
        lightLevel = 0,
        topTex = 57, bottomTex = 57, sideTex = 57,
        uiColor = 0xFFF5D033
    ),
    DIAMOND_BLOCK(
        id = 34,
        displayName = "Diamond Block",
        isSolid = true,
        isTransparent = false,
        isFluid = false,
        lightLevel = 0,
        topTex = 58, bottomTex = 58, sideTex = 58,
        uiColor = 0xFF53E2E2
    );

    companion object {
        private val BY_ID = Array(64) { id -> values().firstOrNull { it.id == id.toByte() } ?: AIR }
        fun fromId(id: Byte): BlockType {
            val intId = id.toInt()
            return if (intId in 0..63) BY_ID[intId] else AIR
        }

        /** All blocks selectable in creative mode (excludes Air and Bedrock) */
        val CREATIVE_INVENTORY = listOf(
            // Nature
            GRASS, DIRT, SAND, WATER,
            OAK_WOOD, OAK_LEAVES,
            BIRCH_LOG, BIRCH_LEAVES,
            SPRUCE_LOG, SPRUCE_LEAVES,
            DARK_OAK_LOG, DARK_OAK_LEAVES,
            // Building & Wood
            STONE, COBBLESTONE, STONE_BRICKS, BRICK,
            WOOD_PLANKS, BIRCH_PLANKS, SPRUCE_PLANKS, DARK_OAK_PLANKS,
            GLASS, BOOKSHELF,
            // Functional & Ores & Mineral Blocks
            CHEST, CRAFTING_TABLE, FURNACE, GLOWSTONE,
            COAL_ORE, IRON_ORE, GOLD_ORE, DIAMOND_ORE,
            IRON_BLOCK, GOLD_BLOCK, DIAMOND_BLOCK
        )

        /** Default 9 quick-access slots in the mobile hotbar (starts empty) */
        val DEFAULT_HOTBAR = List(9) { AIR }
    }
}

/** Authentic MCPE block hardness destruction time in seconds */
val BlockType.breakTimeSec: Float
    get() = when (this) {
        BlockType.AIR -> 0.0f
        BlockType.OAK_LEAVES, BlockType.BIRCH_LEAVES, BlockType.SPRUCE_LEAVES, BlockType.DARK_OAK_LEAVES -> 0.35f
        BlockType.GLASS -> 0.40f
        BlockType.GLOWSTONE -> 0.50f
        BlockType.SAND -> 0.65f
        BlockType.GRASS, BlockType.DIRT -> 0.75f
        BlockType.BOOKSHELF -> 1.4f
        BlockType.WOOD_PLANKS, BlockType.BIRCH_PLANKS, BlockType.SPRUCE_PLANKS, BlockType.DARK_OAK_PLANKS,
        BlockType.OAK_WOOD, BlockType.BIRCH_LOG, BlockType.SPRUCE_LOG, BlockType.DARK_OAK_LOG,
        BlockType.CHEST, BlockType.CRAFTING_TABLE -> 1.6f
        BlockType.BRICK, BlockType.STONE_BRICKS -> 2.0f
        BlockType.STONE, BlockType.COBBLESTONE, BlockType.FURNACE,
        BlockType.COAL_ORE, BlockType.IRON_ORE, BlockType.GOLD_ORE, BlockType.DIAMOND_ORE,
        BlockType.IRON_BLOCK, BlockType.GOLD_BLOCK, BlockType.DIAMOND_BLOCK -> 2.2f
        BlockType.BEDROCK, BlockType.WATER -> 9999f
    }
