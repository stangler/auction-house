package com.example.auctionhouse;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 専用クリエイティブタブ「Auction House」。
 * auction_hammer / dollar_coin をここに並べる。
 */
public class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AuctionHouseMod.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> AUCTION_HOUSE_TAB =
        TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.auctionhouse"))
            .icon(() -> new ItemStack(ModItems.AUCTION_HAMMER.get()))
            .displayItems((params, output) -> {
                output.accept(ModItems.AUCTION_HAMMER.get());
                output.accept(ModItems.DOLLAR_COIN.get());
            })
            .build());

    public static void register(IEventBus bus) {
        TABS.register(bus);
    }
}
