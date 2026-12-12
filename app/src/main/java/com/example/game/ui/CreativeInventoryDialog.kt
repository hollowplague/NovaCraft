package com.example.game.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.game.engine.BlockType
import kotlin.math.roundToInt

enum class CreativeGroup(val label: String, val iconBlock: BlockType) {
    CHEST("Chest", BlockType.CHEST),
    SEARCH("All", BlockType.GLASS),
    CONSTRUCTION("Build", BlockType.BRICK),
    NATURE("Nature", BlockType.GRASS),
    ITEMS("Items", BlockType.GLOWSTONE)
}

sealed class InventorySlotRef {
    data class Main(val index: Int) : InventorySlotRef()
    data class Hotbar(val index: Int) : InventorySlotRef()
}

private data class DragSession(
    val block: BlockType,
    val sourceSlot: InventorySlotRef?, // null when dragged from Creative Catalog
    val rootPosition: Offset
)

/**
 * Authentic Bedrock Creative & Chest Inventory Dialog:
 * - Left Sidebar: 3D Isometric Block group tabs (Chest, Glass/All, Bricks/Build, Grass/Nature, Glowstone/Items)
 * - Chest Tab: 27-slot persistent Main Inventory grid + 9-slot Hand Inventory (Hotbar)
 *   supporting true finger drag-and-drop AND quick tap-to-swap between slots
 * - Catalog Tabs: Searchable 3D isometric block catalog with tap-to-assign or drag-to-hotbar
 */
