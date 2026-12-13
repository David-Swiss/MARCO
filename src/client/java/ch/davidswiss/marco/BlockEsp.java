package ch.davidswiss.marco;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Visible-only block radar. Every marker comes from a real client-side raycast;
 * blocks behind walls or outside the player's view are never scanned or exposed.
 */
public final class BlockEsp {
    private BlockEsp() {}

    public static boolean enabled = false;
    private static List<String> visibleMarkers = List.of();
    private static int refreshTicks;

    public static void tick(Minecraft client) {
        if (!enabled || client.player == null || client.level == null || client.gui.screen() != null) {
            visibleMarkers = List.of();
            return;
        }
        if (refreshTicks-- > 0) return;
        refreshTicks = 4;

        Map<BlockPos, String> found = new LinkedHashMap<>();
        Vec3 eye = client.player.getEyePosition();
        float yaw = client.player.getYRot();
        float pitch = client.player.getXRot();

        // A small fan of line-of-sight rays; each ray stops at its first block.
        int[] yawOffsets = {-42, -28, -14, 0, 14, 28, 42};
        int[] pitchOffsets = {-18, -6, 6, 18};
        for (int yawOffset : yawOffsets) {
            for (int pitchOffset : pitchOffsets) {
                Vec3 direction = Vec3.directionFromRotation(pitch + pitchOffset, yaw + yawOffset);
                Vec3 end = eye.add(direction.scale(24.0));
                var hit = client.level.clip(new net.minecraft.world.level.ClipContext(
                        eye, end,
                        net.minecraft.world.level.ClipContext.Block.OUTLINE,
                        net.minecraft.world.level.ClipContext.Fluid.NONE,
                        client.player));
                if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) continue;
                BlockPos pos = blockHit.getBlockPos();
                var state = client.level.getBlockState(pos);
                String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK
                        .getKey(state.getBlock()).getPath();
                if (!isInteresting(id)) continue;
                found.putIfAbsent(pos.immutable(), id);
            }
        }

        List<String> markers = new ArrayList<>();
        for (var entry : found.entrySet()) {
            BlockPos pos = entry.getKey();
            double distance = Math.sqrt(pos.distToCenterSqr(client.player.position()));
            markers.add(String.format(Locale.ROOT, "%s  %d %d %d  %.0fm",
                    entry.getValue().replace('_', ' '), pos.getX(), pos.getY(), pos.getZ(), distance));
            if (markers.size() >= 5) break;
        }
        visibleMarkers = List.copyOf(markers);
    }

    public static List<String> visibleMarkers() {
        return visibleMarkers;
    }

    public static void clear() {
        visibleMarkers = List.of();
    }

    private static boolean isInteresting(String id) {
        return id.endsWith("_ore") || id.equals("chest") || id.equals("trapped_chest")
                || id.equals("ender_chest") || id.equals("barrel") || id.equals("spawner")
                || id.equals("furnace") || id.equals("blast_furnace") || id.equals("smoker")
                || id.equals("crafting_table") || id.equals("enchanting_table")
                || id.equals("anvil") || id.equals("chipped_anvil") || id.equals("damaged_anvil");
    }
}
