package com.example.auctionhouse.client;

import com.example.auctionhouse.network.payload.ErrorMessagePayload;
import com.example.auctionhouse.network.payload.SyncAuctionPayload;
import com.example.auctionhouse.util.I18n;
import net.minecraft.client.Minecraft;

/**
 * クライアント専用パケットハンドラ
 * サーバー側クラスから直接Minecraft.getInstanceを呼ばないための分離
 */
public class ClientNetworkHandler {

    // ── オークション ─────────────────────────────────────

    public static void handleOpenAuction() {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new AuctionScreen());
    }

    public static void handleSyncAuction(SyncAuctionPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof AuctionScreen screen) {
            screen.updateListings(payload.listings(), payload.balance());
        }
    }

    // ── GUI エラーラベル ────────────────────────────────

    /**
     * S→C エラーメッセージ受信
     * 現在開いている画面に応じて showStatus() を呼ぶ。
     * オークション以外の画面では何もしない。
     */
    public static void handleErrorMessage(ErrorMessagePayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof AuctionScreen screen) {
            screen.showStatus(I18n.fromJson(payload.message()), payload.color());
        }
    }
}
