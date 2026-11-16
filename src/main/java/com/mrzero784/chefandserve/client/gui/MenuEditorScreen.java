package com.mrzero784.chefandserve.client.gui;

import com.mrzero784.chefandserve.ChefAndServe;
import com.mrzero784.chefandserve.common.menu.MenuEditorMenu;
import com.mrzero784.chefandserve.common.network.ServerboundUpdateMenuDishesPacket;
import com.mrzero784.chefandserve.common.proficiency.FoodTierHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

public class MenuEditorScreen extends AbstractContainerScreen<MenuEditorMenu> {

    private final List<ResourceLocation> currentDishIds;
    private final List<Item> allFoods;
    private List<Item> searchResults = new ArrayList<>();

    private EditBox searchEditBox;
    private int searchPage = 0;
    private int menuPage = 0;

    private static final int ITEMS_PER_PAGE = 5;

    private final List<Button> dynamicButtons = new ArrayList<>();
    private Button prevSearchBtn;
    private Button nextSearchBtn;
    private Button prevMenuBtn;
    private Button nextMenuBtn;
    private Button saveButton;

    public MenuEditorScreen(MenuEditorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 300;
        this.imageHeight = 216;
        this.currentDishIds = new ArrayList<>(menu.getDishIds());
        this.allFoods = FoodTierHelper.getAllRegisteredFoods();
    }

    @Override
    protected void init() {
        super.init();

        int x = this.leftPos;
        int y = this.topPos;

        // Search text input box
        this.searchEditBox = new EditBox(this.font, x + 12, y + 22, 132, 16, Component.translatable("gui.chefandserve.search_foods"));
        this.searchEditBox.setHint(Component.translatable("gui.chefandserve.search_hint"));
        this.searchEditBox.setResponder(this::onSearchQueryChanged);
        this.addRenderableWidget(this.searchEditBox);

        // Search Pagination
        this.prevSearchBtn = Button.builder(Component.literal("<"), b -> {
            if (searchPage > 0) {
                searchPage--;
                rebuildItemWidgets();
            }
        }).bounds(x + 12, y + 168, 16, 14).build();
        this.addRenderableWidget(this.prevSearchBtn);

        this.nextSearchBtn = Button.builder(Component.literal(">"), b -> {
            int maxPage = Math.max(0, (searchResults.size() - 1) / ITEMS_PER_PAGE);
            if (searchPage < maxPage) {
                searchPage++;
                rebuildItemWidgets();
            }
        }).bounds(x + 128, y + 168, 16, 14).build();
        this.addRenderableWidget(this.nextSearchBtn);

        // Menu Pagination
        this.prevMenuBtn = Button.builder(Component.literal("<"), b -> {
            if (menuPage > 0) {
                menuPage--;
                rebuildItemWidgets();
            }
        }).bounds(x + 156, y + 168, 16, 14).build();
        this.addRenderableWidget(this.prevMenuBtn);

        this.nextMenuBtn = Button.builder(Component.literal(">"), b -> {
            int maxPage = Math.max(0, (currentDishIds.size() - 1) / ITEMS_PER_PAGE);
            if (menuPage < maxPage) {
                menuPage++;
                rebuildItemWidgets();
            }
        }).bounds(x + 272, y + 168, 16, 14).build();
        this.addRenderableWidget(this.nextMenuBtn);

        // Save Button
        this.saveButton = Button.builder(Component.translatable("gui.chefandserve.save_menu_button"), b -> {
            PacketDistributor.sendToServer(new ServerboundUpdateMenuDishesPacket(this.menu.getHand(), this.currentDishIds));
            if (this.minecraft != null && this.minecraft.player != null) {
                this.minecraft.player.displayClientMessage(
                        Component.translatable("message.chefandserve.menu_saved", currentDishIds.size())
                                .withStyle(ChatFormatting.GREEN),
                        true
                );
            }
            this.onClose();
        }).bounds(x + 196, y + 190, 92, 18).build();
        this.addRenderableWidget(this.saveButton);

        updateSearchFilter("");
    }

    private void onSearchQueryChanged(String query) {
        this.searchPage = 0;
        updateSearchFilter(query);
    }

