package me.myogoo.packagedmultiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class PMBPlacementRotation {
    private static final Map<UUID, Integer> SERVER_ROTATIONS = new ConcurrentHashMap<>();
    private static int clientQuarterTurns;

    private PMBPlacementRotation() {}

    public static int getClientQuarterTurns() {
        return clientQuarterTurns;
    }

    public static void resetClient() {
        clientQuarterTurns = 0;
    }

    public static int cycleClientClockwise() {
        clientQuarterTurns = normalize(clientQuarterTurns + 1);
        return clientQuarterTurns;
    }

    public static void setServerQuarterTurns(Player player, int quarterTurns) {
        SERVER_ROTATIONS.put(player.getUUID(), normalize(quarterTurns));
    }

    public static void clearServer(Player player) {
        SERVER_ROTATIONS.remove(player.getUUID());
    }

    public static int getServerQuarterTurns(Player player) {
        return SERVER_ROTATIONS.getOrDefault(player.getUUID(), 0);
    }

    public static int normalize(int quarterTurns) {
        return Math.floorMod(quarterTurns, 4);
    }

    public static String degreesText(int quarterTurns) {
        return String.valueOf(normalize(quarterTurns) * 90);
    }

    public static Rotation toRotation(int quarterTurns) {
        return switch (normalize(quarterTurns)) {
            case 1 -> Rotation.CLOCKWISE_90;
            case 2 -> Rotation.CLOCKWISE_180;
            case 3 -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    public static BlockPos rotatePos(BlockPos pos, int quarterTurns) {
        return pos.rotate(toRotation(quarterTurns));
    }

    @SuppressWarnings("deprecation")
    public static BlockState rotateState(BlockState state, int quarterTurns) {
        return state.rotate(toRotation(quarterTurns));
    }
}
