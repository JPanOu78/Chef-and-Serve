package com.mrzero784.chefandserve.common.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public record RestaurantMenuData(
        Optional<BlockPos> bellPos,
        String restaurantName,
        List<ResourceLocation> dishIds
) {
    public static final RestaurantMenuData EMPTY = new RestaurantMenuData(Optional.empty(), "", List.of());

    public static final Codec<RestaurantMenuData> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    BlockPos.CODEC.optionalFieldOf("bell_pos").forGetter(RestaurantMenuData::bellPos),
                    Codec.STRING.optionalFieldOf("restaurant_name", "").forGetter(RestaurantMenuData::restaurantName),
                    ResourceLocation.CODEC.listOf().optionalFieldOf("dish_ids", List.of()).forGetter(RestaurantMenuData::dishIds)
            ).apply(instance, RestaurantMenuData::new)
    );

    public static final StreamCodec<ByteBuf, RestaurantMenuData> STREAM_CODEC = StreamCodec.of(
            (buf, val) -> {
                ByteBufCodecs.optional(BlockPos.STREAM_CODEC).encode(buf, val.bellPos());
                ByteBufCodecs.STRING_UTF8.encode(buf, val.restaurantName());
                ByteBufCodecs.VAR_INT.encode(buf, val.dishIds().size());
                for (ResourceLocation id : val.dishIds()) {
                    ResourceLocation.STREAM_CODEC.encode(buf, id);
                }
            },
            buf -> {
                Optional<BlockPos> bPos = ByteBufCodecs.optional(BlockPos.STREAM_CODEC).decode(buf);
                String name = ByteBufCodecs.STRING_UTF8.decode(buf);
                int count = ByteBufCodecs.VAR_INT.decode(buf);
                List<ResourceLocation> dishes = new ArrayList<>(count);
                for (int i = 0; i < count; i++) {
                    dishes.add(ResourceLocation.STREAM_CODEC.decode(buf));
                }
                return new RestaurantMenuData(bPos, name, dishes);
            }
    );
}