    private void updateSearchFilter(String query) {
        String cleanQuery = (query == null) ? "" : query.trim().toLowerCase();
        if (cleanQuery.isEmpty()) {
            this.searchResults = new ArrayList<>(this.allFoods);
            rebuildItemWidgets();
            return;
        }

        String[] tokens = cleanQuery.split("\\s+");

        this.searchResults = this.allFoods.stream().filter(item -> {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            String modId = id.getNamespace().toLowerCase();
            String path = id.getPath().toLowerCase();
            String name = item.getDescription().getString().toLowerCase();

            for (String token : tokens) {
                if (token.isEmpty()) continue;

                if (token.startsWith("@")) {
                    // Search by Mod ID / Namespace (e.g. @kaleidoscope, @minecraft)
                    String modFilter = token.substring(1);
                    if (!modId.contains(modFilter)) {
                        return false;
                    }
                } else if (token.startsWith("#")) {
                    // Search by Item Tag (e.g. #tier_1, #c:foods, #meat)
                    String tagFilter = token.substring(1);
                    boolean matchTag = item.builtInRegistryHolder().tags().anyMatch(t -> {
                        String tagStr = t.location().toString().toLowerCase();
                        String tagPath = t.location().getPath().toLowerCase();
                        return tagStr.contains(tagFilter) || tagPath.contains(tagFilter);
                    });
                    if (!matchTag) {
                        return false;
                    }
                } else {
                    // Search by Item Name or Full ID
                    if (!name.contains(token) && !path.contains(token) && !id.toString().toLowerCase().contains(token)) {
                        return false;
                    }
                }
            }
            return true;
        }).toList();

        rebuildItemWidgets();
    }

