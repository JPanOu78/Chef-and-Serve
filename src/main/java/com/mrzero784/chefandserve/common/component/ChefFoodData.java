package com.mrzero784.chefandserve.common.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Stores the culinary quality (1 to 5 stars) of a cooked dish.
 * Pure starTier data component ensures identical dishes of the same tier stack together up to 64.
 */
public record ChefFoodData(int starTier) {

    public static final int MIN_STARS = 1;
    public static final int MAX_STARS = 5;

    public static final Codec<ChefFoodData> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.INT.fieldOf("star_tier").forGetter(ChefFoodData::starTier)
            ).apply(instance, ChefFoodData::new)
    );

    public static final StreamCodec<ByteBuf, ChefFoodData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ChefFoodData::starTier,
            ChefFoodData::new
    );

    public ChefFoodData(int starTier) {
        this.starTier = Math.clamp(starTier, MIN_STARS, MAX_STARS);
    }
}
