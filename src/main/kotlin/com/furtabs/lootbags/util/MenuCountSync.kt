package com.furtabs.lootbags.util

import net.minecraft.world.inventory.ContainerData

// In Minecraft 1.20.1 each menu data value travels as a signed short. Keep the
// full counter by sending its low and high halves in separate data slots.
internal const val MENU_COUNT_HALF_MASK = 0xFFFF
internal const val MENU_COUNT_HALF_BITS = 16

internal fun ContainerData.readMenuCount(lowIndex: Int, highIndex: Int): Int =
    ((get(highIndex) and MENU_COUNT_HALF_MASK) shl MENU_COUNT_HALF_BITS) or
        (get(lowIndex) and MENU_COUNT_HALF_MASK)
