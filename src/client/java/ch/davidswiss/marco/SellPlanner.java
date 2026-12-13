package ch.davidswiss.marco;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Read-only sale preview. It never moves items, opens server menus, or sends commands.
 * Only common ore blocks and raw ore items are proposed; valuables are always excluded.
 */
public final class SellPlanner {
    private SellPlanner() {}

    public static boolean previewEnabled = false;
    private static String status = "Sale preview: OFF";

    public static void refresh(Minecraft client) {
        if (!previewEnabled || client.player == null) {
            status = "Sale preview: OFF";
            return;
        }

        int stacks = 0;
        int items = 0;
        var inventory = client.player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            var stack = inventory.getItem(slot);
            if (stack.isEmpty()) continue;
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            if (isProtected(id) || !isCandidate(id)) continue;
            stacks++;
            items += stack.getCount();
        }
        status = "Sale preview: " + items + " items in " + stacks + " stacks (manual review)";
    }

    public static String status() {
        return status;
    }

    private static boolean isProtected(String id) {
        return id.contains("diamond") || id.contains("emerald") || id.contains("netherite")
                || id.contains("ancient_debris") || id.contains("shulker")
                || id.contains("pickaxe") || id.contains("axe") || id.contains("shovel")
                || id.contains("hoe") || id.contains("sword") || id.contains("armor")
                || id.contains("helmet") || id.contains("chestplate") || id.contains("leggings")
                || id.contains("boots") || id.contains("food");
    }

    private static boolean isCandidate(String id) {
        if (id.endsWith("_ore") || id.startsWith("deepslate_") && id.endsWith("_ore")) return true;
        return id.equals("raw_iron") || id.equals("raw_copper") || id.equals("raw_gold")
                || id.equals("coal") || id.equals("iron_ingot") || id.equals("copper_ingot")
                || id.equals("gold_ingot");
    }
}
