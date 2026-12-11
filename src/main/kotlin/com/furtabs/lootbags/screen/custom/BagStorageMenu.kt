package com.furtabs.lootbags.screen.custom

import net.minecraft.network.FriendlyByteBuf
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.ContainerData
import net.minecraft.world.inventory.ContainerLevelAccess
import net.minecraft.world.inventory.SimpleContainerData
import net.minecraft.world.level.Level
import com.furtabs.lootbags.block.ModBlocks
import com.furtabs.lootbags.block.entity.custom.BagStorageBlockEntity
import com.furtabs.lootbags.network.ModNetworks
import com.furtabs.lootbags.network.custom.ServerboundSelectLootBagTypePacket
import com.furtabs.lootbags.screen.ModMenuTypes
import com.furtabs.lootbags.util.LootBagType
import com.furtabs.lootbags.util.readMenuCount

class BagStorageMenu(
    containerId: Int,
    inv: Inventory,
    level: Level,
    val blockEntity: BagStorageBlockEntity,
    val data: ContainerData
) : LootBagContainerMenu(
    ModMenuTypes.BAG_STORAGE.get(),
    containerId,
    inv,
    level,
    data,
    blockEntity.itemHandler,
    blockEntity.itemHandler,
    26, 16,
    135, 16,
    8, 66,
    8, 123
) {
    constructor(
        containerId: Int,
        inv: Inventory,
        level: Level,
        extraData: FriendlyByteBuf
    ) : this(containerId, inv, level, level.getBlockEntity(extraData.readBlockPos()) as BagStorageBlockEntity,
        SimpleContainerData(BagStorageBlockEntity.ContainerDataType.entries.size))

    val storedBagAmount: Int
        get() = data.readMenuCount(BagStorageBlockEntity.ContainerDataType.STORED_BAG_AMOUNT_LOW.ordinal,
            BagStorageBlockEntity.ContainerDataType.STORED_BAG_AMOUNT_HIGH.ordinal)

    override var targetBagType: LootBagType
        get() = LootBagType.entries[
            Math.floorMod(data.get(BagStorageBlockEntity.ContainerDataType.TARGET_BAG_TYPE.ordinal),
                LootBagType.entries.size)
        ]
        set(value) {
            data.set(BagStorageBlockEntity.ContainerDataType.TARGET_BAG_TYPE.ordinal, value.ordinal)
            if (level.isClientSide) {
                // Send the selection explicitly instead of relying on ContainerData diffing:
                // switching back to ordinal 0 (COMMON) would otherwise produce no packet at all.
                ModNetworks.CHANNEL.sendToServer(ServerboundSelectLootBagTypePacket(value.ordinal))
            }
            broadcastChanges()
        }

    override val targetBagAmount: Int
        get() = storedBagAmount / BagStorageBlockEntity.unitsPerBag(targetBagType)

    override fun stillValid(player: Player): Boolean =
        stillValid(ContainerLevelAccess.create(level, blockEntity.blockPos), player, ModBlocks.BAG_STORAGE.get())
}
