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

public record RestaurantData(
        String name,
        int popularity,
        int tier,
        int totalServed,
        int happyCustomers,
        int angryCustomers,
        Optional<BlockPos> pos1,
        Optional<BlockPos> pos2,
        List<ResourceLocation> menuDishes
) {
    public static final RestaurantData DEFAULT = new RestaurantData(
            "Chef and Serve",
            25,
            1,
            0,
            0,
            0,
            Optional.empty(),
            Optional.empty(),
            List.of()
    );

    public static final Codec<RestaurantData> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.STRING.optionalFieldOf("name", "Chef and Serve").forGetter(RestaurantData::name),
                    Codec.INT.optionalFieldOf("popularity", 25).forGetter(RestaurantData::popularity),
                    Codec.INT.optionalFieldOf("tier", 1).forGetter(RestaurantData::tier),
                    Codec.INT.optionalFieldOf("total_served", 0).forGetter(RestaurantData::totalServed),
                    Codec.INT.optionalFieldOf("happy_customers", 0).forGetter(RestaurantData::happyCustomers),
                    Codec.INT.optionalFieldOf("angry_customers", 0).forGetter(RestaurantData::angryCustomers),
                    BlockPos.CODEC.optionalFieldOf("pos1").forGetter(RestaurantData::pos1),
                    BlockPos.CODEC.optionalFieldOf("pos2").forGetter(RestaurantData::pos2),
                    ResourceLocation.CODEC.listOf().optionalFieldOf("menu_dishes", List.of()).forGetter(RestaurantData::menuDishes)
            ).apply(instance, RestaurantData::new)
    );

    public static final StreamCodec<ByteBuf, RestaurantData> STREAM_CODEC = StreamCodec.of(
            (buf, val) -> {
                ByteBufCodecs.STRING_UTF8.encode(buf, val.name());
                ByteBufCodecs.VAR_INT.encode(buf, val.popularity());
                ByteBufCodecs.VAR_INT.encode(buf, val.tier());
                ByteBufCodecs.VAR_INT.encode(buf, val.totalServed());
                ByteBufCodecs.VAR_INT.encode(buf, val.happyCustomers());
                ByteBufCodecs.VAR_INT.encode(buf, val.angryCustomers());
                ByteBufCodecs.optional(BlockPos.STREAM_CODEC).encode(buf, val.pos1());
                ByteBufCodecs.optional(BlockPos.STREAM_CODEC).encode(buf, val.pos2());
                ByteBufCodecs.VAR_INT.encode(buf, val.menuDishes().size());
                for (ResourceLocation id : val.menuDishes()) {
                    ResourceLocation.STREAM_CODEC.encode(buf, id);
                }
            },
            buf -> {
                String name = ByteBufCodecs.STRING_UTF8.decode(buf);
                int pop = ByteBufCodecs.VAR_INT.decode(buf);
                int tier = ByteBufCodecs.VAR_INT.decode(buf);
                int total = ByteBufCodecs.VAR_INT.decode(buf);
                int happy = ByteBufCodecs.VAR_INT.decode(buf);
                int angry = ByteBufCodecs.VAR_INT.decode(buf);
                Optional<BlockPos> p1 = ByteBufCodecs.optional(BlockPos.STREAM_CODEC).decode(buf);
                Optional<BlockPos> p2 = ByteBufCodecs.optional(BlockPos.STREAM_CODEC).decode(buf);
                int count = ByteBufCodecs.VAR_INT.decode(buf);
                List<ResourceLocation> dishes = new ArrayList<>(count);
                for (int i = 0; i < count; i++) {
                    dishes.add(ResourceLocation.STREAM_CODEC.decode(buf));
                }
                return new RestaurantData(name, pop, tier, total, happy, angry, p1, p2, dishes);
            }
    );
}
