package com.mrzero784.chefandserve.common.item;

import com.mrzero784.chefandserve.ChefAndServe;
import com.mrzero784.chefandserve.common.block.ModBlocks;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(ChefAndServe.MOD_ID);

    public static final DeferredItem<ShopWandItem> SHOP_WAND =
            ITEMS.registerItem("shop_wand", ShopWandItem::new, new Item.Properties().rarity(Rarity.RARE));

    public static final DeferredItem<ShopBellItem> SHOP_BELL =
            ITEMS.registerItem("shop_bell", props -> new ShopBellItem(ModBlocks.SHOP_BELL.get(), props), new Item.Properties());

    public static final DeferredItem<RestaurantMenuItem> MENU =
            ITEMS.registerItem("menu", RestaurantMenuItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}

