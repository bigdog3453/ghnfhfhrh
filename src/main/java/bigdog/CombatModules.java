package bigdog;

import java.util.Comparator;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Combat modules for BigDogVisuals (1.21.11 Yarn mappings). */
public final class CombatModules {
    public static boolean autoTotem = false;
    public static boolean autoCrystal = false;
    public static boolean autoAnchor = false;
    public static boolean safeAnchor = true;

    public static int crystalDelay = 2;
    public static double crystalRange = 4.5;
    public static int anchorDelay = 3;
    public static double anchorRange = 4.5;

    private static int crystalCooldown = 0;
    private static int anchorCooldown = 0;

    private CombatModules() {}

    public static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;
        if (mc.isPaused()) return;

        if (autoTotem) tickAutoTotem(mc);
        if (autoCrystal) tickAutoCrystal(mc);
        if (autoAnchor) tickAutoAnchor(mc);
    }

    private static void tickAutoTotem(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.interactionManager == null) return;
        if (player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;
        if (mc.currentScreen != null) return;

        PlayerInventory inv = player.getInventory();
        int foundSlot = -1;
        for (int i = 0; i < 36; i++) {
            if (inv.getStack(i).isOf(Items.TOTEM_OF_UNDYING)) {
                foundSlot = i;
                break;
            }
        }
        if (foundSlot == -1) return;

        int syncId = player.playerScreenHandler.syncId;
        int screenSlot = foundSlot < 9 ? foundSlot + 36 : foundSlot;
        mc.interactionManager.clickSlot(syncId, screenSlot, 0, SlotActionType.PICKUP, player);
        mc.interactionManager.clickSlot(syncId, 45, 0, SlotActionType.PICKUP, player);
        if (!player.playerScreenHandler.getCursorStack().isEmpty()) {
            mc.interactionManager.clickSlot(syncId, screenSlot, 0, SlotActionType.PICKUP, player);
        }
    }

    private static void tickAutoCrystal(MinecraftClient mc) {
        if (crystalCooldown > 0) {
            crystalCooldown--;
            return;
        }
        ClientPlayerEntity player = mc.player;
        ClientWorld world = mc.world;
        if (player == null || world == null || mc.interactionManager == null) return;

        PlayerEntity target = findNearestTarget(world, player, crystalRange + 2.0);
        if (target == null) return;

        // 1. Detonate nearby End Crystals threatening the target
        for (Entity e : world.getEntities()) {
            if (e instanceof EndCrystalEntity crystal
                    && player.squaredDistanceTo(crystal) <= crystalRange * crystalRange
                    && crystal.squaredDistanceTo(target) <= 36.0) {
                if (safeAnchor && crystal.getY() >= player.getY() - 0.5 && player.squaredDistanceTo(crystal) < 6.25) {
                    continue; // Avoid self-pop when safe mode is active
                }
                mc.interactionManager.attackEntity(player, crystal);
                player.swingHand(Hand.MAIN_HAND);
                crystalCooldown = crystalDelay;
                return;
            }
        }

        // 2. Place a crystal on obsidian/bedrock adjacent to the target
        int crystalSlot = findHotbarItem(player, Items.END_CRYSTAL);
        if (crystalSlot == -1) return;

        BlockPos targetPos = target.getBlockPos();
        BlockPos bestBase = null;
        double bestDist = Double.MAX_VALUE;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 1; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos base = targetPos.add(dx, dy, dz);
                    if (!canPlaceCrystal(world, base)) continue;
                    Vec3d center = Vec3d.ofCenter(base);
                    double pDistSq = player.getEyePos().squaredDistanceTo(center);
                    if (pDistSq > crystalRange * crystalRange) continue;
                    double tDistSq = target.squaredDistanceTo(center);
                    if (tDistSq < bestDist) {
                        bestDist = tDistSq;
                        bestBase = base;
                    }
                }
            }
        }

        if (bestBase != null) {
            int prev = player.getInventory().getSelectedSlot();
            player.getInventory().setSelectedSlot(crystalSlot);
            BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(bestBase).add(0, 0.5, 0), Direction.UP, bestBase, false);
            mc.interactionManager.interactBlock(player, Hand.MAIN_HAND, hit);
            player.swingHand(Hand.MAIN_HAND);
            player.getInventory().setSelectedSlot(prev);
            crystalCooldown = crystalDelay;
        }
    }

    private static boolean canPlaceCrystal(ClientWorld world, BlockPos base) {
        BlockState state = world.getBlockState(base);
        if (!state.isOf(Blocks.OBSIDIAN) && !state.isOf(Blocks.BEDROCK)) return false;
        BlockPos up = base.up();
        if (!world.getBlockState(up).isAir()) return false;
        Box box = new Box(up.getX(), up.getY(), up.getZ(), up.getX() + 1.0, up.getY() + 2.0, up.getZ() + 1.0);
        return world.getOtherEntities(null, box).isEmpty();
    }

    private static void tickAutoAnchor(MinecraftClient mc) {
        if (anchorCooldown > 0) {
            anchorCooldown--;
            return;
        }
        ClientPlayerEntity player = mc.player;
        ClientWorld world = mc.world;
        if (player == null || world == null || mc.interactionManager == null) return;

        // Respawn anchors explode outside the Nether
        if (world.getRegistryKey() == World.NETHER) return;

        PlayerEntity target = findNearestTarget(world, player, anchorRange + 2.0);
        if (target == null) return;

        int anchorSlot = findHotbarItem(player, Items.RESPAWN_ANCHOR);
        int glowstoneSlot = findHotbarItem(player, Items.GLOWSTONE);
        if (glowstoneSlot == -1) return;

        // Check if an anchor already exists near the target
        BlockPos existingAnchor = findNearbyAnchor(world, target.getBlockPos(), 3);
        if (existingAnchor != null) {
            if (player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(existingAnchor)) > anchorRange * anchorRange) return;
            if (safeAnchor && !isSafeToDetonate(world, player, existingAnchor)) return;

            BlockState state = world.getBlockState(existingAnchor);
            int charges = state.get(RespawnAnchorBlock.CHARGES);
            int prev = player.getInventory().getSelectedSlot();
            BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(existingAnchor), Direction.UP, existingAnchor, false);

            if (charges == 0) {
                player.getInventory().setSelectedSlot(glowstoneSlot);
                mc.interactionManager.interactBlock(player, Hand.MAIN_HAND, hit);
                player.swingHand(Hand.MAIN_HAND);
            } else {
                // Switch away from glowstone to detonate
                int detonateSlot = anchorSlot != -1 ? anchorSlot : (glowstoneSlot == 0 ? 1 : 0);
                player.getInventory().setSelectedSlot(detonateSlot);
                mc.interactionManager.interactBlock(player, Hand.MAIN_HAND, hit);
                player.swingHand(Hand.MAIN_HAND);
            }
            player.getInventory().setSelectedSlot(prev);
            anchorCooldown = anchorDelay;
            return;
        }

        // Place a new anchor near target
        if (anchorSlot == -1) return;
        BlockPos placePos = findAnchorPlacePos(world, player, target);
        if (placePos != null) {
            if (safeAnchor && !isSafeToDetonate(world, player, placePos)) return;
            int prev = player.getInventory().getSelectedSlot();
            player.getInventory().setSelectedSlot(anchorSlot);
            BlockPos support = placePos.down();
            BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(support).add(0, 0.5, 0), Direction.UP, support, false);
            mc.interactionManager.interactBlock(player, Hand.MAIN_HAND, hit);
            player.swingHand(Hand.MAIN_HAND);
            player.getInventory().setSelectedSlot(prev);
            anchorCooldown = anchorDelay;
        }
    }

    private static boolean isSafeToDetonate(ClientWorld world, ClientPlayerEntity player, BlockPos anchorPos) {
        double distSq = player.squaredDistanceTo(Vec3d.ofCenter(anchorPos));
        // Safe Anchor requires either distance >= 3.5 blocks or a blast-resistant cover block between player and anchor
        if (distSq >= 12.25) return true;
        BlockPos playerFeet = player.getBlockPos();
        int dx = Integer.compare(anchorPos.getX(), playerFeet.getX());
        int dz = Integer.compare(anchorPos.getZ(), playerFeet.getZ());
        BlockPos shieldPos = playerFeet.add(dx, 0, dz);
        BlockState shield = world.getBlockState(shieldPos);
        return !shield.isAir() && shield.getBlock().getBlastResistance() >= 6.0f;
    }

    private static BlockPos findNearbyAnchor(ClientWorld world, BlockPos center, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos p = center.add(dx, dy, dz);
                    if (world.getBlockState(p).isOf(Blocks.RESPAWN_ANCHOR)) return p;
                }
            }
        }
        return null;
    }

    private static BlockPos findAnchorPlacePos(ClientWorld world, ClientPlayerEntity player, PlayerEntity target) {
        BlockPos tPos = target.getBlockPos();
        Direction[] dirs = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.UP};
        for (Direction d : dirs) {
            BlockPos candidate = tPos.offset(d);
            if (!world.getBlockState(candidate).isReplaceable()) continue;
            BlockPos support = candidate.down();
            if (!world.getBlockState(support).isSideSolidFullSquare(world, support, Direction.UP)) continue;
            if (!world.getOtherEntities(null, new Box(candidate)).isEmpty()) continue;
            if (player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(candidate)) <= anchorRange * anchorRange) {
                return candidate;
            }
        }
        return null;
    }

    private static PlayerEntity findNearestTarget(ClientWorld world, ClientPlayerEntity self, double maxRange) {
        return world.getPlayers().stream()
                .filter(p -> p != self && p.isAlive() && !p.isSpectator() && !p.isCreative())
                .filter(p -> self.squaredDistanceTo(p) <= maxRange * maxRange)
                .min(Comparator.comparingDouble(self::squaredDistanceTo))
                .orElse(null);
    }

    private static int findHotbarItem(ClientPlayerEntity player, Item item) {
        for (int i = 0; i < 9; i++) {
            if (player.getInventory().getStack(i).isOf(item)) return i;
        }
        return -1;
    }
}
