package com.mrzero784.chefandserve.common.event;

import com.mrzero784.chefandserve.ChefAndServe;
import com.mrzero784.chefandserve.common.item.ShopWandItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = ChefAndServe.MOD_ID)
public class WandEvents {

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();

        if (stack.getItem() instanceof ShopWandItem) {
            ShopWandItem.handleLeftClick(player, stack, event.getPos());
            event.setCanceled(true); // Don't break the block
        }
    }
}

