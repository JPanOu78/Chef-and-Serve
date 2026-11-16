package com.mrzero784.chefandserve.common.menu;

import com.mrzero784.chefandserve.common.entity.ChefCustomerEntity;
import com.mrzero784.chefandserve.common.event.CustomerInteractEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

public class OrderMenu extends AbstractContainerMenu {

    private final LivingEntity customer;
    private final String customerTitle;
    private final Item primaryDish;
    private final List<Item> secondaryDishes = new ArrayList<>();
    private final int customerTier;
    private final boolean isOffMenu;

    // Client-side constructor
    public OrderMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        super(ModMenuTypes.ORDER_MENU.get(), containerId);

        int entityId = extraData.readVarInt();
        this.customerTitle = extraData.readUtf();
        this.customerTier = extraData.readVarInt();
        this.isOffMenu = extraData.readBoolean();
        ResourceLocation primaryId = extraData.readResourceLocation();
        this.primaryDish = BuiltInRegistries.ITEM.get(primaryId);

        int secCount = extraData.readVarInt();
        for (int i = 0; i < secCount; i++) {
            Item secItem = BuiltInRegistries.ITEM.get(extraData.readResourceLocation());
            if (secItem != Items.AIR) {
                this.secondaryDishes.add(secItem);
            }
        }

        Entity entity = playerInventory.player.level().getEntity(entityId);
        this.customer = (entity instanceof LivingEntity living) ? living : null;

        addPlayerInventory(playerInventory);
    }

    // Server-side constructor
    public OrderMenu(int containerId, Inventory playerInventory, LivingEntity customer, String customerTitle, Item primaryDish, List<Item> secondaryDishes) {
        this(containerId, playerInventory, customer, customerTitle, primaryDish, secondaryDishes, 1, false);
    }

    public OrderMenu(int containerId, Inventory playerInventory, LivingEntity customer, String customerTitle, Item primaryDish, List<Item> secondaryDishes, int customerTier) {
        this(containerId, playerInventory, customer, customerTitle, primaryDish, secondaryDishes, customerTier, false);
    }

    public OrderMenu(int containerId, Inventory playerInventory, LivingEntity customer, String customerTitle, Item primaryDish, List<Item> secondaryDishes, int customerTier, boolean isOffMenu) {
        super(ModMenuTypes.ORDER_MENU.get(), containerId);
        this.customer = customer;
        this.customerTitle = customerTitle;
        this.primaryDish = primaryDish;
        this.secondaryDishes.addAll(secondaryDishes);
        this.customerTier = customerTier;
        this.isOffMenu = isOffMenu;

        addPlayerInventory(playerInventory);
    }

    public static void writeData(FriendlyByteBuf buf, LivingEntity customer, String customerTitle, Item primaryDish, List<Item> secondaryDishes) {
        writeData(buf, customer, customerTitle, primaryDish, secondaryDishes, 1, false);
    }

    public static void writeData(FriendlyByteBuf buf, LivingEntity customer, String customerTitle, Item primaryDish, List<Item> secondaryDishes, int customerTier) {
        writeData(buf, customer, customerTitle, primaryDish, secondaryDishes, customerTier, false);
    }

    public static void writeData(FriendlyByteBuf buf, LivingEntity customer, String customerTitle, Item primaryDish, List<Item> secondaryDishes, int customerTier, boolean isOffMenu) {
        buf.writeVarInt(customer.getId());
        buf.writeUtf(customerTitle);
        buf.writeVarInt(customerTier);
        buf.writeBoolean(isOffMenu);
        buf.writeResourceLocation(BuiltInRegistries.ITEM.getKey(primaryDish));
        buf.writeVarInt(secondaryDishes.size());
        for (Item item : secondaryDishes) {
            buf.writeResourceLocation(BuiltInRegistries.ITEM.getKey(item));
        }
    }

    private void addPlayerInventory(Inventory playerInventory) {
        // Centered inside 210px wide OrderScreen: (210 - 162) / 2 = 24
        int startX = 25;
        // Player main inventory (3 rows of 9)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, startX + col * 18, 120 + row * 18));
            }
        }
        // Player hotbar (1 row of 9)
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, startX + col * 18, 178));
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == 0 && customer != null && customer.isAlive()) {
            // 1. Scan player inventory: try Primary Dish first
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (!stack.isEmpty() && stack.getItem() == primaryDish) {
                    if (serveStackToCustomer(player, stack)) {
                        if (!player.level().isClientSide) {
                            player.closeContainer();
                        }
                        return true;
                    }
                }
            }
            // 2. Try Secondary Dishes next
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (!stack.isEmpty() && secondaryDishes.contains(stack.getItem())) {
                    if (serveStackToCustomer(player, stack)) {
                        if (!player.level().isClientSide) {
                            player.closeContainer();
                        }
                        return true;
                    }
                }
            }
            // 3. Fallback: If player has no matching dish, serve any food item held or found in inventory (triggers wrong order)
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (!stack.isEmpty() && stack.has(net.minecraft.core.component.DataComponents.FOOD)) {
                    if (serveStackToCustomer(player, stack)) {
                        if (!player.level().isClientSide) {
                            player.closeContainer();
                        }
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index >= 0 && index < this.slots.size() && customer != null && customer.isAlive()) {
            Slot slot = this.slots.get(index);
            if (slot != null && slot.hasItem()) {
                ItemStack stack = slot.getItem();
                // Shift-clicking ANY item serves it directly to the customer (matching or wrong)
                if (serveStackToCustomer(player, stack)) {
                    slot.setChanged();
                    if (!player.level().isClientSide) {
                        player.closeContainer();
                    }
                }
            }
        }
        return ItemStack.EMPTY;
    }

    private boolean serveStackToCustomer(Player player, ItemStack stack) {
        if (customer instanceof ChefCustomerEntity chefCustomer) {
            return chefCustomer.tryServeItem(player, stack);
        } else if (customer != null) {
            return CustomerInteractEvents.tryServeExternalCustomer(player, customer, stack);
        }
        return false;
    }

    public boolean playerHasMatchingDish(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (!s.isEmpty() && (s.getItem() == primaryDish || secondaryDishes.contains(s.getItem()))) {
                return true;
            }
        }
        return false;
    }

    public boolean playerHasAnyFood(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (!s.isEmpty() && (s.getItem() == primaryDish || secondaryDishes.contains(s.getItem()) || s.has(net.minecraft.core.component.DataComponents.FOOD))) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return customer != null && customer.isAlive() && customer.distanceToSqr(player) <= 64.0;
    }

    public Item getPrimaryDish() {
        return primaryDish;
    }

    public List<Item> getSecondaryDishes() {
        return secondaryDishes;
    }

    public String getCustomerTitle() {
        return customerTitle;
    }

    public int getCustomerTier() {
        return customerTier;
    }

    public boolean isOffMenu() {
        return isOffMenu;
    }
}
