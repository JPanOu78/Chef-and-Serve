package com.mrzero784.chefandserve.common.attachment;

import com.mrzero784.chefandserve.ChefAndServe;
import com.mrzero784.chefandserve.common.proficiency.PlayerCookingProficiency;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ChefAndServe.MOD_ID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<PlayerCookingProficiency>> COOKING_PROFICIENCY =
            ATTACHMENT_TYPES.register("cooking_proficiency", () ->
                    AttachmentType.builder(PlayerCookingProficiency::new)
                            .serialize(PlayerCookingProficiency.CODEC)
                            .copyOnDeath()
                            .build()
            );

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CustomerOrderData>> CUSTOMER_ORDER =
            ATTACHMENT_TYPES.register("customer_order", () ->
                    AttachmentType.builder(CustomerOrderData::new)
                            .serialize(CustomerOrderData.CODEC)
                            .build()
            );

    public static void register(IEventBus eventBus) {
        ATTACHMENT_TYPES.register(eventBus);
    }
}
