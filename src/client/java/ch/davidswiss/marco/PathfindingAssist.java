package ch.davidswiss.marco;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Safe flat-route planner with opt-in walking using ordinary client movement input. */
public final class PathfindingAssist {
    private PathfindingAssist() {}

    public static boolean enabled = true;
    public static boolean autoWalk = false;
    private static List<BlockPos> route = List.of();
    private static String status = "Set a waypoint to calculate a route";
    private static int refreshTicks;
    private static BlockPos automationTarget;
    private static boolean controllingForward;
    private static boolean controllingJump;

    public static void setAutomationTarget(BlockPos target) {
        automationTarget = target;
        enabled = true;
        autoWalk = true;
        refreshTicks = 0;
    }

    public static void clearAutomationTarget() {
        automationTarget = null;
        stopWalking(Minecraft.getInstance());
    }

    public static void tick(Minecraft client) {
        if (!enabled || client.player == null || client.level == null || client.gui.screen() != null) {
            route = List.of();
            stopWalking(client);
            status = enabled ? "Set a waypoint to calculate a route" : "Pathfinding OFF";
            return;
        }
        BlockPos target = automationTarget != null ? automationTarget : MarcoState.waypoint;
        if (target == null) {
            route = List.of();
            stopWalking(client);
            status = "Set a waypoint to calculate a route";
            return;
        }
        if (autoWalk && hasManualMovementInput(client)) {
            autoWalk = false;
            automationTarget = null;
            stopWalking(client);
            status = "Auto-walk paused: manual keyboard input";
            MarcoConfig.save();
            return;
        }
        if (refreshTicks-- > 0) {
            if (autoWalk) followRoute(client);
            return;
        }
        refreshTicks = 5;
        calculate(client.level, client.player.blockPosition(), target);
        if (autoWalk) followRoute(client);
        else stopWalking(client);
    }

    private static boolean hasManualMovementInput(Minecraft client) {
        return isPhysicallyDown(client.options.keyUp)
                || isPhysicallyDown(client.options.keyDown)
                || isPhysicallyDown(client.options.keyLeft)
                || isPhysicallyDown(client.options.keyRight)
                || isPhysicallyDown(client.options.keyJump)
                || isPhysicallyDown(client.options.keySprint);
    }

    private static boolean isPhysicallyDown(net.minecraft.client.KeyMapping mapping) {
        int code = mapping.getDefaultKey().getValue();
        return code >= 0 && InputConstants.isKeyDown(code);
    }

    private static void followRoute(Minecraft client) {
        if (client.player == null || client.options == null) return;
        if (route.isEmpty()) {
            stopWalking(client);
            if (automationTarget != null) {
                automationTarget = null;
                autoWalk = false;
                status = "Automation destination reached";
            }
            return;
        }
        BlockPos next = route.getFirst();
        double dx = next.getX() + 0.5 - client.player.getX();
        double dz = next.getZ() + 0.5 - client.player.getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (distance < 0.22) {
            stopWalking(client);
            refreshTicks = 0;
            return;
        }
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        client.player.setYRot(yaw);
        // Only assert controls MARCO needs; never clear the player's other movement keys.
        client.options.keyUp.setDown(true);
        controllingForward = true;
        if (next.getY() > client.player.blockPosition().getY()) {
            client.options.keyJump.setDown(true);
            controllingJump = true;
        } else if (controllingJump) {
            client.options.keyJump.setDown(false);
            controllingJump = false;
        }
    }

    private static void stopWalking(Minecraft client) {
        if (client == null || client.options == null) return;
        if (controllingForward) {
            if (!isPhysicallyDown(client.options.keyUp)) client.options.keyUp.setDown(false);
            controllingForward = false;
        }
        if (controllingJump) {
            if (!isPhysicallyDown(client.options.keyJump)) client.options.keyJump.setDown(false);
            controllingJump = false;
        }
    }

    private static void calculate(Level level, BlockPos start, BlockPos target) {
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Map<BlockPos, BlockPos> previous = new HashMap<>();
        Set<BlockPos> visited = new HashSet<>();
        queue.add(start);
        visited.add(start);

        int[][] directions = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        boolean found = false;

        // Search ordinary walkable steps, including one-block rises and drops.
        // A rise is followed with a normal jump input; no blocks are broken.
        while (!queue.isEmpty() && visited.size() <= 8192) {
            BlockPos current = queue.removeFirst();
            if (current.equals(target)) { found = true; break; }
            for (int[] direction : directions) {
                for (int dy = 1; dy >= -1; dy--) {
                    BlockPos next = current.offset(direction[0], dy, direction[1]);
                    if (Math.abs(next.getX() - start.getX()) > 32
                            || Math.abs(next.getZ() - start.getZ()) > 32
                            || Math.abs(next.getY() - start.getY()) > 16
                            || visited.contains(next) || !walkable(level, next)) continue;
                    visited.add(next);
                    previous.put(next, current);
                    queue.addLast(next);
                }
            }
        }

        if (!found) {
            route = List.of();
            status = "No safe route found in loaded area (steps up/down supported)";
            return;
        }

        List<BlockPos> reversed = new ArrayList<>();
        BlockPos cursor = target;
        while (!cursor.equals(start)) {
            reversed.add(cursor);
            cursor = previous.get(cursor);
            if (cursor == null) { route = List.of(); status = "Route calculation failed"; return; }
        }
        java.util.Collections.reverse(reversed);
        route = List.copyOf(reversed);
        status = route.isEmpty() ? "Waypoint reached" : "Route: " + route.size() + " steps";
    }

    private static boolean walkable(Level level, BlockPos feet) {
        if (!level.hasChunkAt(feet) || !level.hasChunkAt(feet.above()) || !level.hasChunkAt(feet.below())) {
            return false;
        }
        BlockPos head = feet.above();
        BlockPos floor = feet.below();
        return level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                && level.getBlockState(head).getCollisionShape(level, head).isEmpty()
                && !level.getBlockState(floor).getCollisionShape(level, floor).isEmpty()
                && level.getFluidState(feet).isEmpty()
                && level.getFluidState(head).isEmpty();
    }

    public static String status() {
        if (!enabled) return "Pathfinding OFF";
        if (!route.isEmpty()) {
            BlockPos next = route.getFirst();
            return status + " | Next: " + next.getX() + " " + next.getY() + " " + next.getZ();
        }
        return status;
    }
}