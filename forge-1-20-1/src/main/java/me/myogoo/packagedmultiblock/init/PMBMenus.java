package me.myogoo.packagedmultiblock.init;

import me.myogoo.packagedmultiblock.PackagedMultiBlock;
import me.myogoo.packagedmultiblock.menu.MultiBlockPackagerMenu;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import thelm.packagedauto.menu.factory.PositionalBlockEntityMenuFactory;

public final class PMBMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, PackagedMultiBlock.MODID);

    public static final RegistryObject<MenuType<MultiBlockPackagerMenu>> MULTIBLOCK_PACKAGER = MENUS.register(
            "multiblock_packager",
            () -> IForgeMenuType.create(new PositionalBlockEntityMenuFactory<>(MultiBlockPackagerMenu::new))
    );

    public static void register(IEventBus bus) {
        MENUS.register(bus);
    }

    private PMBMenus() {}
}
