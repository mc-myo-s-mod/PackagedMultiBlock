package me.myogoo.packagedmultiblock.init;

import me.myogoo.packagedmultiblock.PackagedMultiBlock;
import me.myogoo.packagedmultiblock.blockentity.AEMultiBlockPackagerBlockEntity;
import me.myogoo.packagedmultiblock.blockentity.MultiBlockPackagerBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Arrays;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public final class PMBBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, PackagedMultiBlock.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MultiBlockPackagerBlockEntity>> MULTIBLOCK_PACKAGER = BLOCK_ENTITIES.register(
            "multiblock_packager",
            of(PMBBlockEntities::createMultiblockPackager, PMBBlocks.MULTIBLOCK_PACKAGER));

    private static MultiBlockPackagerBlockEntity createMultiblockPackager(BlockPos pos, BlockState state) {
        if (ModList.get().isLoaded("ae2")) {
            return new AEMultiBlockPackagerBlockEntity(pos, state);
        }
        return new MultiBlockPackagerBlockEntity(pos, state);
    }

    @SafeVarargs
    public static <T extends BlockEntity> Supplier<BlockEntityType<T>> of(BlockEntityType.BlockEntitySupplier<? extends T> factory, Supplier<Block>... validBlocks) {
        return () -> new BlockEntityType<>(factory, Arrays.stream(validBlocks)
                .map(Supplier::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet()), null);
    }

    public static void register(IEventBus bus) {
        BLOCK_ENTITIES.register(bus);
    }

    private PMBBlockEntities() {}
}
