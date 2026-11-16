package com.mrzero784.chefandserve.common.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record DiningSpot(BlockPos tablePos, BlockPos seatPos, Direction seatFacing, double seatHeight) {

    public static final Codec<DiningSpot> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    BlockPos.CODEC.fieldOf("table_pos").forGetter(DiningSpot::tablePos),
                    BlockPos.CODEC.fieldOf("seat_pos").forGetter(DiningSpot::seatPos),
                    Direction.CODEC.fieldOf("facing").forGetter(DiningSpot::seatFacing),
                    Codec.DOUBLE.fieldOf("seat_height").forGetter(DiningSpot::seatHeight)
            ).apply(instance, DiningSpot::new)
    );

    public static final StreamCodec<ByteBuf, DiningSpot> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, DiningSpot::tablePos,
            BlockPos.STREAM_CODEC, DiningSpot::seatPos,
            Direction.STREAM_CODEC, DiningSpot::seatFacing,
            ByteBufCodecs.DOUBLE, DiningSpot::seatHeight,
            DiningSpot::new
    );

    public BlockPos getApproachPos(net.minecraft.world.level.Level level) {
        return getApproachPos(level, null);
    }

    public BlockPos getApproachPos(net.minecraft.world.level.Level level, BlockPos mobPos) {
        Direction back = seatFacing.getOpposite();
        Direction left = seatFacing.getClockWise();
        Direction right = seatFacing.getCounterClockWise();

        Direction[] candidates = new Direction[]{back, left, right};
        java.util.List<BlockPos> validApproaches = new java.util.ArrayList<>();
        for (Direction dir : candidates) {
            BlockPos adj = seatPos.relative(dir);
            if (TableSeatScanner.hasWalkableApproach(level, adj)) {
                validApproaches.add(adj);
            }
        }

        if (validApproaches.isEmpty()) {
            return seatPos.relative(back);
        }

        if (mobPos != null && validApproaches.size() > 1) {
            // Pick approach closest to the mob's position so they don't awkwardly walk past the table
            validApproaches.sort((a, b) -> Double.compare(a.distSqr(mobPos), b.distSqr(mobPos)));
        }

        return validApproaches.get(0);
    }
}

