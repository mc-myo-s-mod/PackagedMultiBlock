package me.myogoo.packagedmultiblock.init;

import me.myogoo.packagedmultiblock.PackagedMultiBlock;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class PMBCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, PackagedMultiBlock.MODID);

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.packagedmultiblock"))
                .icon(() -> PMBBlocks.MULTIBLOCK_PACKAGER_ITEM.get().getDefaultInstance())
                .displayItems((parameters, output) -> {
                    output.accept(PMBBlocks.MULTIBLOCK_PACKAGER_ITEM.get());
                    output.accept(PMBItems.PACKAGE.get());
                })
                .build());
    }

    public static void register(IEventBus bus) {
        TABS.register(bus);
    }

    private PMBCreativeTabs() {}
}
