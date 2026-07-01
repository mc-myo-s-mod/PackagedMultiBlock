package me.myogoo.packagedmultiblock.data;

import me.myogoo.packagedmultiblock.PackagedMultiBlock;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

public final class PMBRecipeProvider implements DataProvider {
    private final PackOutput.PathProvider recipePathProvider;

    public PMBRecipeProvider(PackOutput output) {
        recipePathProvider = output.createPathProvider(PackOutput.Target.DATA_PACK, "recipe");
    }

    @Override
    public @NotNull CompletableFuture<?> run(@NotNull CachedOutput output) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(PackagedMultiBlock.MODID, "multiblock_packager");
        return DataProvider.saveStable(output, multiblockPackagerRecipe(), recipePathProvider.json(id));
    }

    private static JsonObject multiblockPackagerRecipe() {
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "minecraft:crafting_shaped");

        JsonArray pattern = new JsonArray();
        pattern.add("IPI");
        pattern.add("PCP");
        pattern.add("IPI");
        recipe.add("pattern", pattern);

        JsonObject key = new JsonObject();
        key.add("I", item("minecraft:iron_block"));
        key.add("P", item("packagedauto:packager"));
        key.add("C", item("packagedauto:package_component"));
        recipe.add("key", key);

        JsonObject result = new JsonObject();
        result.addProperty("id", PackagedMultiBlock.MODID + ":multiblock_packager");
        result.addProperty("count", 1);
        recipe.add("result", result);
        return recipe;
    }

    private static JsonObject item(String id) {
        JsonObject item = new JsonObject();
        item.addProperty("item", id);
        return item;
    }

    @Override
    public @NotNull String getName() {
        return "PackagedMultiBlock Recipes";
    }
}
