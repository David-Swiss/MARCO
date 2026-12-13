package ch.davidswiss.marco;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Selects the best tool from the hotbar only while the player is actively
 * mining a targeted block. It never attacks or mines automatically.
 */
public final class SmartToolManager {
    private SmartToolManager() {}

    public static boolean enabled = true;
    private static int cooldown;

    public static void tick(Minecraft client) {
        // Critical: never alter the selected slot while any inventory/menu is open.
        if (!enabled || client.player == null || client.level == null
                || client.gui.screen() != null || client.player.isUsingItem()) return;

        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (!client.options.keyAttack.isDown()) return;

        // When the player is actively swinging at an entity, prefer a sword
        // already in the hotbar. No attack is triggered by the mod itself.
        if (client.hitResult instanceof EntityHitResult) {
            for (int slot = 0; slot < 9; slot++) {
                var stack = client.player.getInventory().getItem(slot);
                String itemId = net.minecraft.core.registries.BuiltInRegistries.ITEM
                        .getKey(stack.getItem()).getPath();
                if (!stack.isEmpty() && itemId.endsWith("_sword")) {
                    if (client.player.getInventory().getSelectedSlot() != slot) {
                        client.player.getInventory().setSelectedSlot(slot);
                        cooldown = 5;
                    }
                    return;
                }
            }
            return;
        }

        if (!(client.hitResult instanceof BlockHitResult hit)
                || client.hitResult.getType() != HitResult.Type.BLOCK) return;

        var state = client.level.getBlockState(hit.getBlockPos());
        var inventory = client.player.getInventory();
        int current = inventory.getSelectedSlot();
        float currentSpeed = inventory.getItem(current).getDestroySpeed(state);
        int bestSlot = current;
        float bestSpeed = currentSpeed;

        // Compare only hotbar stacks; keep the current slot on ties.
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
            cooldown = 5;
        }
    }
}
