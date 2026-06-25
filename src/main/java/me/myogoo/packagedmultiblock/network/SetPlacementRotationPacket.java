package me.myogoo.packagedmultiblock.network;

import me.myogoo.packagedmultiblock.PackagedMultiBlock;
import me.myogoo.packagedmultiblock.PMBPlacementRotation;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SetPlacementRotationPacket(int quarterTurns) implements CustomPacketPayload {
    public static final Type<SetPlacementRotationPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(PackagedMultiBlock.MODID, "set_placement_rotation"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SetPlacementRotationPacket> STREAM_CODEC = ByteBufCodecs.VAR_INT
            .map(SetPlacementRotationPacket::new, SetPlacementRotationPacket::quarterTurns)
            .cast();

    @Override
    public Type<SetPlacementRotationPacket> type() {
        return TYPE;
    }

    public static void handle(SetPlacementRotationPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                PMBPlacementRotation.setServerQuarterTurns(player, packet.quarterTurns());
            }
        });
    }
}
