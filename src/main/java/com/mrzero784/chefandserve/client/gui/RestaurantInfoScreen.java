package com.mrzero784.chefandserve.client.gui;

import com.mrzero784.chefandserve.ChefAndServe;
import com.mrzero784.chefandserve.common.config.ChefServerConfig;
import com.mrzero784.chefandserve.common.menu.RestaurantInfoMenu;
import com.mrzero784.chefandserve.common.network.ServerboundUpdateRestaurantNamePacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

public class RestaurantInfoScreen extends AbstractContainerScreen<RestaurantInfoMenu> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(ChefAndServe.MOD_ID, "textures/gui/restaurant_info.png");

    private EditBox m_NameEditBox;
    private Button m_SaveNameButton;
    private Button m_ToggleShopButton;
    private Button m_UpgradeTierButton;

    public RestaurantInfoScreen(RestaurantInfoMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 220;
        this.imageHeight = 190;
    }

    @Override
    protected void init() {
        super.init();

        int x = this.leftPos;
        int y = this.topPos;

        // Restaurant Name text input field
        this.m_NameEditBox = new EditBox(this.font, x + 12, y + 20, 142, 16, Component.translatable("gui.chefandserve.restaurant_name_input"));
        this.m_NameEditBox.setMaxLength(32);
        this.m_NameEditBox.setValue(this.menu.getRestaurantName());
        this.addRenderableWidget(this.m_NameEditBox);

        // Save Name button
        this.m_SaveNameButton = Button.builder(Component.translatable("gui.chefandserve.save_name_button"), btn -> {
            String name = this.m_NameEditBox.getValue();
            if (name != null && !name.trim().isEmpty()) {
                this.menu.setRestaurantName(name.trim());
                PacketDistributor.sendToServer(new ServerboundUpdateRestaurantNamePacket(this.menu.getBellPos(), name.trim()));
            }
            this.onClose();
        }).bounds(x + 158, y + 19, 50, 18).build();
        this.addRenderableWidget(this.m_SaveNameButton);

        // Toggle Open / Closed button
        updateToggleShopButton();

        // Upgrade Tier button
        updateUpgradeTierButton();
    }

    private void updateToggleShopButton() {
        if (this.m_ToggleShopButton != null) {
            this.removeWidget(this.m_ToggleShopButton);
        }
        int x = this.leftPos;
        int y = this.topPos;
        Component label = this.menu.isOpen()
                ? Component.translatable("gui.chefandserve.close_shop_button").withStyle(ChatFormatting.RED)
                : Component.translatable("gui.chefandserve.open_shop_button").withStyle(ChatFormatting.DARK_GREEN);

        this.m_ToggleShopButton = Button.builder(label, btn -> {
            if (!this.menu.isOpen() && !this.menu.canOpenShop()) {
                if (this.minecraft != null && this.minecraft.gameMode != null) {
                    this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 0);
                }
                return;
            }
            boolean nextState = !this.menu.isOpen();
            this.menu.setOpen(nextState);
            updateToggleShopButton();
            if (this.minecraft != null && this.minecraft.gameMode != null) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 0);
            }
        }).bounds(x + 10, y + 158, 98, 20).build();
        this.addRenderableWidget(this.m_ToggleShopButton);
    }

    private void updateUpgradeTierButton() {
        if (this.m_UpgradeTierButton != null) {
            this.removeWidget(this.m_UpgradeTierButton);
        }
        int x = this.leftPos;
        int y = this.topPos;

        boolean canUpgrade = this.menu.canUpgradeTier();

        Component label = (this.menu.getRestaurantTier() >= 5)
                ? Component.translatable("gui.chefandserve.max_tier_button")
                : Component.translatable("gui.chefandserve.upgrade_tier_button");

        this.m_UpgradeTierButton = Button.builder(label, btn -> {
            if (this.minecraft != null && this.minecraft.gameMode != null) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 1);
            }
            this.onClose();
        }).bounds(x + 112, y + 158, 98, 20).build();
        this.m_UpgradeTierButton.active = canUpgrade;
        this.addRenderableWidget(this.m_UpgradeTierButton);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.m_NameEditBox != null && this.m_NameEditBox.isFocused()) {
            if (keyCode == 256) { // ESC key
                this.m_NameEditBox.setFocused(false);
                return true;
            }
            if (keyCode == 257 || keyCode == 335) { // ENTER or NUMPAD_ENTER
                String name = this.m_NameEditBox.getValue();
                if (name != null && !name.trim().isEmpty()) {
                    this.menu.setRestaurantName(name.trim());
                    PacketDistributor.sendToServer(new ServerboundUpdateRestaurantNamePacket(this.menu.getBellPos(), name.trim()));
                }
                this.onClose();
                return true;
            }
            if (this.minecraft != null && this.minecraft.options.keyInventory.matches(keyCode, scanCode)) {
                return true; // Consume inventory key so typing 'E' doesn't close the UI
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (this.m_UpgradeTierButton != null) {
            this.m_UpgradeTierButton.active = this.menu.canUpgradeTier();
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        // Background texture
        guiGraphics.blit(TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight);

        // Popularity progress bar (-100 to +100, origin at center x + 110)
        int pop = Math.clamp(this.menu.getPopularity(), -100, 100);
        int barX = x + 19;
        int barY = y + 119;
        int midX = barX + 91;

        if (pop > 0) {
            // Positive (0 to +100): Green/Yellow/Orange bar grows to the right
            int fillW = (int) Math.round((pop / 100.0) * 91.0);
            if (fillW > 0) {
                int spriteV = (pop >= 60) ? 200 : (pop >= 30 ? 210 : 220);
                guiGraphics.blit(TEXTURE, midX, barY, 0, spriteV, fillW, 8);
            }
        } else if (pop < 0) {
            // Negative (-100 to 0): Red shaded bar grows to the left
            int fillW = (int) Math.round((Math.abs(pop) / 100.0) * 91.0);
            if (fillW > 0) {
                int startX = midX - fillW;
                guiGraphics.fill(startX, barY, midX, barY + 1, 0xFFFF7777);
                guiGraphics.fill(startX, barY + 1, midX, barY + 7, 0xFFDD2222);
                guiGraphics.fill(startX, barY + 7, midX, barY + 8, 0xFFAA0000);
            }
        }

        // Neutral center divider mark (1px wide at midX)
        guiGraphics.fill(midX, barY, midX + 1, barY + 8, 0xFF444444);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        // Window Title & Status
        String titleStr = Component.translatable("gui.chefandserve.restaurant_info_title").getString();
        guiGraphics.drawString(this.font, titleStr, 12, 8, 0x404040, false);

        String statusStr = this.menu.isOpen()
                ? "[" + Component.translatable("gui.chefandserve.status_open").getString() + "]"
                : "[" + Component.translatable("gui.chefandserve.status_closed").getString() + "]";
        int statusColor = this.menu.isOpen() ? 0x228B22 : 0xAA2222;
        int statusW = this.font.width(statusStr);
        guiGraphics.drawString(this.font, statusStr, this.imageWidth - statusW - 12, 8, statusColor, false);

        // Panel 1: Tier & Upgrade Requirements (y = 44..91 inside Box 1)
        int tier = this.menu.getRestaurantTier();
        String tierName = getTierTitle(tier);
        drawScaledString(guiGraphics, tierName, 14, 45, 0x2A1A05, 0.85f);

        if (tier < 5) {
            int nextTier = tier + 1;
            int reqSeats = this.menu.getReqSeats();
            int reqMenu = this.menu.getReqMenuDishesNext();
            int curSeats = this.menu.getSeatCount();
            int curMenu = this.menu.getMenuDishCount();
            int curServed = this.menu.getTotalServed();
            int reqServed = this.menu.getReqTotalServed();
            int curSat = this.menu.getSatisfactionRate();
            int reqSat = this.menu.getReqSatisfaction();
            int curStar = this.menu.getCurStarDishes();
            int reqStar = this.menu.getReqStarDishes();

            boolean seatMet = curSeats >= reqSeats;
            boolean servedMet = curServed >= reqServed;
            boolean satMet = curSat >= reqSat;
            boolean menuDishesMet = curMenu >= reqMenu;
            boolean starDishesMet = curStar >= reqStar;
            if (nextTier == 5) {
                starDishesMet = starDishesMet && (this.menu.getCurStar4Dishes() >= this.menu.getReqStar4Dishes());
            }
            boolean costMet = this.menu.canAffordUpgrade();

            MutableComponent line1 = Component.literal("- ")
                    .append(Component.literal("Dining Seats: " + curSeats + "/" + reqSeats + " " + (seatMet ? "[✓]" : "[x]"))
                            .withStyle(seatMet ? ChatFormatting.DARK_GREEN : ChatFormatting.DARK_RED));

            MutableComponent line2 = Component.literal("- ")
                    .append(Component.literal("Served: " + curServed + "/" + reqServed + " " + (servedMet ? "[✓]" : "[x]"))
                            .withStyle(servedMet ? ChatFormatting.DARK_GREEN : ChatFormatting.DARK_RED))
                    .append(Component.literal(" | ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(Component.literal("Happy: " + curSat + "%/" + reqSat + "% " + (satMet ? "[✓]" : "[x]"))
                            .withStyle(satMet ? ChatFormatting.DARK_GREEN : ChatFormatting.DARK_RED));

            MutableComponent line3 = Component.literal("- ")
                    .append(Component.literal("Menu: " + curMenu + "/" + reqMenu + " " + (menuDishesMet ? "[✓]" : "[x]"))
                            .withStyle(menuDishesMet ? ChatFormatting.DARK_GREEN : ChatFormatting.DARK_RED))
                    .append(Component.literal(" "));

            if (nextTier == 5) {
                int cur5 = curStar;
                int req5 = reqStar;
                int cur4 = this.menu.getCurStar4Dishes();
                int req4 = this.menu.getReqStar4Dishes();
                boolean s5Met = cur5 >= req5;
                boolean s4Met = cur4 >= req4;
                line3.append(Component.literal("(5★: " + cur5 + "/" + req5 + " " + (s5Met ? "[✓]" : "[x]") +
                        ", 4★+: " + cur4 + "/" + req4 + " " + (s4Met ? "[✓]" : "[x]") + ")")
                        .withStyle(starDishesMet ? ChatFormatting.DARK_GREEN : ChatFormatting.DARK_RED));
            } else {
                line3.append(Component.literal("(" + nextTier + "★+: " + curStar + "/" + reqStar + " " + (starDishesMet ? "[✓]" : "[x]") + ")")
                        .withStyle(starDishesMet ? ChatFormatting.DARK_GREEN : ChatFormatting.DARK_RED));
            }

            boolean isCreative = this.menu.getPlayerInventory() != null
                    && this.menu.getPlayerInventory().player != null
                    && this.menu.getPlayerInventory().player.isCreative();
            String costDesc = getUpgradeCostDescription(nextTier, isCreative);
            MutableComponent line4 = Component.literal("- Cost: ")
                    .append(Component.literal(costDesc + " " + (costMet ? "[✓]" : "[x]"))
                            .withStyle(costMet ? ChatFormatting.DARK_GREEN : ChatFormatting.DARK_RED));

            float reqScale = 0.80f;
            drawScaledComponent(guiGraphics, line1, 14, 54, 0x333333, reqScale);
            drawScaledComponent(guiGraphics, line2, 14, 63, 0x333333, reqScale);
            drawScaledComponent(guiGraphics, line3, 14, 72, 0x333333, reqScale);
            drawScaledComponent(guiGraphics, line4, 14, 81, 0x333333, reqScale);
        } else {
            String maxTier = Component.translatable("gui.chefandserve.max_tier_desc").getString();
            drawScaledString(guiGraphics, maxTier, 14, 62, 0x8B6508, 0.90f);
        }

        // Panel 2: Popularity & Service Records (y = 96..144)
        int pop = Math.clamp(this.menu.getPopularity(), -100, 100);
        int speedMod = (int) Math.round((pop / 100.0) * ChefServerConfig.POPULARITY_SPEED_MODIFIER_MAX.get() * 100.0);
        String speedStr = (speedMod > 0 ? ("+" + speedMod + "%") : (speedMod + "%"));
        String popFormatted = (pop > 0 ? ("+" + pop) : String.valueOf(pop)) + "%";
        String popLabel = Component.translatable("gui.chefandserve.popularity_label", popFormatted).getString();
        String speedBadge = "(" + Component.translatable("gui.chefandserve.spawn_speed", speedStr).getString() + ")";
        guiGraphics.drawString(this.font, popLabel, 14, 96, 0x333333, false);
        int speedW = this.font.width(speedBadge);
        int speedColor = (speedMod > 0 ? 0x1A6B1A : (speedMod < 0 ? 0x8B1A1A : 0x555555));
        guiGraphics.drawString(this.font, speedBadge, 204 - speedW, 96, speedColor, false);

        // Menu impact line (dish count, avg stars, arrival bonus)
        int menuBonus = this.menu.getMenuBonusPct();
        String menuBonusStr = (menuBonus >= 0) ? ("+" + menuBonus + "%") : (menuBonus + "%");
        String menuSummary = Component.translatable("gui.chefandserve.menu_summary",
                this.menu.getMenuDishCount(),
                String.format("%.1f", this.menu.getMenuAvgStars())).getString();
        String menuAttract = "(" + Component.translatable("gui.chefandserve.menu_attraction", menuBonusStr).getString() + ")";
        guiGraphics.drawString(this.font, menuSummary, 14, 108, 0x333333, false);
        int attractW = this.font.width(menuAttract);
        guiGraphics.drawString(this.font, menuAttract, 204 - attractW, 108, (menuBonus >= 0 ? 0x1A6B1A : 0x8B1A1A), false);

        // Stats summary
        String statsLine = Component.translatable("gui.chefandserve.stats_summary",
                this.menu.getTotalServed(), this.menu.getHappyCustomers(), this.menu.getAngryCustomers()).getString();
        guiGraphics.drawString(this.font, statsLine, 14, 134, 0x555555, false);
    }

    private String getTierTitle(int tier) {
        return switch (tier) {
            case 1 -> Component.translatable("gui.chefandserve.tier_1").getString();
            case 2 -> Component.translatable("gui.chefandserve.tier_2").getString();
            case 3 -> Component.translatable("gui.chefandserve.tier_3").getString();
            case 4 -> Component.translatable("gui.chefandserve.tier_4").getString();
            case 5 -> Component.translatable("gui.chefandserve.tier_5").getString();
            default -> "Tier " + tier;
        };
    }

    private String getUpgradeCostDescription(int targetTier, boolean isCreative) {
        if (isCreative) {
            return Component.translatable("gui.chefandserve.cost_free_creative").getString();
        }
        return switch (targetTier) {
            case 2 -> Component.translatable("gui.chefandserve.cost_emeralds", ChefServerConfig.TIER_2_COST_EMERALDS.get()).getString();
            case 3 -> Component.translatable("gui.chefandserve.cost_emeralds", ChefServerConfig.TIER_3_COST_EMERALDS.get()).getString();
            case 4 -> Component.translatable("gui.chefandserve.cost_emerald_blocks", ChefServerConfig.TIER_4_COST_EMERALD_BLOCKS.get()).getString();
            case 5 -> Component.translatable("gui.chefandserve.cost_tier5_materials",
                    ChefServerConfig.TIER_5_COST_EMERALD_BLOCKS.get(),
                    ChefServerConfig.TIER_5_COST_NETHERITE.get()).getString();
            default -> Component.translatable("gui.chefandserve.cost_free").getString();
        };
    }

    private void drawScaledComponent(GuiGraphics guiGraphics, Component component, float x, float y, int defaultColor, float scale) {
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(x, y, 0);
        guiGraphics.pose().scale(scale, scale, 1.0f);
        guiGraphics.drawString(this.font, component, 0, 0, defaultColor, false);
        guiGraphics.pose().popPose();
    }

    private void drawScaledString(GuiGraphics guiGraphics, String text, float x, float y, int defaultColor, float scale) {
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(x, y, 0);
        guiGraphics.pose().scale(scale, scale, 1.0f);
        guiGraphics.drawString(this.font, text, 0, 0, defaultColor, false);
        guiGraphics.pose().popPose();
    }
}

