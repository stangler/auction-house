package com.example.auctionhouse.client;

import com.example.auctionhouse.AuctionHouseMod;
import com.example.auctionhouse.network.ModNetwork;
import com.example.auctionhouse.network.payload.RequestOpenAuctionPayload;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * クライアント側キー入力処理。
 * キー押下でサーバーへ開く要求を送る。クライアントだけで画面を開かない。
 */
@Mod.EventBusSubscriber(modid = AuctionHouseMod.MOD_ID, value = Dist.CLIENT)
public final class ClientKeyHandler {

    private ClientKeyHandler() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        // consumeClick はキューを減らすので、ゲーム画面外でも必ず消費しておく
        while (ModKeyBindings.OPEN_AUCTION.consumeClick()) {
            if (mc.screen == null) {
                ModNetwork.sendToServer(new RequestOpenAuctionPayload());
            }
        }
    }
}
