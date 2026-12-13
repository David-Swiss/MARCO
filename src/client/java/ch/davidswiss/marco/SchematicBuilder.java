package ch.davidswiss.marco;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/** Places schematic blocks through normal game interactions; never bypasses server rules. */
public final class SchematicBuilder {
    private SchematicBuilder() {}

    private static SchematicFile.Blueprint blueprint;
    private static BlockPos anchor;
    private static int cursor, placed, skipped, tickDelay, pendingTicks;
    private static boolean running, autoMove = true, autoMineObstructions = true;
    private static BlockPos pendingTarget, miningTarget;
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
        pendingTarget = miningTarget = null;
        running = true;
        status = "Building from anchor " + anchor.toShortString();
    }

    public static void stop() {
        running = false;
        pendingTarget = miningTarget = null;
        PathfindingAssist.clearAutomationTarget();
        if (blueprint != null) status = "Paused: " + placed + " placed, " + skipped + " skipped";
    }

    public static boolean isRunning() { return running; }
    public static String status() { return status; }
    public static int placed() { return placed; }
    public static int total() { return blueprint == null ? 0 : blueprint.placements().size(); }

    public static void tick(Minecraft client) {
        if (!running || blueprint == null || client.player == null || client.level == null || client.gameMode == null)
            return;
        if (client.gui.screen() != null) { PathfindingAssist.clearAutomationTarget(); return; }
        if (tickDelay-- > 0) return;
        tickDelay = 2;

        if (pendingTarget != null) {
            if (!client.level.getBlockState(pendingTarget).isAir()) {
                // The server/world acknowledged a placement or the target changed.
                BlockState expected = resolve(blueprint.placements().get(cursor));
                if (expected != null && client.level.getBlockState(pendingTarget).equals(expected)) {
                    placed++;
                    cursor++;
                } else if (++pendingTicks > 12) {
                    status = "Placement not confirmed by world; paused";
                    stop();
                    return;
                }
                pendingTarget = null;
                pendingTicks = 0;
            } else if (++pendingTicks > 12) {
                status = "Placement not confirmed by server; paused";
                stop();
                return;
            } else return;
        }

        var blocks = blueprint.placements();
        int checked = 0;
        while (cursor < blocks.size() && checked++ < 160) {
            SchematicFile.Placement placement = blocks.get(cursor);
            BlockState wanted = resolve(placement);
            if (wanted == null) { skipped++; cursor++; continue; }

            BlockPos target = anchor.offset(placement.x(), placement.y(), placement.z());
            BlockState existing = client.level.getBlockState(target);
            if (existing.equals(wanted)) { cursor++; continue; }

            if (!existing.canBeReplaced()) {
                if (autoMineObstructions && !existing.hasBlockEntity()) {
                    if (!target.equals(miningTarget)) {
                        miningTarget = target.immutable();
                        selectBestTool(client, existing);
                        client.gameMode.startDestroyBlock(target, Direction.UP);
                    } else {
                        selectBestTool(client, existing);
                        client.gameMode.continueDestroyBlock(target, Direction.UP);
                    }
                    status = "Mining build obstruction: " + target.toShortString();
                    return;
                }
                skipped++;
                cursor++;
                continue;
            }
            miningTarget = null;

            int slot = findHotbarSlot(client, wanted.getBlock());
            if (slot < 0) {
                status = "Missing item: " + placement.blockId() + " (" + placed + "/" + blocks.size() + ")";
                stop();
                return;
            }
            if (client.player.getInventory().getSelectedSlot() != slot)
                client.player.getInventory().setSelectedSlot(slot);

            BlockHitResult hit = findSupport(client, target);
            if (hit == null) {
                if (autoMove) {
                    BlockPos approach = findApproach(client, target);
                    if (approach != null) {
                        PathfindingAssist.setAutomationTarget(approach);
                        status = "Walking to build position " + approach.toShortString();
                        return;
                    }
                }
                status = "No reachable support near " + target.toShortString()
                        + " — move closer or build support first";
                stop();
                return;
            }

            PathfindingAssist.clearAutomationTarget();
            client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit);
            pendingTarget = target.immutable();
            pendingTicks = 0;
            status = "Waiting for placement confirmation: " + placed + "/" + blocks.size();
            return;
        }

        if (cursor >= blocks.size()) {
            running = false;
            PathfindingAssist.clearAutomationTarget();
            status = "Finished: " + placed + " placed, " + skipped + " skipped";
        }
    }

    private static BlockPos findApproach(Minecraft client, BlockPos target) {
        BlockPos feet = client.player.blockPosition();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos candidate = target.relative(direction);
            if (candidate.getY() != feet.getY()) continue;
            if (!client.level.getBlockState(candidate).getCollisionShape(client.level, candidate).isEmpty()
                    || !client.level.getBlockState(candidate.above()).getCollisionShape(client.level, candidate.above()).isEmpty()
                    || client.level.getBlockState(candidate.below()).getCollisionShape(client.level, candidate.below()).isEmpty()
                    || !client.level.getFluidState(candidate).isEmpty()) continue;
            double distance = candidate.distToCenterSqr(client.player.position());
            if (distance < bestDistance) { best = candidate; bestDistance = distance; }
        }
        return best;
    }

    private static void selectBestTool(Minecraft client, BlockState state) {
        var inventory = client.player.getInventory();
        int bestSlot = inventory.getSelectedSlot();
        float bestSpeed = inventory.getItem(bestSlot).getDestroySpeed(state);
        for (int slot = 0; slot < 9; slot++) {
            float speed = inventory.getItem(slot).getDestroySpeed(state);
            if (speed > bestSpeed + 0.01f) { bestSpeed = speed; bestSlot = slot; }
        }
        inventory.setSelectedSlot(bestSlot);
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
        Identifier id = Identifier.tryParse(placement.blockId());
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