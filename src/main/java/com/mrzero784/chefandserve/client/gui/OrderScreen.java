package com.mrzero784.chefandserve.client.gui;

import com.mrzero784.chefandserve.ChefAndServe;
import com.mrzero784.chefandserve.common.menu.OrderMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Customer order screen. Static artwork comes from {@code textures/gui/order_screen.png};
 * only dynamic parts (secondary dish slots, items, text) are drawn in code.
 */
public class OrderScreen extends AbstractContainerScreen<OrderMenu> {

    private static final ResourceLocation c_Texture =
            ResourceLocation.fromNamespaceAndPath(ChefAndServe.MOD_ID, "textures/gui/order_screen.png");

    // Atlas: single slot sprite stored below the window artwork
    private static final int c_SlotU = 0;
    private static final int c_SlotV = 202;
    private static final int c_SlotSize = 18;

    // Text colours (vanilla container style, no bold)
    private static final int c_ColorTitle = 0xFF404040;
    private static final int c_ColorPrimaryLabel = 0xFF7A5200;
    private static final int c_ColorSecondaryLabel = 0xFF1E5A66;
    private static final int c_ColorDishName = 0xFF202020;
    private static final int c_ColorHint = 0xFF555555;

    private Button m_ServeButton;

    public OrderScreen(OrderMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 210;
        this.imageHeight = 202;
    }

    @Override
    protected void init() {
        super.init();
        this.titleLabelX = 10;
        this.titleLabelY = 6;
        this.inventoryLabelX = 25;
        this.inventoryLabelY = 108;

        int btnX = this.leftPos + this.imageWidth - 81;
        int btnY = this.topPos + 67;
        this.m_ServeButton = Button.builder(Component.translatable("gui.chefandserve.serve_button"), btn -> {
            if (this.minecraft != null && this.minecraft.gameMode != null) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 0);
            }
        }).bounds(btnX, btnY, 52, 18).build();
        this.addRenderableWidget(this.m_ServeButton);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateServeButton();
    }

    private void updateServeButton() {
        if (this.m_ServeButton != null && this.minecraft != null && this.minecraft.player != null) {
            this.m_ServeButton.active = this.menu.playerHasAnyFood(this.minecraft.player);
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        updateServeButton();
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);

        int startX = this.leftPos;
        int startY = this.topPos;

        // Primary dish tooltip
        Item primary = this.menu.getPrimaryDish();
        if (primary != Items.AIR && isInside(mouseX, mouseY, startX + 16, startY + 30, 16, 16)) {
            guiGraphics.renderTooltip(this.font, new ItemStack(primary), mouseX, mouseY);
        }

        // Secondary dish tooltips
        List<Item> secondary = this.menu.getSecondaryDishes();
        for (int i = 0; i < secondary.size(); i++) {
            if (isInside(mouseX, mouseY, startX + 16 + (i * 24), startY + 68, 16, 16)) {
                guiGraphics.renderTooltip(this.font, new ItemStack(secondary.get(i)), mouseX, mouseY);
            }
        }
    }

    private static boolean isInside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        // Whole window artwork (frame, order panel, golden favourite slot, inventory slots)
        guiGraphics.blit(c_Texture, x, y, 0, 0, this.imageWidth, this.imageHeight);

        // Secondary dish slots: one per ordered dish (at least one)
        int count = Math.max(1, this.menu.getSecondaryDishes().size());
        for (int i = 0; i < count; i++) {
            guiGraphics.blit(c_Texture, x + 15 + (i * 24), y + 67, c_SlotU, c_SlotV, c_SlotSize, c_SlotSize);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        int textMaxW = this.imageWidth - 28;

        // Customer Tier Stars (1★ - 5★)
        int tier = Math.clamp(this.menu.getCustomerTier(), 1, 5);
        String filledStars = "★".repeat(tier);
        String emptyStars = "☆".repeat(5 - tier);
        int starsTotalW = this.font.width(filledStars + emptyStars);
        int starX = this.imageWidth - 14 - starsTotalW;
        guiGraphics.drawString(this.font, filledStars, starX, this.titleLabelY, 0xFFFFAA00, false);
        guiGraphics.drawString(this.font, emptyStars, starX + this.font.width(filledStars), this.titleLabelY, 0xFF777777, false);

        // Customer name
        int nameMaxW = Math.max(20, starX - this.titleLabelX - 6);
        guiGraphics.drawString(this.font, clip(this.menu.getCustomerTitle(), nameMaxW),
                this.titleLabelX, this.titleLabelY, c_ColorTitle, false);

        // Favourite dish
        if (this.menu.isOffMenu()) {
            Component offMenuLabel = Component.translatable("gui.chefandserve.off_menu_order");
            guiGraphics.drawString(this.font, clip(offMenuLabel.getString(), textMaxW),
                    14, 19, 0xFF7A22AA, false);
        } else {
            guiGraphics.drawString(this.font, clip(Component.translatable("gui.chefandserve.primary_order").getString(), textMaxW),
                    14, 19, c_ColorPrimaryLabel, false);
        }

        Item primary = this.menu.getPrimaryDish();
        if (primary != Items.AIR) {
            ItemStack primaryStack = new ItemStack(primary);
            guiGraphics.renderItem(primaryStack, 16, 30);
            String dishNameText = primaryStack.getHoverName().getString();
            if (this.menu.isOffMenu()) {
                dishNameText += " (Tier +1 Loot!)";
            }
            guiGraphics.drawString(this.font, clip(dishNameText, this.imageWidth - 52),
                    38, 34, this.menu.isOffMenu() ? 0xFF5A1088 : c_ColorDishName, false);
        }

        // Other dishes (label must not run under the Serve button)
        guiGraphics.drawString(this.font, clip(Component.translatable("gui.chefandserve.secondary_orders").getString(), textMaxW),
                14, 55, c_ColorSecondaryLabel, false);

        List<Item> secondary = this.menu.getSecondaryDishes();
        for (int i = 0; i < secondary.size(); i++) {
            guiGraphics.renderItem(new ItemStack(secondary.get(i)), 16 + (i * 24), 68);
        }

        // Hint
        guiGraphics.drawString(this.font, clip(Component.translatable("gui.chefandserve.serving_instruction").getString(), this.imageWidth - 24),
                12, 95, c_ColorHint, false);

        // Inventory label
        guiGraphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, c_ColorTitle, false);
    }

    private String clip(String text, int maxWidth) {
        if (text == null) return "";
        if (this.font.width(text) <= maxWidth) return text;
        String ellipsis = "...";
        return this.font.plainSubstrByWidth(text, Math.max(10, maxWidth - this.font.width(ellipsis))) + ellipsis;
    }
}
