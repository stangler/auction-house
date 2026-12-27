package com.example.auctionhouse;

import com.example.auctionhouse.auction.AuctionTickHandler;
import com.example.auctionhouse.command.AuctionCommand;
import com.example.auctionhouse.event.PlayerLoginHandler;
import com.example.auctionhouse.market.MobBuyerScheduler;
import com.example.auctionhouse.network.ModNetwork;
import com.mojang.logging.LogUtils;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.slf4j.Logger;

@Mod(AuctionHouseMod.MOD_ID)
public class AuctionHouseMod {

    public static final String MOD_ID = "auctionhouse";
    public static final Logger LOGGER = LogUtils.getLogger();

    public AuctionHouseMod(IEventBus modEventBus) {
        ModItems.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
        ModMenuTypes.register(modEventBus);
        ModNetwork.register(modEventBus);

        modEventBus.addListener(this::commonSetup);

        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
        NeoForge.EVENT_BUS.register(new AuctionTickHandler());
        NeoForge.EVENT_BUS.register(new PlayerLoginHandler());
        NeoForge.EVENT_BUS.register(new MobBuyerScheduler());

        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            com.example.auctionhouse.client.AuctionHouseClient.init(modEventBus);
        }
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("AuctionHouse: common setup");
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        AuctionCommand.register(event.getDispatcher());
        LOGGER.info("AuctionHouse: /auction コマンド登録");
    }
}
