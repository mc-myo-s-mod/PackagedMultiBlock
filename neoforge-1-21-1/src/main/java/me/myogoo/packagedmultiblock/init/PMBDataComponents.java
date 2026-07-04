package me.myogoo.packagedmultiblock.init;

import me.myogoo.packagedmultiblock.PackagedMultiBlock;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class PMBDataComponents {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, PackagedMultiBlock.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemStack>> DISPLAY_STACK = DATA_COMPONENTS.registerComponentType(
            "display_stack",
            builder -> builder.persistent(ItemStack.CODEC).networkSynchronized(ItemStack.STREAM_CODEC).cacheEncoding());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResourceLocation>> MULTIBLOCK_ID = DATA_COMPONENTS.registerComponentType(
            "multiblock_id",
            builder -> builder.persistent(ResourceLocation.CODEC).networkSynchronized(ResourceLocation.STREAM_CODEC).cacheEncoding());

    public static void register(IEventBus bus) {
        DATA_COMPONENTS.register(bus);
    }

    private PMBDataComponents() {}
}
