package me.myogoo.packagedmultiblock.init;

import me.myogoo.packagedmultiblock.PackagedMultiBlock;
import me.myogoo.packagedmultiblock.menu.MultiBlockPackagerMenu;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import thelm.packagedauto.menu.factory.PositionalBlockEntityMenuFactory;

public final class PMBMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, PackagedMultiBlock.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<MultiBlockPackagerMenu>> MULTIBLOCK_PACKAGER = MENUS.register(
            "multiblock_packager",
            () -> IMenuTypeExtension.create(new PositionalBlockEntityMenuFactory<>(MultiBlockPackagerMenu::new))
    );

    public static void register(IEventBus bus) {
        MENUS.register(bus);
    }

    private PMBMenus() {}
}
