package com.mrzero784.chefandserve.common.item;

import com.mrzero784.chefandserve.ChefAndServe;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ChefAndServe.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB =
            CREATIVE_MODE_TABS.register("chefandserve_tab", () ->
                    CreativeModeTab.builder()
                            .title(Component.translatable("itemGroup.chefandserve"))
                            .icon(() -> new ItemStack(ModItems.SHOP_BELL.get()))
                            .displayItems((parameters, output) -> {
                                output.accept(ModItems.SHOP_WAND.get());
                                output.accept(ModItems.SHOP_BELL.get());
                                output.accept(ModItems.MENU.get());
                            })
                            .build()
            );

    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TABS.register(eventBus);
    }
}

