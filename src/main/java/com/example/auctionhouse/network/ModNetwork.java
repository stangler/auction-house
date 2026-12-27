package com.example.auctionhouse.network;

import com.example.auctionhouse.auction.AuctionSavedData;
import com.example.auctionhouse.data.EconomySavedData;
import com.example.auctionhouse.network.payload.*;
import com.example.auctionhouse.util.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.List;

public class ModNetwork {

    // ── エラー色定数 ─────────────────────────────────────
    public static final int COLOR_ERROR   = 0xFF4444; // 赤: 残高不足・取消不可など
    public static final int COLOR_WARN    = 0xFF8844; // 橙: バリデーション系
    public static final int COLOR_SUCCESS = 0x44FF88; // 緑（必要時）

    public static void register(IEventBus modBus) {
        modBus.addListener(ModNetwork::onRegisterPayloads);
    }

    private static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar reg = event.registrar("1");

        // ── S→C ─────────────────────────────────────────
        reg.playToClient(
            ErrorMessagePayload.TYPE,
            ErrorMessagePayload.STREAM_CODEC,
            (payload, ctx) -> ctx.enqueueWork(() ->
                com.example.auctionhouse.client.ClientNetworkHandler.handleErrorMessage(payload)
            )
        );

        reg.playToClient(
            OpenAuctionPayload.TYPE,
            OpenAuctionPayload.STREAM_CODEC,
            (payload, ctx) -> ctx.enqueueWork(() ->
                com.example.auctionhouse.client.ClientNetworkHandler.handleOpenAuction()
            )
        );

        reg.playToClient(
            SyncAuctionPayload.TYPE,
            SyncAuctionPayload.STREAM_CODEC,
            (payload, ctx) -> ctx.enqueueWork(() ->
                com.example.auctionhouse.client.ClientNetworkHandler.handleSyncAuction(payload)
            )
        );

        // ── C→S ─────────────────────────────────────────
        reg.playToServer(
            RequestOpenAuctionPayload.TYPE,
            RequestOpenAuctionPayload.STREAM_CODEC,
            (payload, ctx) -> ctx.enqueueWork(() -> {
                if (!(ctx.player() instanceof ServerPlayer sp)) return;
                com.example.auctionhouse.command.AuctionCommand.openAuction(sp);
            })
        );

        reg.playToServer(
            BidPayload.TYPE,
            BidPayload.STREAM_CODEC,
            (payload, ctx) -> ctx.enqueueWork(() -> {
                if (!(ctx.player() instanceof ServerPlayer sp)) return;
                if (payload.amount() <= 0) return;

                AuctionSavedData auctionData = AuctionSavedData.get(sp.level());
                EconomySavedData economyData = EconomySavedData.get(sp.level());

                long balance = economyData.getBalance(sp.getUUID());
                if (balance < payload.amount()) {
                    sendError(sp, "message.auctionhouse.insufficient", COLOR_ERROR, I18n.amount(balance));
                    syncAuctionToPlayer(sp, auctionData, economyData);
                    return;
                }

                boolean ok = auctionData.placeBid(
                    payload.listingId(), sp.getName().getString(), payload.amount());

                if (ok) {
                    sp.sendSystemMessage(I18n.tr("message.auctionhouse.bid_success", I18n.amount(payload.amount())));
                    Component itemName = auctionData.getListing(payload.listingId())
                        .map(l -> l.stack.getHoverName())
                        .orElse(Component.translatable("message.auctionhouse.unknown_item"));
                    Component broadcast = I18n.tr("message.auctionhouse.broadcast",
                        Component.literal(sp.getName().getString()), itemName, I18n.amount(payload.amount()));
                    sp.level().getServer().getPlayerList().getPlayers()
                        .forEach(p -> p.sendSystemMessage(broadcast));
                } else {
                    sendError(sp, "message.auctionhouse.bid_failed", COLOR_ERROR);
                }
                syncAuctionToPlayer(sp, auctionData, economyData);
            })
        );

        reg.playToServer(
            SellAuctionPayload.TYPE,
            SellAuctionPayload.STREAM_CODEC,
            MarketPackets::handleSellAuction
        );

        reg.playToServer(
            CancelAuctionPayload.TYPE,
            CancelAuctionPayload.STREAM_CODEC,
            MarketPackets::handleCancelAuction
        );
    }

    // ── ヘルパー ─────────────────────────────────────────

    /**
     * GUI内エラーラベルをプレイヤーに送信（color は 0xRRGGBB）。
     * translationKey は Component JSON に変換して送り、クライアント言語で解決する。
     */
    public static void sendError(ServerPlayer sp, String translationKey, int color) {
        PacketDistributor.sendToPlayer(sp,
            new ErrorMessagePayload(I18n.toJson(I18n.tr(translationKey)), color));
    }

    public static void sendError(ServerPlayer sp, String translationKey, int color, Object... args) {
        PacketDistributor.sendToPlayer(sp,
            new ErrorMessagePayload(I18n.toJson(I18n.tr(translationKey, args)), color));
    }

    /** デフォルト赤エラー */
    public static void sendError(ServerPlayer sp, String translationKey) {
        sendError(sp, translationKey, COLOR_ERROR);
    }

    public static void syncAuctionToPlayer(ServerPlayer sp, AuctionSavedData auctionData,
                                           EconomySavedData economyData) {
        List<SyncAuctionPayload.AuctionDto> dtos = auctionData.getAll()
            .stream()
            .filter(l -> !l.isExpired())
            .map(SyncAuctionPayload.AuctionDto::from)
            .toList();
        PacketDistributor.sendToPlayer(sp,
            new SyncAuctionPayload(dtos, economyData.getBalance(sp.getUUID())));
    }
}
