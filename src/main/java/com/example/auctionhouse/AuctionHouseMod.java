package com.example.auctionhouse;

import com.example.auctionhouse.auction.AuctionTickHandler;
import com.example.auctionhouse.command.AuctionCommand;
import com.example.auctionhouse.event.PlayerLoginHandler;
import com.example.auctionhouse.market.MobBuyerScheduler;
import com.example.auctionhouse.network.ModNetwork;
import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(AuctionHouseMod.MOD_ID)
public class AuctionHouseMod {

    public static final String MOD_ID = "auctionhouse";
    public static final Logger LOGGER = LogUtils.getLogger();

    public AuctionHouseMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
        ModMenuTypes.register(modEventBus);
        ModNetwork.register();

        MinecraftForge.EVENT_BUS.addListener(this::onRegisterCommands);
        MinecraftForge.EVENT_BUS.register(new AuctionTickHandler());
        MinecraftForge.EVENT_BUS.register(new PlayerLoginHandler());
        MinecraftForge.EVENT_BUS.register(new MobBuyerScheduler());
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        AuctionCommand.register(event.getDispatcher());
        LOGGER.info("AuctionHouse: /auction コマンド登録");
    }
}
