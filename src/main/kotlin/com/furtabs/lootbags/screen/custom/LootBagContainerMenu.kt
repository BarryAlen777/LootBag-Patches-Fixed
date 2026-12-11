package com.furtabs.lootbags.screen.custom

import com.furtabs.lootbags.util.LootBagType
import com.furtabs.lootbags.util.addPlayerHotbarSlots
import com.furtabs.lootbags.util.addPlayerInventorySlots
import com.furtabs.lootbags.util.moveFromSlot
import com.furtabs.lootbags.util.quickMoveStack
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerData
import net.minecraft.world.inventory.MenuType
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraftforge.items.IItemHandler
import net.minecraftforge.items.SlotItemHandler

abstract class LootBagContainerMenu(
    menuType: MenuType<*>?,
    containerId: Int,
    inv: Inventory,
    protected val level: Level,
    data: ContainerData?,
    inputSlotItemHandler: IItemHandler,
    outputSlotItemHandler: IItemHandler,
    inputSlotX: Int,
    inputSlotY: Int,
    outputSlotX: Int,
    outputSlotY: Int,
    playerInventorySlotsOriginX: Int = 8,
    playerInventorySlotsOriginY: Int = 66,
    playerHotbarSlotsOriginX: Int = 8,
    playerHotbarSlotsOriginY: Int = 123
) : AbstractContainerMenu(menuType, containerId) {
    private val playerSlotsEnd: Int
    private val inputSlotsEnd: Int
    private val outputSlot: LootBagSlotItemHandler

    init {
        addPlayerInventorySlots(inv, playerInventorySlotsOriginX, playerInventorySlotsOriginY, ::addSlot)
        addPlayerHotbarSlots(inv, playerHotbarSlotsOriginX, playerHotbarSlotsOriginY, ::addSlot)
        playerSlotsEnd = slots.size

        addSlot(SlotItemHandler(inputSlotItemHandler, 0, inputSlotX, inputSlotY))
        inputSlotsEnd = slots.size
        outputSlot = object : LootBagSlotItemHandler(outputSlotItemHandler, 1, outputSlotX, outputSlotY, true) {
            override fun mayPickup(player: Player): Boolean = targetBagAmount > 0 && hasItem()
        }
        addSlot(outputSlot)
        data?.let { addDataSlots(it) }
    }

    abstract val targetBagType: LootBagType
    abstract val targetBagAmount: Int

    override fun quickMoveStack(player: Player, index: Int): ItemStack {
        val moved = if (slots.getOrNull(index) === outputSlot) moveAllFromOutput(player)
            else quickMoveStack(this, player, index, playerSlotsEnd, inputSlotsEnd)
        if (!moved.isEmpty) broadcastChanges()
        return moved
    }

    private fun moveAllFromOutput(player: Player): ItemStack {
        var first = ItemStack.EMPTY
        // Bags stack to one. Each successful move uses one actual player slot, and a full
        // inventory immediately stops the loop. Never include the machine's own slots.
        repeat(playerSlotsEnd) {
            val moved = moveFromSlot(this, player, outputSlot, 0 until playerSlotsEnd)
            if (moved.isEmpty) return first
            if (first.isEmpty) first = moved
        }
        return first
    }
}
