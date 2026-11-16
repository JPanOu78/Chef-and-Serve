package com.mrzero784.chefandserve.common.util;

import com.mrzero784.chefandserve.ChefAndServe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class TableSeatScanner {

    public static final TagKey<Block> TAG_TABLES = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(ChefAndServe.MOD_ID, "tables"));
    public static final TagKey<Block> TAG_SEATS = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(ChefAndServe.MOD_ID, "seats"));
    public static final TagKey<Block> TAG_TABLE_BLACKLIST = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(ChefAndServe.MOD_ID, "table_blacklist"));
    public static final TagKey<Block> TAG_SEAT_BLACKLIST = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(ChefAndServe.MOD_ID, "seat_blacklist"));

    private static final String[] TABLE_KEYWORDS = {"table", "desk", "counter", "kotatsu"};
    private static final String[] SEAT_KEYWORDS = {"seat", "chair", "stool", "bench", "sofa", "couch", "cushion"};
    private static final String[] BLACKLIST_KEYWORDS = {"crafting_table", "enchanting_table", "smithing_table", "cartography_table", "fletching_table"};

    public static List<DiningSpot> scanShopZone(Level level, BlockPos pos1, BlockPos pos2) {
        List<DiningSpot> spots = new ArrayList<>();
        if (level == null || pos1 == null || pos2 == null) return spots;

        int minX = Math.min(pos1.getX(), pos2.getX());
        int maxX = Math.max(pos1.getX(), pos2.getX());
        int minY = Math.min(pos1.getY(), pos2.getY());
        int maxY = Math.max(pos1.getY(), pos2.getY());
        int minZ = Math.min(pos1.getZ(), pos2.getZ());
        int maxZ = Math.max(pos1.getZ(), pos2.getZ());

        // Clamp volume to reasonable size (max 64x64x64)
        if ((maxX - minX > 64) || (maxY - minY > 64) || (maxZ - minZ > 64)) {
            return spots;
        }

        Set<BlockPos> occupiedSeats = new HashSet<>();

        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos currentPos = new BlockPos(x, y, z);
                    BlockState state = level.getBlockState(currentPos);

                    // A valid dining spot is determined from the chair:
                    // 1. Must be a valid seat
                    if (!isSeat(state) || occupiedSeats.contains(currentPos)) {
                        continue;
                    }

                    // 2. Space above the chair must be clear so customer does not suffocate
                    BlockState aboveState = level.getBlockState(currentPos.above());
                    if (aboveState.isSolid() || (!aboveState.isAir() && aboveState.getCollisionShape(level, currentPos.above()).max(Direction.Axis.Y) > 0.5)) {
                        continue;
                    }

                    // 3. Must have a table directly adjacent in one of the 4 horizontal directions (หน้า หลัง ซ้าย ขวา)
                    BlockPos foundTablePos = null;
                    Direction tableDir = null;
                    for (Direction dir : Direction.Plane.HORIZONTAL) {
                        BlockPos neighborPos = currentPos.relative(dir);
                        BlockState neighborState = level.getBlockState(neighborPos);
                        if (isTable(neighborState)) {
                            foundTablePos = neighborPos;
                            tableDir = dir;
                            break;
                        }
                    }

                    if (foundTablePos == null) {
                        continue; // No adjacent dining table found for this chair
                    }

                    // 4. Must have an accessible approach floor so customer can walk to the chair without being blocked by tables/walls
                    boolean hasApproach = false;
                    for (Direction dir : Direction.Plane.HORIZONTAL) {
                        if (dir == tableDir) continue; // Skip table direction
                        BlockPos adj = currentPos.relative(dir);
                        if (hasWalkableApproach(level, adj)) {
                            hasApproach = true;
                            break;
                        }
                    }
                    if (!hasApproach && !hasWalkableApproach(level, currentPos)) {
                        continue; // Inaccessible chair completely boxed in
                    }

                    double seatHeight = getSeatHeight(level, currentPos, state);
                    Direction facing = tableDir; // Seat faces towards the dining table

                    spots.add(new DiningSpot(foundTablePos.immutable(), currentPos.immutable(), facing, seatHeight));
                    occupiedSeats.add(currentPos.immutable());
                }
            }
        }

        return spots;
    }

    public static boolean hasWalkableApproach(Level level, BlockPos pos) {
        if (level == null) return false;
        BlockState feet = level.getBlockState(pos);
        BlockState head = level.getBlockState(pos.above());
        BlockState floor = level.getBlockState(pos.below());

        // Floor below must support standing (solid or non-empty collision)
        boolean floorSupports = !floor.isAir() && (floor.isSolid() || !floor.getCollisionShape(level, pos.below()).isEmpty());
        // Feet must be passable: empty air, or low obstacle (carpet, snow, trapdoor <= 0.38 block height)
        VoxelShape feetShape = feet.getCollisionShape(level, pos);
        boolean feetPassable = !feet.isSolid() && (feetShape.isEmpty() || feetShape.max(Direction.Axis.Y) <= 0.38);
        // Head must be passable: empty air or non-solid
        VoxelShape headShape = head.getCollisionShape(level, pos.above());
        boolean headPassable = !head.isSolid() && (headShape.isEmpty() || headShape.max(Direction.Axis.Y) <= 0.1);

        return floorSupports && feetPassable && headPassable;
    }

    public static boolean isTable(BlockState state) {
        if (state.isAir()) return false;
        if (state.is(TAG_TABLE_BLACKLIST)) return false;
        if (state.is(TAG_TABLES)) return true;

        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        String path = id.getPath().toLowerCase();

        for (String blacklisted : BLACKLIST_KEYWORDS) {
            if (path.contains(blacklisted)) return false;
        }

        for (String kw : TABLE_KEYWORDS) {
            if (path.contains(kw)) return true;
        }

        return false;
    }

    public static boolean isSeat(BlockState state) {
        if (state.isAir()) return false;
        if (state.is(TAG_SEAT_BLACKLIST)) return false;
        if (state.is(TAG_SEATS)) return true;

        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        String path = id.getPath().toLowerCase();

        for (String kw : SEAT_KEYWORDS) {
            if (path.contains(kw)) return true;
        }

        return false;
    }

    public static double getSeatHeight(Level level, BlockPos pos, BlockState state) {
        try {
            VoxelShape shape = state.getCollisionShape(level, pos);
            if (shape.isEmpty()) {
                shape = state.getShape(level, pos);
            }
            if (!shape.isEmpty()) {
                double bestCushionY = -1.0;
                // Sample exact center (0.5, 0.5): chair cushions cover the center, while backrests are along the edges
                for (net.minecraft.world.phys.AABB box : shape.toAabbs()) {
                    if (box.minX <= 0.5 && box.maxX >= 0.5 && box.minZ <= 0.5 && box.maxZ >= 0.5) {
                        if (box.maxY <= 0.75) {
                            bestCushionY = Math.max(bestCushionY, box.maxY);
                        }
                    }
                }
                if (bestCushionY > 0.0) {
                    return bestCushionY;
                }

                // Also check visual shape if collision shape was a single full bounding box
                VoxelShape visualShape = state.getShape(level, pos);
                for (net.minecraft.world.phys.AABB box : visualShape.toAabbs()) {
                    if (box.minX <= 0.5 && box.maxX >= 0.5 && box.minZ <= 0.5 && box.maxZ >= 0.5) {
                        if (box.maxY <= 0.75) {
                            bestCushionY = Math.max(bestCushionY, box.maxY);
                        }
                    }
                }
                if (bestCushionY > 0.0) {
                    return bestCushionY;
                }

                double maxY = shape.max(Direction.Axis.Y);
                if (maxY > 0.75) {
                    return 0.5; // Standard chair cushion height when full-height box is used
                }
                return Math.max(0.0625, maxY);
            }
        } catch (Exception ignored) {}
        return 0.5; // Default half-block height
    }
}

