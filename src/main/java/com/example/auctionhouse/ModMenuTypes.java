package com.example.auctionhouse;

import com.example.auctionhouse.auction.AuctionMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModMenuTypes {

    public static final DeferredRegister<MenuType<?>> MENUS =
        DeferredRegister.create(Registries.MENU, AuctionHouseMod.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<AuctionMenu>> AUCTION =
        MENUS.register("auction",
            () -> IMenuTypeExtension.create(AuctionMenu::new));

    public static void register(IEventBus bus) {
        MENUS.register(bus);
    }
}
