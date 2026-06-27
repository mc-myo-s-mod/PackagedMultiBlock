package me.myogoo.packagedmultiblock.mixin;

import me.myogoo.packagedmultiblock.integration.appeng.PMBPackageTransferHelper;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import thelm.packagedauto.block.entity.PackagerBlockEntity;

@Mixin(targets = {
        "thelm.packagedauto.block.entity.PackagerBlockEntity",
        "thelm.packagedauto.integration.appeng.blockentity.AEPackagerBlockEntity"
}, remap = false)
public abstract class PackagerEjectToMultiBlockPackagerMixin {
    @Inject(method = "ejectItem", at = @At("HEAD"), cancellable = true, remap = false)
    private void packagedmultiblock$ejectToMultiBlockPackager(CallbackInfo ci) {
        PackagerBlockEntity packager = (PackagerBlockEntity) (Object) this;
        BlockEntity blockEntity = (BlockEntity) (Object) this;
        if (PMBPackageTransferHelper.moveOutputToAdjacentMultiBlockPackager(
                blockEntity.getLevel(), blockEntity.getBlockPos(), packager.getItemHandler(), 9)) {
            ci.cancel();
        }
    }
}
