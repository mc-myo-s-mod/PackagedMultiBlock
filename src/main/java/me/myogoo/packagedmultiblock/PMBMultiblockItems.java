package me.myogoo.packagedmultiblock;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PMBMultiblockItems {
    public record Definition(String itemName, ResourceLocation multiblockId, String englishName) {}

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, PackagedMultiBlock.MODID);

    public static final List<Definition> DEFINITIONS = List.of(
            def("alloy_smelter", "alloy_smelter", "Alloy Smelter Multiblock Package"),
            def("arc_furnace", "arc_furnace", "Arc Furnace Multiblock Package"),
            def("assembler", "assembler", "Assembler Multiblock Package"),
            def("auto_workbench", "auto_workbench", "Auto-Workbench Multiblock Package"),
            def("blast_furnace", "blast_furnace", "Crude Blast Furnace Multiblock Package"),
            def("advanced_blast_furnace", "advanced_blast_furnace", "Improved Blast Furnace Multiblock Package"),
            def("bottling_machine", "bottling_machine", "Bottling Machine Multiblock Package"),
            def("bucket_wheel", "bucket_wheel", "Bucket Wheel Multiblock Package"),
            def("coke_oven", "coke_oven", "Coke Oven Multiblock Package"),
            def("crusher", "crusher", "Crusher Multiblock Package"),
            def("diesel_generator", "diesel_generator", "Diesel Generator Multiblock Package"),
            def("excavator", "excavator", "Excavator Multiblock Package"),
            def("fermenter", "fermenter", "Fermenter Multiblock Package"),
            def("lightning_rod", "lightning_rod", "Lightning Rod Multiblock Package"),
            def("metal_press", "metal_press", "Metal Press Multiblock Package"),
            def("mixer", "mixer", "Mixer Multiblock Package"),
            def("refinery", "refinery", "Refinery Multiblock Package"),
            def("sawmill", "sawmill", "Sawmill Multiblock Package"),
            def("sheetmetal_tank", "sheetmetal_tank", "Sheetmetal Tank Multiblock Package"),
            def("silo", "silo", "Silo Multiblock Package"),
            def("squeezer", "squeezer", "Squeezer Multiblock Package")
    );

    public static final Map<String, DeferredHolder<Item, Item>> MULTIBLOCK_ITEMS = new LinkedHashMap<>();

    static {
        for (Definition definition : DEFINITIONS) {
            MULTIBLOCK_ITEMS.put(definition.itemName(), ITEMS.register(
                    definition.itemName(),
                    () -> new MultiblockPackageItem(definition, new Item.Properties().stacksTo(16))
            ));
        }
    }

    private static Definition def(String itemName, String iePath, String englishName) {
        return new Definition(itemName, ResourceLocation.fromNamespaceAndPath("immersiveengineering", iePath), englishName);
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }

    private PMBMultiblockItems() {}
}
