package com.mrzero784.chefandserve.common.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.Optional;

public record ZoningBounds(Optional<BlockPos> pos1, Optional<BlockPos> pos2) {

    public static final ZoningBounds EMPTY = new ZoningBounds(Optional.empty(), Optional.empty());

    public static final Codec<ZoningBounds> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    BlockPos.CODEC.optionalFieldOf("pos1").forGetter(ZoningBounds::pos1),
                    BlockPos.CODEC.optionalFieldOf("pos2").forGetter(ZoningBounds::pos2)
            ).apply(instance, ZoningBounds::new)
    );

    public static final StreamCodec<ByteBuf, ZoningBounds> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.optional(BlockPos.STREAM_CODEC), ZoningBounds::pos1,
            ByteBufCodecs.optional(BlockPos.STREAM_CODEC), ZoningBounds::pos2,
            ZoningBounds::new
    );

    public boolean isComplete() {
        return pos1.isPresent() && pos2.isPresent();
    }

    public ZoningBounds withPos1(BlockPos p1) {
        return new ZoningBounds(Optional.of(p1), this.pos2);
    }

    public ZoningBounds withPos2(BlockPos p2) {
        return new ZoningBounds(this.pos1, Optional.of(p2));
    }
}

