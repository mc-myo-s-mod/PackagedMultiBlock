package me.myogoo.packagedmultiblock;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

@EmiEntrypoint
public class PMBEmiPlugin implements EmiPlugin {
    public static final ResourceLocation CATEGORY_ID = ResourceLocation.fromNamespaceAndPath(PackagedMultiBlock.MODID, "immersive_multiblocks");
    public static final EmiRecipeCategory CATEGORY = new EmiRecipeCategory(
            CATEGORY_ID,
            EmiStack.of(PMBMultiblockItems.MULTIBLOCK_ITEMS.get("crusher").get())
    );

    @Override
    public void register(EmiRegistry registry) {
        registry.addCategory(CATEGORY);
        registry.addWorkstation(CATEGORY, EmiStack.of(PMBMultiblockItems.MULTIBLOCK_ITEMS.get("crusher").get()));
        for (PMBMultiblockItems.Definition definition : PMBMultiblockItems.DEFINITIONS) {
            var holder = PMBMultiblockItems.MULTIBLOCK_ITEMS.get(definition.itemName());
            if (holder == null) {
                continue;
            }
            registry.addRecipe(new MultiblockEmiRecipe(definition, holder.get()));
        }
    }

    private static final class MultiblockEmiRecipe implements EmiRecipe {
        private final PMBMultiblockItems.Definition definition;
        private final net.minecraft.world.item.Item outputItem;
        private final ResourceLocation id;
        private List<EmiIngredient> inputs;
        private final List<EmiStack> outputs;

        private MultiblockEmiRecipe(PMBMultiblockItems.Definition definition, net.minecraft.world.item.Item outputItem) {
            this.definition = definition;
            this.outputItem = outputItem;
            this.id = ResourceLocation.fromNamespaceAndPath(PackagedMultiBlock.MODID, "multiblock/" + definition.itemName());
            this.outputs = List.of(EmiStack.of(new ItemStack(outputItem)));
        }

        @Override
        public EmiRecipeCategory getCategory() {
            return CATEGORY;
        }

        @Override
        public ResourceLocation getId() {
            return id;
        }

        @Override
        public List<EmiIngredient> getInputs() {
            if (inputs == null) {
                inputs = new ArrayList<>();
                var level = Minecraft.getInstance().level;
                if (level != null) {
                    for (ItemStack stack : IERecipeHelper.getCondensedIngredients(level, definition.multiblockId())) {
                        inputs.add(EmiStack.of(stack));
                    }
                }
            }
            return inputs;
        }

        @Override
        public List<EmiStack> getOutputs() {
            return outputs;
        }

        @Override
        public int getDisplayWidth() {
            return 160;
        }

        @Override
        public int getDisplayHeight() {
            int rows = Math.max(1, (getInputs().size() + 7) / 8);
            return 46 + rows * 18;
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            List<EmiIngredient> recipeInputs = getInputs();
            widgets.addText(Component.translatable("emi.packagedmultiblock.multiblock.title"), 0, 0, 0x404040, false);
            widgets.addText(Component.translatable("emi.packagedmultiblock.multiblock.hint"), 0, 11, 0x666666, false);
            for (int i = 0; i < recipeInputs.size(); i++) {
                int x = (i % 8) * 18;
                int y = 26 + (i / 8) * 18;
                widgets.addSlot(recipeInputs.get(i), x, y);
            }
            int outputY = 26 + Math.max(0, (recipeInputs.size() + 7) / 8) * 18;
            widgets.addFillingArrow(106, outputY, 4000);
            widgets.addSlot(EmiStack.of(new ItemStack(outputItem)), 134, outputY).recipeContext(this);
        }
    }
}
