package ch.davidswiss.marco;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Selects the best tool already present in the hotbar for the block
 * currently targeted by the player. It uses ordinary client controls
 * and never mines or attacks by itself.
 */
public final class SmartToolManager {
    private SmartToolManager() {}

    public static boolean enabled = true;
    private static int lastSlot = -1;
    private static int cooldown = 0;

    public static void tick(Minecraft client) {
        if (!enabled || client.player == null || client.level == null) return;
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (!client.options.keyAttack.isDown()) return;
        if (!(client.hitResult instanceof BlockHitResult hit)
                || client.hitResult.getType() != HitResult.Type.BLOCK) return;

        var state = client.level.getBlockState(hit.getBlockPos());
        var inventory = client.player.getInventory();
        int current = inventory.getSelectedSlot();
        float currentSpeed = inventory.getItem(current).getDestroySpeed(state);
        int bestSlot = current;
        float bestSpeed = currentSpeed;

        for (int slot = 0; slot < 9; slot++) {
            var stack = inventory.getItem(slot);
            if (stack.isEmpty()) continue;
            float speed = stack.getDestroySpeed(state);
            if (speed > bestSpeed + 0.05f) {
                bestSpeed = speed;
                bestSlot = slot;
            }
        }

        if (bestSlot != current) {
            inventory.setSelectedSlot(bestSlot);
            lastSlot = bestSlot;
            cooldown = 5;
        }
    }

    public static int selectedSlot() {
        return lastSlot;
    }
}
