package com.example.auctionhouse.auction;

import com.example.auctionhouse.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class SellRules {
    public static final int SELLABLE_SLOT_COUNT = 36;
    private SellRules() {}
    public static boolean isSlotInRange(int slot) { return slot >= 0 && slot < SELLABLE_SLOT_COUNT; }
    public static boolean isForbidden(Item item) {
        return item == ModItems.AUCTION_HAMMER.get() || item == ModItems.DOLLAR_COIN.get();
    }
    public static boolean isSellable(ItemStack stack) { return !stack.isEmpty() && !isForbidden(stack.getItem()); }
}