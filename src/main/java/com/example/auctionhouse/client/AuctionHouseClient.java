package com.example.auctionhouse.client;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * クライアント専用の登録入口。
 * AuctionHouseMod から Dist.CLIENT のときだけ呼ばれる。
 */
public final class AuctionHouseClient {

    private AuctionHouseClient() {}

    public static void init(IEventBus modEventBus) {
        modEventBus.addListener(AuctionHouseClient::registerKeyMappings);
        NeoForge.EVENT_BUS.addListener(ClientKeyHandler::onKeyInput);
    }

    private static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        ModKeyBindings.registerAll(event);
    }
}
