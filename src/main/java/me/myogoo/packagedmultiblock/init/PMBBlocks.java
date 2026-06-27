package me.myogoo.packagedmultiblock.init;

import me.myogoo.packagedmultiblock.PackagedMultiBlock;
import me.myogoo.packagedmultiblock.block.MultiBlockPackagerBlock;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class PMBBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PackagedMultiBlock.MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, PackagedMultiBlock.MODID);

    public static final DeferredBlock<Block> MULTIBLOCK_PACKAGER = BLOCKS.register(
            "multiblock_packager",
            MultiBlockPackagerBlock::new
    );

    public static final DeferredHolder<Item, BlockItem> MULTIBLOCK_PACKAGER_ITEM = ITEMS.register(
            "multiblock_packager",
            () -> new BlockItem(MULTIBLOCK_PACKAGER.get(), new Item.Properties())
    );

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }

    private PMBBlocks() {}
}
