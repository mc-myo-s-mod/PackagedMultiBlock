package me.myogoo.packagedmultiblock.init;

import me.myogoo.packagedmultiblock.PackagedMultiBlock;
import me.myogoo.packagedmultiblock.blockentity.AEMultiBlockPackagerBlockEntity;
import me.myogoo.packagedmultiblock.blockentity.MultiBlockPackagerBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Set;

public final class PMBBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, PackagedMultiBlock.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MultiBlockPackagerBlockEntity>> MULTIBLOCK_PACKAGER = BLOCK_ENTITIES.register(
            "multiblock_packager",
            () -> new BlockEntityType<>(PMBBlockEntities::createMultiblockPackager,
                    Set.of(PMBBlocks.MULTIBLOCK_PACKAGER.get()), null));

    private static MultiBlockPackagerBlockEntity createMultiblockPackager(BlockPos pos, BlockState state) {
        if (ModList.get().isLoaded("ae2")) {
            return new AEMultiBlockPackagerBlockEntity(pos, state);
        }
        return new MultiBlockPackagerBlockEntity(pos, state);
    }

    public static void register(IEventBus bus) {
        BLOCK_ENTITIES.register(bus);
    }

    private PMBBlockEntities() {}
}
