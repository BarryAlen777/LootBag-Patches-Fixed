package com.furtabs.lootbags.util

import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack

/** Menus register player slots first, then inputs, then outputs. End indices are exclusive. */
fun quickMoveStack(
    menu: AbstractContainerMenu,
    player: Player,
    index: Int,
    playerSlotsEnd: Int,
    inputSlotsEnd: Int
): ItemStack {
    val source = menu.slots.getOrNull(index) ?: return ItemStack.EMPTY
    val destination = if (index < playerSlotsEnd) playerSlotsEnd until inputSlotsEnd else 0 until playerSlotsEnd
    return moveFromSlot(menu, player, source, destination)
}

/** Returns an empty stack if no items fit, so vanilla stops repeating the quick move. */
fun moveFromSlot(menu: AbstractContainerMenu, player: Player, source: Slot, destination: IntRange): ItemStack {
    if (!source.hasItem() || !source.mayPickup(player) || destination.isEmpty() ||
        destination.first < 0 || destination.last >= menu.slots.size
    ) return ItemStack.EMPTY

    val original = source.item.copy()
    // Forge's handler extracts at most one legal stack per call, even for oversized legacy stacks.
    val toMove = minOf(original.count, original.maxStackSize)
    val remaining = original.copy().also { it.count = toMove }
    if (remaining.isStackable) {
        for (index in destination) {
            if (remaining.isEmpty) break
            val slot = menu.slots[index]
            val existing = slot.item
            if (existing.isEmpty || !ItemStack.isSameItemSameTags(existing, remaining) || !slot.mayPlace(remaining)) continue
            val limit = minOf(slot.maxStackSize, remaining.maxStackSize)
            val amount = minOf(remaining.count, limit - existing.count)
            if (amount <= 0) continue
            // Write through the slot so item handlers save the new count instead of silently
            // mutating their live stack without a contents-changed callback.
            slot.setByPlayer(existing.copy().also { it.grow(amount) })
            remaining.shrink(amount)
        }
    }
    for (index in destination) {
        if (remaining.isEmpty) break
        val slot = menu.slots[index]
        if (slot.hasItem() || !slot.mayPlace(remaining)) continue
        val amount = minOf(remaining.count, slot.maxStackSize, remaining.maxStackSize)
        if (amount <= 0) continue
        slot.setByPlayer(remaining.split(amount))
    }
    val moved = toMove - remaining.count
    if (moved <= 0) return ItemStack.EMPTY

    // Remove through the slot so virtual output counters and saved bag loot are updated.
    source.remove(moved)
    source.setChanged()
    return original
}

fun addPlayerInventorySlots(inv: Inventory, left: Int, top: Int, addSlot: (Slot) -> Slot) {
    for (i in 0 ..< 3) {
        for (j in 0 ..< 9) {
            addSlot(Slot(inv, j + i * 9 + 9, left + j * 18, top + i * 18))
        }
    }
}

fun addPlayerHotbarSlots(inv: Inventory, left: Int, top: Int, addSlot: (Slot) -> Slot) {
    for (i in 0 ..< 9) {
        addSlot(Slot(inv, i, left + i * 18, top))
    }
}
