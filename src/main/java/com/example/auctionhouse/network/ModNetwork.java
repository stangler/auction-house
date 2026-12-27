package com.example.auctionhouse.network;

import com.example.auctionhouse.AuctionHouseMod;
import com.example.auctionhouse.auction.AuctionSavedData;
import com.example.auctionhouse.client.ClientNetworkHandler;
import com.example.auctionhouse.data.EconomySavedData;
import com.example.auctionhouse.network.payload.*;
import com.example.auctionhouse.util.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.List;
import java.util.function.Supplier;

public class ModNetwork {

    // ── エラー色定数 ─────────────────────────────────────
    public static final int COLOR_ERROR   = 0xFF4444; // 赤: 残高不足・取消不可など
    public static final int COLOR_WARN    = 0xFF8844; // 橙: バリデーション系
    public static final int COLOR_SUCCESS = 0x44FF88; // 緑（必要時）

    private static final String VERSION = "1";

    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        new ResourceLocation(AuctionHouseMod.MOD_ID, "main"),
        () -> VERSION, VERSION::equals, VERSION::equals);

    public static void register() {
        int id = 0;

        // ── S→C ─────────────────────────────────────────
        CHANNEL.messageBuilder(ErrorMessagePayload.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(ErrorMessagePayload::encode)
            .decoder(ErrorMessagePayload::decode)
            .consumerMainThread((msg, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientNetworkHandler.handleErrorMessage(msg)))
            .add();
        CHANNEL.messageBuilder(OpenAuctionPayload.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(OpenAuctionPayload::encode)
            .decoder(OpenAuctionPayload::decode)
            .consumerMainThread((msg, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientNetworkHandler.handleOpenAuction()))
            .add();
        CHANNEL.messageBuilder(SyncAuctionPayload.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(SyncAuctionPayload::encode)
            .decoder(SyncAuctionPayload::decode)
            .consumerMainThread((msg, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientNetworkHandler.handleSyncAuction(msg)))
            .add();

        // ── C→S ─────────────────────────────────────────
        CHANNEL.messageBuilder(BidPayload.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(BidPayload::encode)
            .decoder(BidPayload::decode)
            .consumerMainThread(ModNetwork::handleBid)
            .add();
        CHANNEL.messageBuilder(SellAuctionPayload.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(SellAuctionPayload::encode)
            .decoder(SellAuctionPayload::decode)
            .consumerMainThread(MarketPackets::handleSellAuction)
            .add();
        CHANNEL.messageBuilder(CancelAuctionPayload.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(CancelAuctionPayload::encode)
            .decoder(CancelAuctionPayload::decode)
            .consumerMainThread(MarketPackets::handleCancelAuction)
            .add();
        CHANNEL.messageBuilder(RequestOpenAuctionPayload.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(RequestOpenAuctionPayload::encode)
            .decoder(RequestOpenAuctionPayload::decode)
            .consumerMainThread(ModNetwork::handleRequestOpenAuction)
            .add();
    }

    // ── C→S ハンドラ ─────────────────────────────────────

    private static void handleRequestOpenAuction(RequestOpenAuctionPayload payload, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) return;
        com.example.auctionhouse.command.AuctionCommand.openAuction(sp);
    }

    private static void handleBid(BidPayload payload, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) return;
        if (payload.amount() <= 0) return;

        AuctionSavedData auctionData = AuctionSavedData.get(sp.serverLevel());
        EconomySavedData economyData = EconomySavedData.get(sp.serverLevel());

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
            sp.getServer().getPlayerList().getPlayers()
                .forEach(p -> p.sendSystemMessage(broadcast));
        } else {
            sendError(sp, "message.auctionhouse.bid_failed", COLOR_ERROR);
        }
        syncAuctionToPlayer(sp, auctionData, economyData);
    }

    // ── ヘルパー ─────────────────────────────────────────

    public static void sendToPlayer(ServerPlayer sp, Object message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), message);
    }

    public static void sendToServer(Object message) {
        CHANNEL.sendToServer(message);
    }

    /**
     * GUI内エラーラベルをプレイヤーに送信（color は 0xRRGGBB）。
     * translationKey は Component JSON に変換して送り、クライアント言語で解決する。
     */
    public static void sendError(ServerPlayer sp, String translationKey, int color) {
        sendToPlayer(sp, new ErrorMessagePayload(
            I18n.toJson(I18n.tr(translationKey)), color));
    }

    public static void sendError(ServerPlayer sp, String translationKey, int color, Object... args) {
        sendToPlayer(sp, new ErrorMessagePayload(
            I18n.toJson(I18n.tr(translationKey, args)), color));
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
        sendToPlayer(sp, new SyncAuctionPayload(dtos, economyData.getBalance(sp.getUUID())));
    }
}
