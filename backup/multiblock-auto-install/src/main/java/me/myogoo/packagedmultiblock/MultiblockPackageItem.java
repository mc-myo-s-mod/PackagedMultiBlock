package me.myogoo.packagedmultiblock;

import blusunrize.immersiveengineering.api.multiblocks.MultiblockHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.List;

public class MultiblockPackageItem extends Item {
    private final PMBMultiblockItems.Definition definition;

    public MultiblockPackageItem(PMBMultiblockItems.Definition definition, Properties properties) {
        super(properties);
        this.definition = definition;
    }

    public PMBMultiblockItems.Definition definition() {
        return definition;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.packagedmultiblock.package.header").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.packagedmultiblock.package.step1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.packagedmultiblock.package.step2").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.packagedmultiblock.package.step3").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.packagedmultiblock.package.warning").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        var player = context.getPlayer();
        if (!(level instanceof ServerLevel serverLevel) || player == null) {
            return InteractionResult.PASS;
        }
        var optional = IERecipeHelper.findMultiblock(definition.multiblockId());
        if (optional.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.packagedmultiblock.missing_multiblock", definition.multiblockId().toString()), true);
            return InteractionResult.FAIL;
        }

        MultiblockHandler.IMultiblock multiblock = optional.get();
        BlockPos origin = context.getClickedPos().relative(context.getClickedFace());
        List<StructureTemplate.StructureBlockInfo> structure = multiblock.getStructure(level);
        for (StructureTemplate.StructureBlockInfo info : structure) {
            BlockState state = info.state();
            if (state.isAir() || state.is(Blocks.STRUCTURE_VOID)) {
                continue;
            }
            BlockPos placePos = origin.offset(info.pos());
            BlockState existing = level.getBlockState(placePos);
            if (!existing.canBeReplaced()) {
                player.displayClientMessage(Component.translatable("message.packagedmultiblock.blocked", placePos.getX(), placePos.getY(), placePos.getZ()), true);
                return InteractionResult.FAIL;
            }
        }

        for (StructureTemplate.StructureBlockInfo info : structure) {
            BlockState state = info.state();
            if (state.isAir() || state.is(Blocks.STRUCTURE_VOID)) {
                continue;
            }
            serverLevel.setBlockAndUpdate(origin.offset(info.pos()), state);
        }

        if (!player.getAbilities().instabuild) {
            context.getItemInHand().shrink(1);
        }
        player.displayClientMessage(Component.translatable("message.packagedmultiblock.placed", getDescription()), true);
        return InteractionResult.CONSUME;
    }
}
