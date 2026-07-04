package me.myogoo.packagedmultiblock.mixin;

import me.myogoo.packagedmultiblock.recipe.MultiBlockPackageRecipeType;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import thelm.packagedauto.api.IPackageRecipeType;
import thelm.packagedauto.integration.jei.RecipeSlotsViewWrapper;
import thelm.packagedauto.menu.EncoderMenu;
import thelm.packagedauto.network.PacketHandler;
import thelm.packagedauto.network.packet.SetRecipePacket;

@Mixin(targets = "thelm.packagedauto.integration.jei.EncoderTransferHandler", remap = false)
public abstract class EncoderTransferHandlerMultiBlockMixin {
    @Shadow
    @Final
    private IRecipeTransferHandlerHelper transferHelper;

    @Inject(
            method = "transferRecipe(Lthelm/packagedauto/menu/EncoderMenu;Ljava/lang/Object;Lmezz/jei/api/gui/ingredient/IRecipeSlotsView;Lnet/minecraft/world/entity/player/Player;ZZ)Lmezz/jei/api/recipe/transfer/IRecipeTransferError;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false)
    private void packagedmultiblock$transferAnyRecipeAsProcessing(EncoderMenu menu, Object recipe, IRecipeSlotsView recipeSlots,
                                                                  Player player, boolean maxTransfer, boolean doTransfer,
                                                                  CallbackInfoReturnable<IRecipeTransferError> cir) {
        IPackageRecipeType recipeType = menu.patternItemHandler.recipeType;
        if (!isMultiblockRecipeType(recipeType)) {
            return;
        }

        Int2ObjectMap<ItemStack> map = recipeType.getRecipeTransferMap(new RecipeSlotsViewWrapper(recipe, recipeSlots));
        if (map == null || map.isEmpty()) {
            cir.setReturnValue(transferHelper.createInternalError());
            return;
        }
        if (doTransfer) {
            PacketHandler.INSTANCE.sendToServer(new SetRecipePacket(map));
        }
        cir.setReturnValue(null);
    }

    private static boolean isMultiblockRecipeType(IPackageRecipeType recipeType) {
        return recipeType != null && MultiBlockPackageRecipeType.NAME.equals(recipeType.getName());
    }
}
