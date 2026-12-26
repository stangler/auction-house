package com.example.auctionhouse;

import com.example.auctionhouse.auction.AuctionMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModMenuTypes {

    public static final DeferredRegister<MenuType<?>> MENUS =
        DeferredRegister.create(ForgeRegistries.MENU_TYPES, AuctionHouseMod.MOD_ID);

    public static final RegistryObject<MenuType<AuctionMenu>> AUCTION =
        MENUS.register("auction",
            () -> IForgeMenuType.create(AuctionMenu::new));

    public static void register(IEventBus bus) {
        MENUS.register(bus);
    }
}
