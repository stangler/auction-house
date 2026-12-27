package com.example.auctionhouse.client;

import com.example.auctionhouse.AuctionHouseMod;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * クライアント専用イベント購読（@EventBusSubscriber で自動登録）。
 * キー登録。
 */
@Mod.EventBusSubscriber(modid = AuctionHouseMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class AuctionHouseClient {

    private AuctionHouseClient() {}

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(ModKeyBindings.OPEN_AUCTION);
    }
}