    private void rebuildItemWidgets() {
        for (Button btn : dynamicButtons) {
            this.removeWidget(btn);
        }
        dynamicButtons.clear();

        int x = this.leftPos;
        int y = this.topPos;

        // Update search pagination buttons
        int maxSearchPage = Math.max(0, (searchResults.size() - 1) / ITEMS_PER_PAGE);
        this.searchPage = Math.clamp(this.searchPage, 0, maxSearchPage);
        this.prevSearchBtn.active = (this.searchPage > 0);
        this.nextSearchBtn.active = (this.searchPage < maxSearchPage);

        // Rebuild Add buttons for visible search items
        int searchStart = searchPage * ITEMS_PER_PAGE;
        int searchEnd = Math.min(searchResults.size(), searchStart + ITEMS_PER_PAGE);
        for (int i = searchStart; i < searchEnd; i++) {
            Item item = searchResults.get(i);
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            int rowIdx = i - searchStart;
            int rowY = y + 42 + (rowIdx * 24);

            boolean alreadyAdded = currentDishIds.contains(id);
            Button addBtn = Button.builder(Component.literal(alreadyAdded ? "✓" : "+"), b -> {
                if (!currentDishIds.contains(id)) {
                    currentDishIds.add(id);
                    rebuildItemWidgets();
                }
            }).bounds(x + 118, rowY + 3, 24, 16).build();
            addBtn.active = !alreadyAdded;
            dynamicButtons.add(addBtn);
            this.addRenderableWidget(addBtn);
        }

        // Update menu pagination buttons
        int maxMenuPage = Math.max(0, (currentDishIds.size() - 1) / ITEMS_PER_PAGE);
        this.menuPage = Math.clamp(this.menuPage, 0, maxMenuPage);
        this.prevMenuBtn.active = (this.menuPage > 0);
        this.nextMenuBtn.active = (this.menuPage < maxMenuPage);

        // Rebuild Remove buttons for visible menu items
        int menuStart = menuPage * ITEMS_PER_PAGE;
        int menuEnd = Math.min(currentDishIds.size(), menuStart + ITEMS_PER_PAGE);
        for (int i = menuStart; i < menuEnd; i++) {
            ResourceLocation id = currentDishIds.get(i);
            int rowIdx = i - menuStart;
            int rowY = y + 42 + (rowIdx * 24);

            Button remBtn = Button.builder(Component.literal("×"), b -> {
                currentDishIds.remove(id);
                rebuildItemWidgets();
            }).bounds(x + 266, rowY + 3, 20, 16).build();
            dynamicButtons.add(remBtn);
            this.addRenderableWidget(remBtn);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.searchEditBox != null && this.searchEditBox.isFocused()) {
            if (keyCode == 256) { // ESC key
                this.searchEditBox.setFocused(false);
                return true;
            }
            if (this.minecraft != null && this.minecraft.options.keyInventory.matches(keyCode, scanCode)) {
                return true; // Prevent inventory key from closing the screen while searching foods
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);

        int x = this.leftPos;
        int y = this.topPos;

        // Search items tooltips
        int searchStart = searchPage * ITEMS_PER_PAGE;
        int searchEnd = Math.min(searchResults.size(), searchStart + ITEMS_PER_PAGE);
        for (int i = searchStart; i < searchEnd; i++) {
            int rowIdx = i - searchStart;
            int rowY = y + 42 + (rowIdx * 24);
            if (mouseX >= x + 14 && mouseX <= x + 30 && mouseY >= rowY + 2 && mouseY <= rowY + 18) {
                guiGraphics.renderTooltip(this.font, new ItemStack(searchResults.get(i)), mouseX, mouseY);
            }
        }

        // Menu items tooltips
        int menuStart = menuPage * ITEMS_PER_PAGE;
        int menuEnd = Math.min(currentDishIds.size(), menuStart + ITEMS_PER_PAGE);
        for (int i = menuStart; i < menuEnd; i++) {
            int rowIdx = i - menuStart;
            int rowY = y + 42 + (rowIdx * 24);
            if (mouseX >= x + 158 && mouseX <= x + 174 && mouseY >= rowY + 2 && mouseY <= rowY + 18) {
                Item item = BuiltInRegistries.ITEM.get(currentDishIds.get(i));
                if (item != Items.AIR) {
                    guiGraphics.renderTooltip(this.font, new ItemStack(item), mouseX, mouseY);
                }
            }
        }
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        // Container Window Frame
        guiGraphics.fill(x, y, x + imageWidth, y + imageHeight, 0xFFC6C6C6);
        guiGraphics.fill(x, y, x + imageWidth, y + 2, 0xFFFFFFFF);
        guiGraphics.fill(x, y, x + 2, y + imageHeight, 0xFFFFFFFF);
        guiGraphics.fill(x, y + imageHeight - 2, x + imageWidth, y + imageHeight, 0xFF555555);
        guiGraphics.fill(x + imageWidth - 2, y, x + imageWidth, y + imageHeight, 0xFF555555);

        // Left Panel (Search Foods)
        guiGraphics.fill(x + 8, y + 18, x + 146, y + 186, 0xFF8B8B8B);
        guiGraphics.fill(x + 9, y + 19, x + 145, y + 185, 0xFFEEEEEE);

        // Right Panel (Current Menu)
        guiGraphics.fill(x + 152, y + 18, x + 292, y + 186, 0xFF8B8B8B);
        guiGraphics.fill(x + 153, y + 19, x + 291, y + 185, 0xFFEEEEEE);

        // Render search row backgrounds
        int searchStart = searchPage * ITEMS_PER_PAGE;
        int searchEnd = Math.min(searchResults.size(), searchStart + ITEMS_PER_PAGE);
        for (int i = searchStart; i < searchEnd; i++) {
            int rowIdx = i - searchStart;
            int rowY = y + 42 + (rowIdx * 24);
            guiGraphics.fill(x + 12, rowY, x + 142, rowY + 22, (rowIdx % 2 == 0) ? 0xFFE0E0E0 : 0xFFD4D4D4);
            guiGraphics.renderItem(new ItemStack(searchResults.get(i)), x + 14, rowY + 3);
        }

        // Render menu row backgrounds
        int menuStart = menuPage * ITEMS_PER_PAGE;
        int menuEnd = Math.min(currentDishIds.size(), menuStart + ITEMS_PER_PAGE);
        for (int i = menuStart; i < menuEnd; i++) {
            int rowIdx = i - menuStart;
            int rowY = y + 42 + (rowIdx * 24);
            guiGraphics.fill(x + 156, rowY, x + 288, rowY + 22, (rowIdx % 2 == 0) ? 0xFFE0E0E0 : 0xFFD4D4D4);
            Item item = BuiltInRegistries.ITEM.get(currentDishIds.get(i));
            if (item != Items.AIR) {
                guiGraphics.renderItem(new ItemStack(item), x + 158, rowY + 3);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        // Window Title
        String titleStr = Component.translatable("gui.chefandserve.menu_editor_title").getString();
        guiGraphics.drawString(this.font, titleStr, 12, 6, 0x404040, false);

        // Menu Panel Header
        String menuHeader = Component.translatable("gui.chefandserve.current_menu_dishes", currentDishIds.size()).getString();
        guiGraphics.drawString(this.font, menuHeader, 156, 24, 0x2A1A05, false);

        // Search Items text and Tier Stars
        int searchStart = searchPage * ITEMS_PER_PAGE;
        int searchEnd = Math.min(searchResults.size(), searchStart + ITEMS_PER_PAGE);
        for (int i = searchStart; i < searchEnd; i++) {
            Item item = searchResults.get(i);
            int rowIdx = i - searchStart;
            int rowY = 42 + (rowIdx * 24);

            int tier = FoodTierHelper.getFoodTier(item);
            String stars = "★".repeat(tier);
            String empty = "☆".repeat(5 - tier);

            String name = clip(item.getDescription().getString(), 80);
            guiGraphics.drawString(this.font, name, 34, rowY + 2, 0x222222, false);

            int starX = 34;
            guiGraphics.drawString(this.font, stars, starX, rowY + 12, 0xFFFFAA00, false);
            guiGraphics.drawString(this.font, empty, starX + this.font.width(stars), rowY + 12, 0xFF888888, false);
        }

        // Search page indicator
        int maxSearchPage = Math.max(0, (searchResults.size() - 1) / ITEMS_PER_PAGE);
        String searchPageStr = (searchPage + 1) + "/" + (maxSearchPage + 1);
        int spW = this.font.width(searchPageStr);
        guiGraphics.drawString(this.font, searchPageStr, 78 - (spW / 2), 171, 0x444444, false);

        // Menu Items text and Tier Stars
        int menuStart = menuPage * ITEMS_PER_PAGE;
        int menuEnd = Math.min(currentDishIds.size(), menuStart + ITEMS_PER_PAGE);
        for (int i = menuStart; i < menuEnd; i++) {
            Item item = BuiltInRegistries.ITEM.get(currentDishIds.get(i));
            int rowIdx = i - menuStart;
            int rowY = 42 + (rowIdx * 24);

            int tier = FoodTierHelper.getFoodTier(item);
            String stars = "★".repeat(tier);
            String empty = "☆".repeat(5 - tier);

            String name = clip(item.getDescription().getString(), 80);
            guiGraphics.drawString(this.font, name, 178, rowY + 2, 0x222222, false);

            int starX = 178;
            guiGraphics.drawString(this.font, stars, starX, rowY + 12, 0xFFFFAA00, false);
            guiGraphics.drawString(this.font, empty, starX + this.font.width(stars), rowY + 12, 0xFF888888, false);
        }

        // Menu page indicator
        int maxMenuPage = Math.max(0, (currentDishIds.size() - 1) / ITEMS_PER_PAGE);
        String menuPageStr = (menuPage + 1) + "/" + (maxMenuPage + 1);
        int mpW = this.font.width(menuPageStr);
        guiGraphics.drawString(this.font, menuPageStr, 222 - (mpW / 2), 171, 0x444444, false);

        // Bottom Bar: Restaurant Link Info
        String rawName = this.menu.getRestaurantName();
        String cleanName = (rawName == null) ? "" : rawName.replaceAll("[\\p{So}\\p{Cn}\\uD800-\\uDFFF]", "").trim();
        String linkInfo = this.menu.getBellPos().isPresent()
                ? (cleanName.isEmpty() ? "Linked" : cleanName)
                : Component.translatable("gui.chefandserve.not_linked_hint").getString();
        guiGraphics.drawString(this.font, clip(linkInfo, 180), 12, 194, this.menu.getBellPos().isPresent() ? 0x226622 : 0x884422, false);
    }

    private String clip(String text, int maxWidth) {
        if (text == null) return "";
        if (this.font.width(text) <= maxWidth) return text;
        String ellipsis = "..";
        return this.font.plainSubstrByWidth(text, Math.max(6, maxWidth - this.font.width(ellipsis))) + ellipsis;
    }
}

