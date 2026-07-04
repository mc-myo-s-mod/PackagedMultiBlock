package me.myogoo.packagedmultiblock.init;

import me.myogoo.packagedmultiblock.PackagedMultiBlock;
import me.myogoo.packagedmultiblock.item.PMBPackageItem;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class PMBItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, PackagedMultiBlock.MODID);

    public static final DeferredHolder<Item, PMBPackageItem> PACKAGE = ITEMS.register(
            "package",
            () -> new PMBPackageItem(new Item.Properties().stacksTo(64))
    );

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }

    private PMBItems() {}
}
