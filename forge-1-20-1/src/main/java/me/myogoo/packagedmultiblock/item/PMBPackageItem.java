package me.myogoo.packagedmultiblock.item;

import me.myogoo.packagedmultiblock.client.PMBTranslationKey;
import me.myogoo.packagedmultiblock.client.PMBPackageItemRenderer;
import me.myogoo.packagedmultiblock.init.PMBItems;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import thelm.packagedauto.api.IPackageItem;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.api.PatternType;
import thelm.packagedauto.util.MiscHelper;

import java.util.List;
import java.util.function.Consumer;

public class PMBPackageItem extends Item implements IPackageItem {
    private static final String TAG_INDEX = "Index";
    private static final String TAG_MULTIBLOCK_ID = "PMBMultiblockId";
    private static final String TAG_PATTERN_TYPE = "PatternType";

    public PMBPackageItem(Properties properties) {
        super(properties);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    Minecraft minecraft = Minecraft.getInstance();
                    renderer = new PMBPackageItemRenderer(
                            minecraft.getBlockEntityRenderDispatcher(),
                            minecraft.getEntityModels()
                    );
                }
                return renderer;
            }
        });
    }

    public static ItemStack makePackage(IPackageRecipeInfo recipe, int packageIndex, ResourceLocation multiblockId) {
        ItemStack stack = new ItemStack(PMBItems.PACKAGE.get());
        if (recipe != null) {
            CompoundTag tag = MiscHelper.INSTANCE.saveRecipe(new CompoundTag(), recipe);
            tag.putByte(TAG_INDEX, (byte) packageIndex);
            if (multiblockId != null) {
                tag.putString(TAG_MULTIBLOCK_ID, multiblockId.toString());
            }
            stack.setTag(tag);
        }
        return stack;
    }

    public static ItemStack getDisplayStack(ItemStack stack) {
        IPackageRecipeInfo recipe = getRecipeInfoFromStack(stack);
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
        if (stack.isEmpty() || !stack.is(PMBItems.PACKAGE.get())) {
            return false;
        }
        IPackageRecipeInfo recipe = getRecipeInfoFromStack(stack);
        int index = getIndexFromStack(stack);
        if (recipe == null || !recipe.validPatternIndex(index)) {
            return false;
        }

        for (ItemStack inputStack : recipe.getInputs()) {
            ItemStack input = inputStack.copy();
            giveToInventoryOrDrop(level, player, input);
        }
        return true;
    }

    private static void giveToInventoryOrDrop(Level level, Player player, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        player.getInventory().add(stack);
        if (!stack.isEmpty()) {
            ItemEntity item = new ItemEntity(level, player.getX(), player.getY(), player.getZ(), stack.copy());
            item.setThrower(player.getUUID());
            level.addFreshEntity(item);
            stack.setCount(0);
        }
    }

    @Override
    public Component getName(ItemStack stack) {
        ItemStack display = getDisplayStack(stack);
        if (!display.isEmpty()) {
            return Component.translatable(PMBTranslationKey.Item.PACKAGE_NAMED.key(), display.getHoverName());
        }
        return super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        ItemStack display = getDisplayStack(stack);
        if (!display.isEmpty()) {
            tooltip.add(Component.translatable(PMBTranslationKey.Tooltip.PACKAGE_DISPLAY.key(), display.getHoverName()).withStyle(ChatFormatting.GOLD));
        }
        super.appendHoverText(stack, level, tooltip, flag);
    }

    @Override
    public IPackageRecipeInfo getRecipeInfo(ItemStack stack) {
        return getRecipeInfoFromStack(stack);
    }

    @Override
    public int getIndex(ItemStack stack) {
        return getIndexFromStack(stack);
    }

    @Override
    public PatternType getPatternType(ItemStack stack) {
        return stack.hasTag() ? PatternType.fromName(stack.getTag().getString(TAG_PATTERN_TYPE)) : null;
    }

    private static IPackageRecipeInfo getRecipeInfoFromStack(ItemStack stack) {
        return stack.hasTag() ? MiscHelper.INSTANCE.loadRecipe(stack.getTag()) : null;
    }

    private static int getIndexFromStack(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getByte(TAG_INDEX) : -1;
    }
}
