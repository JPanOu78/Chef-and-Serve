package com.mrzero784.chefandserve.client.event;

import com.mrzero784.chefandserve.ChefAndServe;
import com.mrzero784.chefandserve.common.component.ChefFoodData;
import com.mrzero784.chefandserve.common.component.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.List;

@EventBusSubscriber(modid = ChefAndServe.MOD_ID, value = Dist.CLIENT)
public class ClientTooltipEvents {

    public static final ChatFormatting[] STAR_TIER_COLORS = {
            ChatFormatting.WHITE,        // 1★: ขาว (Common)
            ChatFormatting.GREEN,        // 2★: เขียว (Uncommon)
            ChatFormatting.AQUA,         // 3★: ฟ้า (Rare)
            ChatFormatting.YELLOW,       // 4★: เหลือง (ระดับสีเหลือง เริ่มต้นที่ 4★)
            ChatFormatting.RED           // 5★: แดง (Masterpiece - Bold)
    };

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!stack.has(ModDataComponents.CHEF_FOOD)) return;

        ChefFoodData data = stack.get(ModDataComponents.CHEF_FOOD);
        if (data == null) return;

        List<Component> tooltips = event.getToolTip();
        if (tooltips == null || tooltips.isEmpty()) return;

        int stars = Math.clamp(data.starTier(), 1, 5);
        ChatFormatting starColor = STAR_TIER_COLORS[stars - 1];
        boolean isMasterpiece = (stars == 5);

        // 1. Title Line (Line 0): Food text keeps its original/default color, ONLY the stars change color!
        Component originalName = tooltips.get(0);
        String nameStr = originalName.getString();
        if (!nameStr.contains("★")) {
            MutableComponent starsSuffix = Component.literal(" ");
            for (int i = 0; i < stars; i++) {
                starsSuffix.append(Component.literal("★").withStyle(starColor, isMasterpiece ? ChatFormatting.BOLD : ChatFormatting.RESET));
            }
            tooltips.set(0, originalName.copy().append(starsSuffix));
        }

        // 2. Star Rating Line: Active stars use the tier's starColor, inactive stars use DARK_GRAY
        MutableComponent starComp = Component.empty();
        for (int i = 1; i <= 5; i++) {
            if (i <= stars) {
                starComp.append(Component.literal("★").withStyle(starColor, isMasterpiece ? ChatFormatting.BOLD : ChatFormatting.RESET));
            } else {
                starComp.append(Component.literal("☆").withStyle(ChatFormatting.DARK_GRAY));
            }
        }

        MutableComponent tierLabel = Component.literal(" (" + stars + "★)").withStyle(starColor, isMasterpiece ? ChatFormatting.BOLD : ChatFormatting.RESET);

        // Quality label text stays neutral GRAY, ONLY the stars change color
        MutableComponent qualityLine = Component.translatable("tooltip.chefandserve.quality", starComp)
                .withStyle(ChatFormatting.GRAY)
                .append(tierLabel);

        // Insert at index 1 (directly below the food name)
        if (tooltips.size() > 1) {
            tooltips.add(1, qualityLine);
        } else {
            tooltips.add(qualityLine);
        }
    }
}
