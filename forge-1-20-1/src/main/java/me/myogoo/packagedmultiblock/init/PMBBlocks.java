package me.myogoo.packagedmultiblock.init;

import me.myogoo.packagedmultiblock.PackagedMultiBlock;
import me.myogoo.packagedmultiblock.block.MultiBlockPackagerBlock;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class PMBBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, PackagedMultiBlock.MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, PackagedMultiBlock.MODID);

    public static final RegistryObject<Block> MULTIBLOCK_PACKAGER = BLOCKS.register(
            "multiblock_packager",
            MultiBlockPackagerBlock::new
    );

    public static final RegistryObject<BlockItem> MULTIBLOCK_PACKAGER_ITEM = ITEMS.register(
            "multiblock_packager",
            () -> new BlockItem(MULTIBLOCK_PACKAGER.get(), new Item.Properties())
    );

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }

    private PMBBlocks() {}
}
