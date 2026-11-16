package com.mrzero784.chefandserve.client.gui;

import com.mrzero784.chefandserve.ChefAndServe;
import com.mrzero784.chefandserve.common.menu.ChefProficiencyMenu;
import com.mrzero784.chefandserve.common.proficiency.CookingCategory;
import com.mrzero784.chefandserve.common.proficiency.PlayerCookingProficiency;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Chef proficiency screen. Static artwork comes from {@code textures/gui/chef_proficiency.png};
 * hover cards and XP fill are cut from the atlas area below the window.
 */
public class ChefProficiencyScreen extends AbstractContainerScreen<ChefProficiencyMenu> {

    private static final ResourceLocation c_Texture =
            ResourceLocation.fromNamespaceAndPath(ChefAndServe.MOD_ID, "textures/gui/chef_proficiency.png");

    // Layout
    private static final int c_RowStartY = 24;
    private static final int c_RowSpacing = 32;
    private static final int c_CardX = 8;
    private static final int c_CardW = 216;
    private static final int c_CardH = 30;
    private static final int c_BarX = 34;
    private static final int c_BarOffsetY = 17;
    private static final int c_BarW = 186;
    private static final int c_BarH = 8;
    private static final int c_SigSlotX = 96;
    private static final int c_SigSlotY = 160;
    private static final int c_SigSlotSpacing = 22;

    // Atlas
    private static final int c_HoverCardV = 216;
    private static final int c_XpFillV = 246;
    private static final int c_XpFillW = 184;
    private static final int c_XpFillH = 6;

    // Text
    private static final float c_SmallScale = 0.75f;
    private static final int c_ColorTitle = 0xFF404040;
    private static final int c_ColorCategory = 0xFF202020;

    public ChefProficiencyScreen(ChefProficiencyMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 232;
        this.imageHeight = 216;
    }

    @Override
    protected void init() {
        super.init();
        this.titleLabelX = 10;
        this.titleLabelY = 8;

        this.addRenderableWidget(Button.builder(
                CommonComponents.GUI_DONE,
                b -> onClose()
        ).bounds(this.leftPos + (this.imageWidth - 90) / 2, this.topPos + this.imageHeight - 24, 90, 20).build());
    }

    private static int rowY(int index) {
        return c_RowStartY + index * c_RowSpacing;
    }

    private boolean isCardHovered(int mouseX, int mouseY, int index) {
        int x = this.leftPos + c_CardX;
        int y = this.topPos + rowY(index);
        return mouseX >= x && mouseX < x + c_CardW && mouseY >= y && mouseY < y + c_CardH;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);

        // Category tooltips
        CookingCategory[] categories = CookingCategory.values();
        for (int i = 0; i < categories.length; i++) {
            if (!isCardHovered(mouseX, mouseY, i)) continue;

            CookingCategory cat = categories[i];
            int lv = this.menu.getLevel(cat);
            int xp = this.menu.getXp(cat);

            List<Component> tooltip = new ArrayList<>();
            tooltip.add(Component.literal(cat.getDisplayName() + " (Lv. " + lv + "/10)").withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.literal("XP: " + xp).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.empty());
            tooltip.add(Component.translatable("gui.chefandserve.star_odds").withStyle(ChatFormatting.YELLOW));
            tooltip.add(Component.literal("  " + PlayerCookingProficiency.getStarOddsDescription(lv)).withStyle(ChatFormatting.WHITE));
            tooltip.add(Component.empty());
            tooltip.add(lv >= 7
                    ? Component.translatable("gui.chefandserve.perk_unlocked").withStyle(ChatFormatting.GREEN)
                    : Component.translatable("gui.chefandserve.perk_locked").withStyle(ChatFormatting.DARK_GRAY));

            guiGraphics.renderTooltip(this.font, tooltip, Optional.empty(), mouseX, mouseY);
        }

        // Signature dish tooltips
        List<ChefProficiencyMenu.DishRecord> topDishes = this.menu.getTopDishes();
        for (int i = 0; i < topDishes.size(); i++) {
            int slotX = this.leftPos + c_SigSlotX + (i * c_SigSlotSpacing);
            int slotY = this.topPos + c_SigSlotY;
            if (mouseX >= slotX && mouseX < slotX + 18 && mouseY >= slotY && mouseY < slotY + 18) {
                ChefProficiencyMenu.DishRecord rec = topDishes.get(i);
                Item item = BuiltInRegistries.ITEM.get(rec.itemId());
                if (item != Items.AIR) {
                    List<Component> dishTip = new ArrayList<>();
                    dishTip.add(new ItemStack(item).getHoverName().copy().withStyle(ChatFormatting.GOLD));
                    dishTip.add(Component.translatable("gui.chefandserve.cooked_times", rec.count()).withStyle(ChatFormatting.AQUA));
                    guiGraphics.renderTooltip(this.font, dishTip, Optional.empty(), mouseX, mouseY);
                }
            }
        }
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        guiGraphics.blit(c_Texture, x, y, 0, 0, this.imageWidth, this.imageHeight);

