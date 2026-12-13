package ch.davidswiss.marco;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * Places schematic blocks through normal client interactions.
 * It never breaks blocks, bypasses server permissions, or sends custom packets.
 */
public final class SchematicBuilder {
    private SchematicBuilder() {}

    private static SchematicFile.Blueprint blueprint;
    private static BlockPos anchor;
    private static int cursor;
    private static int placed;
    private static int skipped;
    private static boolean running;
    private static int tickDelay;
    private static String status = "No schematic loaded";

    public static void setBlueprint(SchematicFile.Blueprint value) {
        stop();
        blueprint = value;
        cursor = placed = skipped = 0;
        status = value == null ? "No schematic loaded" : "Ready: " + value.summary().name();
    }

    public static void start(Minecraft client) {
        if (blueprint == null || client.player == null || client.level == null) {
            status = "Load a .litematic first";
            return;
        }
        anchor = client.player.blockPosition();
        cursor = placed = skipped = 0;
        running = true;
        status = "Building from anchor " + anchor.toShortString();
    }

    public static void stop() {
        running = false;
        if (blueprint != null) status = "Paused: " + placed + " placed, " + skipped + " skipped";
    }

    public static boolean isRunning() { return running; }
    public static String status() { return status; }
    public static int placed() { return placed; }
    public static int total() { return blueprint == null ? 0 : blueprint.placements().size(); }

    public static void tick(Minecraft client) {
        if (!running || blueprint == null || client.player == null || client.level == null || client.gameMode == null)
            return;
        if (tickDelay-- > 0) return;
        tickDelay = 2;

        var blocks = blueprint.placements();
        int checked = 0;
        while (cursor < blocks.size() && checked++ < 160) {
            SchematicFile.Placement placement = blocks.get(cursor);
            BlockState wanted = resolve(placement);
            if (wanted == null) {
                skipped++;
                cursor++;
                continue;
            }

            BlockPos target = anchor.offset(placement.x(), placement.y(), placement.z());
            BlockState existing = client.level.getBlockState(target);
            if (existing.equals(wanted)) {
                cursor++;
                continue;
            }
            if (!existing.canBeReplaced()) {
                skipped++;
                cursor++;
                continue;
            }

            int slot = findHotbarSlot(client, wanted.getBlock());
            if (slot < 0) {
                status = "Missing item: " + placement.blockId() + " (" + placed + "/" + blocks.size() + ")";
                running = false;
                return;
            }
            if (client.player.getInventory().getSelectedSlot() != slot)
                client.player.getInventory().setSelectedSlot(slot);

            BlockHitResult hit = findSupport(client, target);
            if (hit == null) {
                status = "No reachable support near " + target.toShortString()
                        + " — move closer or build the support first (" + placed + "/" + blocks.size() + ")";
                running = false;
                return;
            }

            client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit);
            cursor++;
            placed++;
            status = "Building: " + placed + "/" + blocks.size() + " | skipped " + skipped;
            return;
        }

        if (cursor >= blocks.size()) {
            running = false;
            status = "Finished: " + placed + " placed, " + skipped + " skipped";
        }
    }

    private static int findHotbarSlot(Minecraft client, Block block) {
        var item = block.asItem();
        if (item == net.minecraft.world.item.Items.AIR) return -1;
        for (int slot = 0; slot < 9; slot++)
            if (client.player.getInventory().getItem(slot).is(item)) return slot;
        return -1;
    }

    private static BlockHitResult findSupport(Minecraft client, BlockPos target) {
        Vec3 eye = client.player.getEyePosition();
        for (Direction direction : Direction.values()) {
            BlockPos support = target.relative(direction);
            BlockState supportState = client.level.getBlockState(support);
            if (supportState.isAir() || supportState.canBeReplaced()) continue;
            Direction face = direction.getOpposite();
            Vec3 hitPos = Vec3.atCenterOf(support).add(
                    face.getStepX() * 0.499, face.getStepY() * 0.499, face.getStepZ() * 0.499);
            if (eye.distanceToSqr(hitPos) <= 20.25)
                return new BlockHitResult(hitPos, face, support, false);
        }
        return null;
    }

    private static BlockState resolve(SchematicFile.Placement placement) {
        ResourceLocation id = ResourceLocation.tryParse(placement.blockId());
        if (id == null) return null;
        Block block = BuiltInRegistries.BLOCK.getValue(id);
        if (block == net.minecraft.world.level.block.Blocks.AIR) return null;
        BlockState state = block.defaultBlockState();
        for (var entry : placement.properties().entrySet()) {
            Property<?> property = block.getStateDefinition().getProperty(entry.getKey());
            if (property != null) state = applyProperty(state, property, entry.getValue());
        }
        return state;
    }

    private static <T extends Comparable<T>> BlockState applyProperty(
            BlockState state, Property<T> property, String value) {
        Optional<T> parsed = property.getValue(value);
        return parsed.map(t -> state.setValue(property, t)).orElse(state);
    }
}
