package com.example.game.engine

import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sign

data class RaycastHit(
    val hitX: Int,
    val hitY: Int,
    val hitZ: Int,
    val normalX: Int,
    val normalY: Int,
    val normalZ: Int,
    val block: BlockType
)

enum class BiomeType {
    PLAINS,
    BIRCH_FOREST,
    DARK_FOREST,
    SPRUCE_TAIGA,
    DESERT,
    MOUNTAINS
}

/**
 * Manages multi-biome procedural generation (forests, deserts, mountains, caves, ores),
 * chunk storage, block manipulation, world delta tracking, and 3D DDA voxel raycasting.
 */
class VoxelWorld(
    var seed: Long = 424242L,
    var worldType: String = "infinite" // "infinite" or "flat"
) {

    private val chunks = ConcurrentHashMap<Long, Chunk>()
    private var perlin = PerlinNoise(seed)

    // Tracks placed or broken blocks for auto-save delta persistence
    val blockDeltas = ConcurrentHashMap<String, Byte>()

    val SEA_LEVEL = 20
    val WORLD_RADIUS = 2 // -2..2 in chunk coords = 5x5 = 25 chunks (80x80 blocks)

    init {
        generateWorld()
    }

    private fun chunkKey(cx: Int, cz: Int): Long {
        return (cx.toLong() and 0xFFFFFFFFL) or ((cz.toLong() and 0xFFFFFFFFL) shl 32)
    }

    fun getChunk(cx: Int, cz: Int): Chunk? = chunks[chunkKey(cx, cz)]

    fun getAllChunks(): Collection<Chunk> = chunks.values

    fun getBlock(x: Int, y: Int, z: Int): BlockType {
        if (y < 0 || y >= Chunk.HEIGHT) return BlockType.AIR
        val cx = floor(x / 16.0).toInt()
        val cz = floor(z / 16.0).toInt()
        val chunk = getChunk(cx, cz) ?: return BlockType.AIR
        val lx = (x % 16 + 16) % 16
        val lz = (z % 16 + 16) % 16
        return chunk.getBlock(lx, y, lz)
    }

    fun setBlock(x: Int, y: Int, z: Int, type: BlockType) {
        if (y < 0 || y >= Chunk.HEIGHT) return
        val cx = floor(x / 16.0).toInt()
        val cz = floor(z / 16.0).toInt()
        val chunk = getChunk(cx, cz) ?: return
        val lx = (x % 16 + 16) % 16
        val lz = (z % 16 + 16) % 16

        chunk.setBlock(lx, y, lz, type)
        // Record modification delta for auto-save persistence
        blockDeltas["$x,$y,$z"] = type.id

        // Mark neighbor chunks dirty if modified on chunk boundaries
        if (lx == 0) getChunk(cx - 1, cz)?.isDirty = true
        if (lx == 15) getChunk(cx + 1, cz)?.isDirty = true
        if (lz == 0) getChunk(cx, cz - 1)?.isDirty = true
        if (lz == 15) getChunk(cx, cz + 1)?.isDirty = true
    }

    private fun setBlockGenerated(x: Int, y: Int, z: Int, type: BlockType) {
        if (y < 0 || y >= Chunk.HEIGHT) return
        val cx = floor(x / 16.0).toInt()
        val cz = floor(z / 16.0).toInt()
        val chunk = getChunk(cx, cz) ?: return
        val lx = (x % 16 + 16) % 16
        val lz = (z % 16 + 16) % 16
        chunk.setBlockFast(lx, y, lz, type.id)
    }

    /**
     * Resets world parameters, regenerates base terrain, and applies saved block deltas.
     */
    fun resetWith(newSeed: Long, newWorldType: String, deltas: Map<String, Byte> = emptyMap()) {
        this.seed = newSeed
        this.worldType = if (newWorldType.equals("flat", ignoreCase = true)) "flat" else "infinite"
        this.perlin = PerlinNoise(newSeed)
        this.blockDeltas.clear()

        generateWorld()

        if (deltas.isNotEmpty()) {
            applyBlockDeltas(deltas)
        }
    }

    /**
     * Applies saved block modifications on top of the generated base terrain.
     */
    fun applyBlockDeltas(deltas: Map<String, Byte>) {
        blockDeltas.putAll(deltas)
        for ((key, byteId) in deltas) {
            val parts = key.split(",")
            if (parts.size == 3) {
                val x = parts[0].toIntOrNull() ?: continue
                val y = parts[1].toIntOrNull() ?: continue
                val z = parts[2].toIntOrNull() ?: continue
                if (y in 0 until Chunk.HEIGHT) {
                    val cx = floor(x / 16.0).toInt()
                    val cz = floor(z / 16.0).toInt()
                    val chunk = getChunk(cx, cz) ?: continue
                    val lx = (x % 16 + 16) % 16
                    val lz = (z % 16 + 16) % 16
                    chunk.setBlock(lx, y, lz, BlockType.fromId(byteId))
                }
            }
        }
    }

    fun getBiomeAt(wx: Int, wz: Int): BiomeType {
        val temp = perlin.octaveNoise2D((wx + 512) * 0.014f, (wz - 317) * 0.014f, 2, 0.5f)
        val moisture = perlin.octaveNoise2D((wx - 841) * 0.016f, (wz + 619) * 0.016f, 2, 0.5f)
        val ridge = perlin.octaveNoise2D((wx + 193) * 0.018f, (wz + 743) * 0.018f, 3, 0.5f)

        return when {
            ridge > 0.22f -> BiomeType.MOUNTAINS
            temp > 0.16f && moisture < 0.02f -> BiomeType.DESERT
            temp < -0.14f -> BiomeType.SPRUCE_TAIGA
            moisture > 0.14f -> BiomeType.DARK_FOREST
            moisture > -0.04f && temp > -0.08f -> BiomeType.BIRCH_FOREST
            else -> BiomeType.PLAINS
        }
    }

    /**
     * Procedurally generates multi-biome terrain with rolling hills, deserts, mountains,
     * water lakes, 3D underground caves, Coal/Iron/Gold/Diamond ores, and 4 tree species.
     */
    fun generateWorld() {
        chunks.clear()

        if (worldType.equals("flat", ignoreCase = true)) {
            // Authentic Minecraft Bedrock Flat: 1 Bedrock (Y=0), 2 Dirt (Y=1, 2), 1 Grass (Y=3)
            for (cz in -WORLD_RADIUS..WORLD_RADIUS) {
                for (cx in -WORLD_RADIUS..WORLD_RADIUS) {
                    val chunk = Chunk(cx, cz)
                    for (lz in 0 until Chunk.SIZE_Z) {
                        for (lx in 0 until Chunk.SIZE_X) {
                            chunk.setBlockFast(lx, 0, lz, BlockType.BEDROCK.id)
                            chunk.setBlockFast(lx, 1, lz, BlockType.DIRT.id)
                            chunk.setBlockFast(lx, 2, lz, BlockType.DIRT.id)
                            chunk.setBlockFast(lx, 3, lz, BlockType.GRASS.id)
                        }
                    }
                    chunk.isDirty = true
                    chunks[chunkKey(cx, cz)] = chunk
                }
            }
            return
        }

        // 1. Multi-Biome Terrain, Caves & Ores
        for (cz in -WORLD_RADIUS..WORLD_RADIUS) {
            for (cx in -WORLD_RADIUS..WORLD_RADIUS) {
                val chunk = Chunk(cx, cz)
                val baseWorldX = cx * Chunk.SIZE_X
                val baseWorldZ = cz * Chunk.SIZE_Z

                for (lz in 0 until Chunk.SIZE_Z) {
                    for (lx in 0 until Chunk.SIZE_X) {
                        val wx = baseWorldX + lx
                        val wz = baseWorldZ + lz
                        val biome = getBiomeAt(wx, wz)

                        // Smooth multi-octave terrain elevation
                        val baseElev = perlin.octaveNoise2D(wx * 0.018f, wz * 0.018f, 4, 0.48f)
                        val detail = perlin.octaveNoise2D(wx * 0.07f, wz * 0.07f, 2, 0.5f) * 2.5f
                        val mountainBoost = if (biome == BiomeType.MOUNTAINS) {
                            val peakNoise = abs(perlin.octaveNoise2D((wx + 99) * 0.03f, (wz - 99) * 0.03f, 3, 0.5f))
                            10f + peakNoise * 20f
                        } else if (biome == BiomeType.DESERT) {
                            -2f
                        } else {
                            0f
                        }

                        val rawHeight = 23f + baseElev * 15f + detail + mountainBoost
                        val height = rawHeight.toInt().coerceIn(5, Chunk.HEIGHT - 10)

                        // Layer 0: Bedrock floor
                        chunk.setBlockFast(lx, 0, lz, BlockType.BEDROCK.id)

                        // Subsurface stone & ores
                        val stoneTop = (height - 4).coerceAtLeast(1)
                        for (y in 1..stoneTop) {
                            // 3D Cave carving for y >= 3 (avoid flooding ocean floors near sea level)
                            if (y >= 3 && (height > SEA_LEVEL + 1 || y < SEA_LEVEL - 4)) {
                                val c1 = perlin.noise3D(wx * 0.075f, y * 0.095f, wz * 0.075f)
                                val c2 = perlin.noise3D((wx + 211) * 0.085f, (y + 37) * 0.105f, (wz - 149) * 0.085f)
                                if (abs(c1) < 0.085f && abs(c2) < 0.14f) {
                                    // Carved cave air pocket
                                    continue
                                }
                            }

                            // Natural clustered ore veins using 3D noise pockets
                            val oreNoise = perlin.noise3D(wx * 0.24f, y * 0.26f, wz * 0.24f)
                            val blockId = when {
                                y in 2..11 && oreNoise > 0.42f -> BlockType.DIAMOND_ORE.id
                                y in 4..18 && oreNoise < -0.40f -> BlockType.GOLD_ORE.id
                                y in 4..32 && oreNoise in 0.30f..0.41f -> BlockType.IRON_ORE.id
                                y in 6..44 && oreNoise in -0.39f..-0.28f -> BlockType.COAL_ORE.id
                                else -> BlockType.STONE.id
                            }
                            chunk.setBlockFast(lx, y, lz, blockId)
                        }

                        // Sub-surface & surface layers by Biome
                        when (biome) {
                            BiomeType.DESERT -> {
                                for (y in (stoneTop + 1)..height) {
                                    chunk.setBlockFast(lx, y, lz, BlockType.SAND.id)
                                }
                            }
                            BiomeType.MOUNTAINS -> {
                                for (y in (stoneTop + 1) until height) {
                                    chunk.setBlockFast(
                                        lx, y, lz,
                                        if (height >= 36) BlockType.COBBLESTONE.id else BlockType.DIRT.id
                                    )
                                }
                                val surfaceId = when {
                                    height >= 36 -> BlockType.STONE.id
                                    height <= SEA_LEVEL + 1 -> BlockType.SAND.id
                                    else -> BlockType.GRASS.id
                                }
                                chunk.setBlockFast(lx, height, lz, surfaceId)
                            }
                            else -> {
                                for (y in (stoneTop + 1) until height) {
                                    chunk.setBlockFast(lx, y, lz, BlockType.DIRT.id)
                                }
                                val surfaceId = if (height <= SEA_LEVEL + 1) BlockType.SAND.id else BlockType.GRASS.id
                                chunk.setBlockFast(lx, height, lz, surfaceId)
                            }
                        }

                        // Fill water lakes & ocean basins up to SEA_LEVEL
                        if (height < SEA_LEVEL) {
                            for (y in (height + 1)..SEA_LEVEL) {
                                chunk.setBlockFast(lx, y, lz, BlockType.WATER.id)
                            }
                        }
                    }
                }
                chunk.isDirty = true
                chunks[chunkKey(cx, cz)] = chunk
            }
        }

        // 2. Biome-Specific Trees (Oak, Birch, Spruce, Dark Oak)
        val treeRng = java.util.Random(seed + 999)
        for (cz in -WORLD_RADIUS..WORLD_RADIUS) {
            for (cx in -WORLD_RADIUS..WORLD_RADIUS) {
                val baseWorldX = cx * Chunk.SIZE_X
                val baseWorldZ = cz * Chunk.SIZE_Z

                for (lz in 2 until Chunk.SIZE_Z - 2) {
                    for (lx in 2 until Chunk.SIZE_X - 2) {
                        val wx = baseWorldX + lx
                        val wz = baseWorldZ + lz

                        // Keep spawn point (0, 0) unobstructed
                        if (abs(wx) <= 2 && abs(wz) <= 2) continue

                        val topY = getTopSolidBlockY(wx, wz)
                        if (topY <= SEA_LEVEL || getBlock(wx, topY, wz) != BlockType.GRASS) continue

                        val biome = getBiomeAt(wx, wz)
                        val chance = when (biome) {
                            BiomeType.DESERT -> 0f
                            BiomeType.PLAINS -> 0.012f
                            BiomeType.BIRCH_FOREST -> 0.055f
                            BiomeType.DARK_FOREST -> 0.065f
                            BiomeType.SPRUCE_TAIGA -> 0.050f
                            BiomeType.MOUNTAINS -> 0.022f
                        }

                        if (treeRng.nextFloat() < chance) {
                            when (biome) {
                                BiomeType.BIRCH_FOREST -> placeStandardTree(
                                    wx, topY + 1, wz,
                                    log = BlockType.BIRCH_LOG,
                                    leaves = BlockType.BIRCH_LEAVES,
                                    trunkHeight = 5 + treeRng.nextInt(2)
                                )
                                BiomeType.SPRUCE_TAIGA, BiomeType.MOUNTAINS -> placeSpruceTree(
                                    wx, topY + 1, wz,
                                    height = 6 + treeRng.nextInt(3)
                                )
                                BiomeType.DARK_FOREST -> placeDarkOakTree(
                                    wx, topY + 1, wz,
                                    trunkHeight = 4 + treeRng.nextInt(2)
                                )
                                else -> placeStandardTree(
                                    wx, topY + 1, wz,
                                    log = BlockType.OAK_WOOD,
                                    leaves = BlockType.OAK_LEAVES,
                                    trunkHeight = 4 + treeRng.nextInt(2)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Mark all chunks dirty for progressive background meshing
        for (chunk in chunks.values) {
            chunk.isDirty = true
        }
    }

    private fun placeStandardTree(
        rootX: Int, rootY: Int, rootZ: Int,
        log: BlockType, leaves: BlockType, trunkHeight: Int
    ) {
        for (y in 0 until trunkHeight) {
            setBlockGenerated(rootX, rootY + y, rootZ, log)
        }

        val leafBaseY = rootY + trunkHeight - 2
        for (dy in 0..2) {
            val radius = if (dy == 2) 1 else 2
            for (dx in -radius..radius) {
                for (dz in -radius..radius) {
                    if (abs(dx) == radius && abs(dz) == radius && dy != 0) continue
                    val targetX = rootX + dx
                    val targetY = leafBaseY + dy
                    val targetZ = rootZ + dz
                    if (getBlock(targetX, targetY, targetZ) == BlockType.AIR) {
                        setBlockGenerated(targetX, targetY, targetZ, leaves)
                    }
                }
            }
        }
    }

    private fun placeSpruceTree(rootX: Int, rootY: Int, rootZ: Int, height: Int) {
        for (y in 0 until height) {
            setBlockGenerated(rootX, rootY + y, rootZ, BlockType.SPRUCE_LOG)
        }

        // Conical pine needle tiers
        for (y in 2..height) {
            val distFromTop = height - y
            val radius = when {
                distFromTop == 0 -> 0
                distFromTop == 1 || distFromTop == 3 -> 1
                else -> 2
            }
            for (dx in -radius..radius) {
                for (dz in -radius..radius) {
                    if (radius == 2 && abs(dx) == 2 && abs(dz) == 2) continue
                    val tx = rootX + dx
                    val ty = rootY + y
                    val tz = rootZ + dz
                    if (getBlock(tx, ty, tz) == BlockType.AIR) {
                        setBlockGenerated(tx, ty, tz, BlockType.SPRUCE_LEAVES)
                    }
                }
            }
        }
        // Top cap leaf
        if (getBlock(rootX, rootY + height, rootZ) == BlockType.AIR) {
            setBlockGenerated(rootX, rootY + height, rootZ, BlockType.SPRUCE_LEAVES)
        }
    }

    private fun placeDarkOakTree(rootX: Int, rootY: Int, rootZ: Int, trunkHeight: Int) {
        for (y in 0 until trunkHeight) {
            setBlockGenerated(rootX, rootY + y, rootZ, BlockType.DARK_OAK_LOG)
        }

        val canopyBase = rootY + trunkHeight - 1
        for (dy in 0..2) {
            val radius = if (dy == 2) 1 else 2
            for (dx in -radius..radius) {
                for (dz in -radius..radius) {
                    if (dy == 2 && abs(dx) == 1 && abs(dz) == 1) continue
                    val tx = rootX + dx
                    val ty = canopyBase + dy
                    val tz = rootZ + dz
                    if (getBlock(tx, ty, tz) == BlockType.AIR) {
                        setBlockGenerated(tx, ty, tz, BlockType.DARK_OAK_LEAVES)
                    }
                }
            }
        }
    }

    /**
     * Raycasts from (origin) along (direction) up to maxDistance using
     * the Amanatides & Woo 3D Digital Differential Analyzer (DDA) grid traversal algorithm.
     */
    fun raycast(
        originX: Float, originY: Float, originZ: Float,
        dirX: Float, dirY: Float, dirZ: Float,
        maxDistance: Float = 6.0f
    ): RaycastHit? {
        var currentX = floor(originX.toDouble()).toInt()
        var currentY = floor(originY.toDouble()).toInt()
        var currentZ = floor(originZ.toDouble()).toInt()

        val stepX = sign(dirX).toInt()
        val stepY = sign(dirY).toInt()
        val stepZ = sign(dirZ).toInt()

        val tDeltaX = if (dirX != 0f) abs(1.0f / dirX) else Float.MAX_VALUE
        val tDeltaY = if (dirY != 0f) abs(1.0f / dirY) else Float.MAX_VALUE
        val tDeltaZ = if (dirZ != 0f) abs(1.0f / dirZ) else Float.MAX_VALUE

        val nextVoxelBoundaryX = if (stepX > 0) currentX + 1.0f else currentX.toFloat()
        val nextVoxelBoundaryY = if (stepY > 0) currentY + 1.0f else currentY.toFloat()
        val nextVoxelBoundaryZ = if (stepZ > 0) currentZ + 1.0f else currentZ.toFloat()

        var tMaxX = if (dirX != 0f) (nextVoxelBoundaryX - originX) / dirX else Float.MAX_VALUE
        var tMaxY = if (dirY != 0f) (nextVoxelBoundaryY - originY) / dirY else Float.MAX_VALUE
        var tMaxZ = if (dirZ != 0f) (nextVoxelBoundaryZ - originZ) / dirZ else Float.MAX_VALUE

        var normalX = 0
        var normalY = 0
        var normalZ = 0
        var distanceTraveled = 0f

        while (distanceTraveled <= maxDistance) {
            val block = getBlock(currentX, currentY, currentZ)
            if (block != BlockType.AIR && !block.isFluid) {
                return RaycastHit(currentX, currentY, currentZ, normalX, normalY, normalZ, block)
            }

            if (tMaxX < tMaxY) {
                if (tMaxX < tMaxZ) {
                    distanceTraveled = tMaxX
                    tMaxX += tDeltaX
                    currentX += stepX
                    normalX = -stepX
                    normalY = 0
                    normalZ = 0
                } else {
                    distanceTraveled = tMaxZ
                    tMaxZ += tDeltaZ
                    currentZ += stepZ
                    normalX = 0
                    normalY = 0
                    normalZ = -stepZ
                }
            } else {
                if (tMaxY < tMaxZ) {
                    distanceTraveled = tMaxY
                    tMaxY += tDeltaY
                    currentY += stepY
                    normalX = 0
                    normalY = -stepY
                    normalZ = 0
                } else {
                    distanceTraveled = tMaxZ
                    tMaxZ += tDeltaZ
                    currentZ += stepZ
                    normalX = 0
                    normalY = 0
                    normalZ = -stepZ
                }
            }
        }
        return null
    }

    /**
     * Returns the highest solid block Y coordinate at world coordinate (x, z).
     */
    fun getTopSolidBlockY(x: Int, z: Int): Int {
        if (worldType.equals("flat", ignoreCase = true)) return 3
        for (y in Chunk.HEIGHT - 1 downTo 0) {
            val b = getBlock(x, y, z)
            if (b != BlockType.AIR && !b.isFluid) return y
        }
        return SEA_LEVEL
    }
}
