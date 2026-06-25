package me.myogoo.packagedmultiblock;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.component.PackagedAutoDataComponents;
import thelm.packagedauto.util.MiscHelper;

import java.util.List;

public class PMBPackageItem extends Item {
    public PMBPackageItem(Properties properties) {
        super(properties);
    }

    public static ItemStack makePackage(IPackageRecipeInfo recipe, int packageIndex, ResourceLocation multiblockId) {
        ItemStack stack = new ItemStack(PMBItems.PACKAGE.get());
        if (recipe != null) {
            stack.set(PackagedAutoDataComponents.RECIPE, recipe);
            stack.set(PackagedAutoDataComponents.PACKAGE_INDEX, packageIndex);
            if (multiblockId != null) {
                stack.set(PMBDataComponents.MULTIBLOCK_ID.get(), multiblockId);
            }
        }
        return stack;
    }

    public static ItemStack getDisplayStack(ItemStack stack) {
        ItemStack display = stack.get(PMBDataComponents.DISPLAY_STACK.get());
        if (display != null && !display.isEmpty()) {
            return display;
        }
        IPackageRecipeInfo recipe = stack.get(PackagedAutoDataComponents.RECIPE);
        return recipe == null ? ItemStack.EMPTY : findDisplayStack(recipe);
    }

    private static ItemStack findDisplayStack(IPackageRecipeInfo recipe) {
        for (ItemStack output : recipe.getOutputs()) {
            if (!output.isEmpty() && !output.is(PMBItems.PACKAGE.get())) {
                return output;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide && player.isShiftKeyDown()) {
            ItemStack stack = player.getItemInHand(hand).copy();
            ItemStack stackToUnpack = stack.split(1);
            if (tryUnpack(level, player, stackToUnpack)) {
                return InteractionResultHolder.success(stack);
            }
        }
        return super.use(level, player, hand);
    }

    private static boolean tryUnpack(Level level, Player player, ItemStack stack) {
        if (stack.isEmpty() || !stack.is(PMBItems.PACKAGE.get()) || !MiscHelper.INSTANCE.isPackage(stack)) {
            return false;
        }
        IPackageRecipeInfo recipe = stack.get(PackagedAutoDataComponents.RECIPE);
        Integer index = stack.get(PackagedAutoDataComponents.PACKAGE_INDEX);
        if (recipe == null || index == null || !recipe.validPatternIndex(index)) {
            return false;
        }

        for (ItemStack inputStack : recipe.getInputs()) {
            ItemStack input = inputStack.copy();
            if (!player.getInventory().add(input)) {
                ItemEntity item = new ItemEntity(level, player.getX(), player.getY(), player.getZ(), input);
                item.setThrower(player);
                level.addFreshEntity(item);
            }
        }
        return true;
    }

    @Override
    public Component getName(ItemStack stack) {
        ItemStack display = getDisplayStack(stack);
        if (!display.isEmpty()) {
            return Component.translatable("item.packagedmultiblock.package.named", display.getHoverName());
        }
        return super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ItemStack display = getDisplayStack(stack);
        if (!display.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.packagedmultiblock.package.display", display.getHoverName()).withStyle(ChatFormatting.GOLD));
        }
        IPackageRecipeInfo recipe = stack.get(PackagedAutoDataComponents.RECIPE);
        Integer index = stack.get(PackagedAutoDataComponents.PACKAGE_INDEX);
        if (recipe != null && index != null) {
            tooltip.add(Component.translatable("tooltip.packagedmultiblock.package.recipe", recipe.getRecipeType().getDisplayName(), index).withStyle(ChatFormatting.GRAY));
            if (stack.has(PMBDataComponents.MULTIBLOCK_ID.get())) {
                tooltip.add(Component.translatable("tooltip.packagedmultiblock.package.use").withStyle(ChatFormatting.GRAY));
                tooltip.add(Component.translatable("tooltip.packagedmultiblock.package.preview").withStyle(ChatFormatting.DARK_AQUA));
            }
            else {
                tooltip.add(Component.translatable("tooltip.packagedmultiblock.package.bundle").withStyle(ChatFormatting.GRAY));
            }
            tooltip.add(Component.translatable("tooltip.packagedmultiblock.package.unpack").withStyle(ChatFormatting.GRAY));
        }
        else {
            tooltip.add(Component.translatable("tooltip.packagedmultiblock.package.empty").withStyle(ChatFormatting.DARK_GRAY));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