@Composable
fun CreativeInventoryDialog(
    hotbarSlots: List<BlockType>,
    mainInventorySlots: List<BlockType>,
    selectedHotbarIndex: Int,
    onSelectHotbarIndex: (Int) -> Unit,
    onAssignBlockToSlot: (Int, BlockType) -> Unit,
    onSwapOrMoveSlots: (InventorySlotRef, InventorySlotRef) -> Unit,
    onAssignCatalogToSlotRef: (InventorySlotRef, BlockType) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf(CreativeGroup.SEARCH) }
    var activeSlot by remember { mutableIntStateOf(selectedHotbarIndex) }
    var pendingSwapSource by remember { mutableStateOf<InventorySlotRef?>(null) }

    // Drag-and-drop tracking
    var rootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val slotRects = remember { mutableStateMapOf<InventorySlotRef, Rect>() }
    var dragSession by remember { mutableStateOf<DragSession?>(null) }

    val allBlocks = BlockType.CREATIVE_INVENTORY

    val filteredBlocks = remember(searchQuery, selectedGroup) {
        allBlocks.filter { block ->
            val matchesGroup = when (selectedGroup) {
                CreativeGroup.CHEST -> false
                CreativeGroup.SEARCH -> true
                CreativeGroup.CONSTRUCTION -> block in listOf(
                    BlockType.STONE, BlockType.COBBLESTONE, BlockType.STONE_BRICKS, BlockType.BRICK,
                    BlockType.WOOD_PLANKS, BlockType.BIRCH_PLANKS, BlockType.SPRUCE_PLANKS, BlockType.DARK_OAK_PLANKS,
                    BlockType.GLASS, BlockType.BOOKSHELF, BlockType.IRON_BLOCK, BlockType.GOLD_BLOCK, BlockType.DIAMOND_BLOCK
                )
                CreativeGroup.NATURE -> block in listOf(
                    BlockType.GRASS, BlockType.DIRT, BlockType.SAND, BlockType.WATER,
                    BlockType.OAK_WOOD, BlockType.OAK_LEAVES,
                    BlockType.BIRCH_LOG, BlockType.BIRCH_LEAVES,
                    BlockType.SPRUCE_LOG, BlockType.SPRUCE_LEAVES,
                    BlockType.DARK_OAK_LOG, BlockType.DARK_OAK_LEAVES
                )
                CreativeGroup.ITEMS -> block in listOf(
                    BlockType.CHEST, BlockType.CRAFTING_TABLE, BlockType.FURNACE, BlockType.GLOWSTONE,
                    BlockType.COAL_ORE, BlockType.IRON_ORE, BlockType.GOLD_ORE, BlockType.DIAMOND_ORE,
                    BlockType.IRON_BLOCK, BlockType.GOLD_BLOCK, BlockType.DIAMOND_BLOCK
                )
            }
            val matchesSearch = searchQuery.isBlank() || block.displayName.contains(searchQuery.trim(), ignoreCase = true)
            matchesGroup && matchesSearch
        }
    }

    fun findHoveredSlot(rootPos: Offset): InventorySlotRef? {
        for ((ref, rect) in slotRects) {
            if (rect.contains(rootPos)) {
                return ref
            }
        }
        return null
    }

    val hoveredSlot = dragSession?.let { findHoveredSlot(it.rootPosition) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { rootCoords = it }
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("creative_inventory_dialog"),
                shape = RoundedCornerShape(6.dp),
                color = Color(0xFFC6C6C6), // Classic Minecraft stone gray GUI
                border = androidx.compose.foundation.BorderStroke(3.dp, Color(0xFF373737))
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    // ==========================================
                    // 1. LEFT SIDEBAR: 3D BLOCK GROUP TABS
                    // ==========================================
                    Column(
                        modifier = Modifier
                            .width(74.dp)
                            .fillMaxHeight()
                            .background(Color(0xFFB0B0B0))
                            .border(
                                width = 2.dp,
                                color = Color(0xFF373737),
                                shape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp)
                            )
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        for (group in CreativeGroup.values()) {
                            val isSelected = selectedGroup == group
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (isSelected) Color(0xFF373737) else Color(0xFF8B8B8B))
                                    .padding(1.5.dp)
                                    .background(if (isSelected) Color(0xFF4A6B3D) else Color(0xFFC6C6C6))
                                    .clickable {
                                        selectedGroup = group
                                        pendingSwapSource = null
                                        // Clear stale main slot bounds when leaving Chest tab
                                        if (group != CreativeGroup.CHEST) {
                                            slotRects.keys.filterIsInstance<InventorySlotRef.Main>().forEach {
                                                slotRects.remove(it)
                                            }
                                        }
                                    }
                                    .padding(2.dp)
                                    .testTag("group_tab_${group.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    IsometricBlockIcon(
                                        block = group.iconBlock,
                                        size = 24.dp
                                    )
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Text(
                                        text = group.label,
                                        fontSize = 9.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else Color(0xFF282828),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // ==========================================
                    // 2. MAIN CONTENT AREA
                    // ==========================================
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 8.dp)
                    ) {
                        // Top Bar: Search/Title & Close Button
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (selectedGroup == CreativeGroup.CHEST) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IsometricBlockIcon(block = BlockType.CHEST, size = 22.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Chest & Main Inventory (Drag or Tap to Swap)",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF282828)
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color(0xFF373737))
                                        .padding(1.dp)
                                        .background(Color(0xFF8B8B8B))
                                        .padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = "Search",
                                        tint = Color(0xFF222222),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (searchQuery.isEmpty()) {
                                            Text(
                                                text = "Search ${selectedGroup.label.lowercase()}...",
                                                fontSize = 12.sp,
                                                color = Color(0xFF444444)
                                            )
                                        }
                                        BasicTextField(
                                            value = searchQuery,
                                            onValueChange = { searchQuery = it },
                                            singleLine = true,
                                            textStyle = TextStyle(
                                                color = Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                fontFamily = FontFamily.SansSerif
                                            ),
                                            cursorBrush = SolidColor(Color.White),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("inventory_search_input")
                                        )
                                    }
                                    if (searchQuery.isNotEmpty()) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Clear search",
                                            tint = Color.White,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { searchQuery = "" }
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            // Close [✕] Button
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color(0xFF373737))
                                    .padding(1.dp)
                                    .background(Color(0xFF8B8B8B))
                                    .clickable(onClick = onDismiss)
                                    .testTag("close_inventory_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Upper Area: Either Chest 27-Slot Main Grid OR Creative Catalog Grid
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF8B8B8B))
                                .border(2.dp, Color(0xFF373737), RoundedCornerShape(4.dp))
                                .padding(6.dp)
                        ) {
                            if (selectedGroup == CreativeGroup.CHEST) {
                                // 27-Slot Main Inventory Grid (3 rows x 9 columns)
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically)
                                ) {
                                    for (row in 0 until 3) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            for (col in 0 until 9) {
                                                val idx = row * 9 + col
                                                val slotRef = InventorySlotRef.Main(idx)
                                                val block = mainInventorySlots.getOrElse(idx) { BlockType.AIR }
                                                val isSwapSelected = pendingSwapSource == slotRef
                                                val isHovered = hoveredSlot == slotRef
                                                val isDraggingThis = dragSession?.sourceSlot == slotRef

                                                DraggableInventorySlot(
                                                    block = block,
                                                    slotRef = slotRef,
                                                    isSelected = isSwapSelected,
                                                    isHovered = isHovered,
                                                    isDimmed = isDraggingThis,
                                                    slotNumberText = null,
                                                    onBoundsChanged = { rect -> slotRects[slotRef] = rect },
                                                    onTap = {
                                                        val prev = pendingSwapSource
                                                        if (prev == null) {
                                                            if (block != BlockType.AIR) {
                                                                pendingSwapSource = slotRef
                                                            }
                                                        } else {
                                                            if (prev != slotRef) {
                                                                onSwapOrMoveSlots(prev, slotRef)
                                                            }
                                                            pendingSwapSource = null
                                                        }
                                                    },
                                                    onDragStart = { startRoot ->
                                                        if (block != BlockType.AIR) {
                                                            pendingSwapSource = null
                                                            dragSession = DragSession(block, slotRef, startRoot)
                                                        }
                                                    },
                                                    onDragMove = { delta ->
                                                        dragSession = dragSession?.let {
                                                            it.copy(rootPosition = it.rootPosition + delta)
                                                        }
                                                    },
                                                    onDragEnd = {
                                                        val activeDrag = dragSession
                                                        if (activeDrag != null) {
                                                            val target = findHoveredSlot(activeDrag.rootPosition)
                                                            if (target != null && target != slotRef) {
                                                                onSwapOrMoveSlots(slotRef, target)
                                                            }
                                                        }
                                                        dragSession = null
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .testTag("main_inventory_slot_$idx")
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                // Creative Catalog Grid
                                if (filteredBlocks.isEmpty()) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "No blocks found in ${selectedGroup.label}",
                                            color = Color(0xFF373737),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                } else {
                                    LazyVerticalGrid(
                                        columns = GridCells.Adaptive(minSize = 72.dp),
                                        contentPadding = PaddingValues(2.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(filteredBlocks) { block ->
                                            BedrockCatalogItem(
                                                block = block,
                                                onClick = {
                                                    onAssignBlockToSlot(activeSlot, block)
                                                },
                                                onDragStart = { startRoot ->
                                                    dragSession = DragSession(block, null, startRoot)
                                                },
                                                onDragMove = { delta ->
                                                    dragSession = dragSession?.let {
                                                        it.copy(rootPosition = it.rootPosition + delta)
                                                    }
                                                },
                                                onDragEnd = {
                                                    val activeDrag = dragSession
                                                    if (activeDrag != null) {
                                                        val target = findHoveredSlot(activeDrag.rootPosition)
                                                        if (target != null) {
                                                            onAssignCatalogToSlotRef(target, block)
                                                        }
                                                    }
                                                    dragSession = null
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // ==========================================
                        // 3. BOTTOM AREA: HAND INVENTORY (9 HOTBAR SLOTS)
                        // ==========================================
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFFAFAFAF))
                                .border(1.5.dp, Color(0xFF373737), RoundedCornerShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (selectedGroup == CreativeGroup.CHEST) {
                                        "Hand Inventory (Drag items to/from Main Chest slots above)"
                                    } else {
                                        "Hand Inventory (Tap or drag block into Slot #${activeSlot + 1})"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF222222)
                                )
                                Text(
                                    text = "Slot ${activeSlot + 1}/9",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2E6325)
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // 9-slot Hotbar row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                for (index in 0 until 9) {
                                    val slotRef = InventorySlotRef.Hotbar(index)
                                    val block = hotbarSlots.getOrElse(index) { BlockType.AIR }
                                    val isHotbarActive = activeSlot == index
                                    val isSwapSelected = pendingSwapSource == slotRef
                                    val isHovered = hoveredSlot == slotRef
                                    val isDraggingThis = dragSession?.sourceSlot == slotRef

                                    DraggableInventorySlot(
                                        block = block,
                                        slotRef = slotRef,
                                        isSelected = isHotbarActive || isSwapSelected,
                                        highlightColor = if (isSwapSelected) Color(0xFF00E5FF) else Color(0xFF55FF55),
                                        isHovered = isHovered,
                                        isDimmed = isDraggingThis,
                                        slotNumberText = "${index + 1}",
                                        onBoundsChanged = { rect -> slotRects[slotRef] = rect },
                                        onTap = {
                                            if (selectedGroup == CreativeGroup.CHEST) {
                                                val prev = pendingSwapSource
                                                if (prev == null) {
                                                    activeSlot = index
                                                    onSelectHotbarIndex(index)
                                                    if (block != BlockType.AIR) {
                                                        pendingSwapSource = slotRef
                                                    }
                                                } else {
                                                    if (prev != slotRef) {
                                                        onSwapOrMoveSlots(prev, slotRef)
                                                    }
                                                    pendingSwapSource = null
                                                    activeSlot = index
                                                    onSelectHotbarIndex(index)
                                                }
                                            } else {
                                                activeSlot = index
                                                onSelectHotbarIndex(index)
                                            }
                                        },
                                        onDragStart = { startRoot ->
                                            if (block != BlockType.AIR) {
                                                pendingSwapSource = null
                                                dragSession = DragSession(block, slotRef, startRoot)
                                            }
                                        },
                                        onDragMove = { delta ->
                                            dragSession = dragSession?.let {
                                                it.copy(rootPosition = it.rootPosition + delta)
                                            }
                                        },
                                        onDragEnd = {
                                            val activeDrag = dragSession
                                            if (activeDrag != null) {
                                                val target = findHoveredSlot(activeDrag.rootPosition)
                                                if (target != null && target != slotRef) {
                                                    onSwapOrMoveSlots(slotRef, target)
                                                }
                                            }
                                            dragSession = null
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .testTag("inventory_hotbar_slot_$index")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ==========================================
            // 4. FLOATING DRAG PREVIEW OVERLAY
            // ==========================================
            val currentDrag = dragSession
            val rootPos = rootCoords
            if (currentDrag != null && rootPos != null && rootPos.isAttached) {
                val rootOrigin = rootPos.localToRoot(Offset.Zero)
                val localOffset = currentDrag.rootPosition - rootOrigin
                val iconPx = with(LocalDensity.current) { 42.dp.toPx() }
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (localOffset.x - iconPx / 2f).roundToInt(),
                                (localOffset.y - iconPx / 2f).roundToInt()
                            )
                        }
                        .size(44.dp),
                    contentAlignment = Alignment.Center
                ) {
                    IsometricBlockIcon(block = currentDrag.block, size = 40.dp)
                }
            }
        }
    }
}

@Composable
private fun DraggableInventorySlot(
    block: BlockType,
    slotRef: InventorySlotRef,
    isSelected: Boolean,
    highlightColor: Color = Color(0xFF00E5FF),
    isHovered: Boolean,
    isDimmed: Boolean,
    slotNumberText: String?,
    onBoundsChanged: (Rect) -> Unit,
    onTap: () -> Unit,
    onDragStart: (Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    var slotCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val borderColor = when {
        isHovered -> Color(0xFFFFD700) // Gold highlight when dragging over
        isSelected -> highlightColor
        else -> Color(0xFF373737)
    }
    val borderWidth = if (isHovered || isSelected) 2.dp else 1.dp

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                slotCoords = coords
                onBoundsChanged(coords.boundsInRoot())
            }
            .clip(RoundedCornerShape(3.dp))
            .background(borderColor)
            .padding(borderWidth)
            .background(if (isHovered) Color(0xFFA0A0A0) else Color(0xFF7A7A7A))
            .pointerInput(slotRef, block) {
                detectDragGestures(
                    onDragStart = { localOffset ->
                        val coords = slotCoords
                        if (coords != null && coords.isAttached) {
                            onDragStart(coords.localToRoot(localOffset))
                        }
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDragMove(dragAmount)
                    },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragEnd() }
                )
            }
            .clickable(onClick = onTap),
        contentAlignment = Alignment.Center
    ) {
        if (block != BlockType.AIR) {
            IsometricBlockIcon(
                block = block,
                size = 32.dp,
                modifier = Modifier.alpha(if (isDimmed) 0.3f else 1.0f)
            )
        } else if (slotNumberText != null) {
            Text(
                text = slotNumberText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.35f)
            )
        }
    }
}

@Composable
private fun BedrockCatalogItem(
    block: BlockType,
    onClick: () -> Unit,
    onDragStart: (Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: () -> Unit
) {
    var itemCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .onGloballyPositioned { itemCoords = it }
            .clip(RoundedCornerShape(3.dp))
            .background(Color(0xFF373737))
            .padding(1.dp)
            .background(Color(0xFF8B8B8B))
            .pointerInput(block) {
                detectDragGestures(
                    onDragStart = { localOffset ->
                        val coords = itemCoords
                        if (coords != null && coords.isAttached) {
                            onDragStart(coords.localToRoot(localOffset))
                        }
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDragMove(dragAmount)
                    },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragEnd() }
                )
            }
            .clickable(onClick = onClick)
            .padding(4.dp)
            .testTag("catalog_item_${block.name.lowercase()}"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            IsometricBlockIcon(block = block, size = 36.dp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = block.displayName,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}