        CookingCategory[] categories = CookingCategory.values();
        for (int i = 0; i < categories.length; i++) {
            CookingCategory cat = categories[i];
            int ry = rowY(i);

            if (isCardHovered(mouseX, mouseY, i)) {
                // Hover card, then restore the icon slot and bar frame on top of it
                guiGraphics.blit(c_Texture, x + c_CardX, y + ry, 0, c_HoverCardV, c_CardW, c_CardH);
                guiGraphics.blit(c_Texture, x + 12, y + ry + 6, 12, ry + 6, 18, 18);
                guiGraphics.blit(c_Texture, x + c_BarX, y + ry + c_BarOffsetY, c_BarX, ry + c_BarOffsetY, c_BarW, c_BarH);
            }

            int fillW = Math.round(c_XpFillW * getProgress(cat));
            if (fillW > 0) {
                guiGraphics.blit(c_Texture, x + c_BarX + 1, y + ry + c_BarOffsetY + 1, 0, c_XpFillV, fillW, c_XpFillH);
            }
        }
    }

    private float getProgress(CookingCategory cat) {
        int lv = this.menu.getLevel(cat);
        if (lv >= 10) return 1.0f;
        int xp = this.menu.getXp(cat);
        int startXp = PlayerCookingProficiency.getThresholdForLevel(lv);
        int nextXp = PlayerCookingProficiency.getThresholdForLevel(lv + 1);
        return Mth.clamp((float) (xp - startXp) / Math.max(1, nextXp - startXp), 0.0f, 1.0f);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        // Header: title (left) + total cooked (right), never overlapping
        String totalStr = "Cooked: " + this.menu.getTotalDishesCooked();
        int totalW = this.font.width(totalStr);
        guiGraphics.drawString(this.font, totalStr, this.imageWidth - 12 - totalW, 8, 0xFF2E7D32, false);

        String titleStr = Component.translatable("gui.chefandserve.proficiency_title").getString();
        guiGraphics.drawString(this.font, clip(titleStr, this.imageWidth - 30 - totalW), 10, 8, c_ColorTitle, false);

        CookingCategory[] categories = CookingCategory.values();
        for (int i = 0; i < categories.length; i++) {
            CookingCategory cat = categories[i];
            int ry = rowY(i);

            Item iconItem = switch (cat) {
                case ROASTING_SMOKING -> Items.COOKED_BEEF;
                case STEWING_BOILING -> Items.MUSHROOM_STEW;
                case BAKING_PASTRY -> Items.BREAD;
                case GOLDEN_ALCHEMY -> Items.GOLDEN_APPLE;
            };
            guiGraphics.renderItem(new ItemStack(iconItem), 13, ry + 7);

            int lv = this.menu.getLevel(cat);
            int xp = this.menu.getXp(cat);

            // Level (right) first so the name can be clipped to the remaining width
            String lvText = (lv >= 10) ? "Lv. MAX" : ("Lv. " + lv + "/10");
            int lvColor = (lv >= 10) ? 0xFF996600 : (lv >= 7 ? 0xFF006699 : 0xFF404040);
            int lvW = this.font.width(lvText);
            int lvX = this.imageWidth - 14 - lvW;
            guiGraphics.drawString(this.font, lvText, lvX, ry + 5, lvColor, false);

            guiGraphics.drawString(this.font, clip(cat.getDisplayName(), lvX - 35 - 4), 35, ry + 5, c_ColorCategory, false);

            // XP text, scaled down to fit inside the 8px bar
            String xpText = (lv >= 10)
                    ? xp + " XP"
                    : xp + " / " + PlayerCookingProficiency.getThresholdForLevel(lv + 1) + " XP";
            float xpW = this.font.width(xpText) * c_SmallScale;
            float xpX = c_BarX + (c_BarW - xpW) / 2.0f;
            float xpY = ry + c_BarOffsetY + (c_BarH - this.font.lineHeight * c_SmallScale) / 2.0f + 0.5f;
            drawScaled(guiGraphics, xpText, xpX, xpY, 0xFFFFFFFF, c_SmallScale, true);
        }

        // Signature dishes
        guiGraphics.drawString(this.font, clip(Component.translatable("gui.chefandserve.signature_dishes").getString(), c_SigSlotX - 14),
                10, c_SigSlotY + 5, c_ColorTitle, false);

        List<ChefProficiencyMenu.DishRecord> topDishes = this.menu.getTopDishes();
        if (topDishes.isEmpty()) {
            String hint = Component.translatable("gui.chefandserve.no_dishes_yet").getString();
            drawScaled(guiGraphics, clipScaled(hint, this.imageWidth - c_SigSlotX - 10, c_SmallScale),
                    c_SigSlotX, c_SigSlotY + 21, 0xFF666666, c_SmallScale, false);
        } else {
            for (int i = 0; i < topDishes.size(); i++) {
                ChefProficiencyMenu.DishRecord rec = topDishes.get(i);
                Item item = BuiltInRegistries.ITEM.get(rec.itemId());
                if (item == Items.AIR) continue;
                int slotX = c_SigSlotX + 1 + (i * c_SigSlotSpacing);
                int slotY = c_SigSlotY + 1;
                ItemStack stack = new ItemStack(item);
                guiGraphics.renderItem(stack, slotX, slotY);
                guiGraphics.renderItemDecorations(this.font, stack, slotX, slotY, String.valueOf(rec.count()));
            }
        }
    }

    private void drawScaled(GuiGraphics guiGraphics, String text, float x, float y, int color, float scale, boolean shadow) {
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(x, y, 0.0f);
        guiGraphics.pose().scale(scale, scale, 1.0f);
        guiGraphics.drawString(this.font, text, 0, 0, color, shadow);
        guiGraphics.pose().popPose();
    }

    private String clip(String text, int maxWidth) {
        if (text == null) return "";
        if (this.font.width(text) <= maxWidth) return text;
        String ellipsis = "...";
        return this.font.plainSubstrByWidth(text, Math.max(10, maxWidth - this.font.width(ellipsis))) + ellipsis;
    }

    private String clipScaled(String text, int maxWidth, float scale) {
        return clip(text, (int) (maxWidth / scale));
    }
}
