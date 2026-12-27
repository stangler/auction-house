package com.example.auctionhouse.network;

import com.example.auctionhouse.AuctionHouseMod;
import com.example.auctionhouse.auction.AuctionListing;
import com.example.auctionhouse.auction.AuctionSavedData;
import com.example.auctionhouse.data.EconomySavedData;
import com.example.auctionhouse.network.payload.CancelAuctionPayload;
import com.example.auctionhouse.network.payload.SellAuctionPayload;
import com.example.auctionhouse.util.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class MarketPackets {

    // ===== オークション出品ハンドラ (C→S) =====
    public static void handleSellAuction(SellAuctionPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer sp)) return;

            EconomySavedData economyData = EconomySavedData.get(sp.level());

            // 出品上限チェック（プレイヤーあたり3件まで）
            AuctionSavedData auctionData = AuctionSavedData.get(sp.level());
            long myListings = auctionData.getAll().stream()
                .filter(l -> !l.isExpired() && l.sellerUUID.equals(sp.getUUID()))
                .count();
            if (myListings >= 3) {
                ModNetwork.sendError(sp, "message.auctionhouse.limit_reached", ModNetwork.COLOR_WARN);
                return;
            }

            // mainhand からアイテム取得（サーバー側で確認）
            var held = sp.getMainHandItem();
            if (held.isEmpty()) {
                ModNetwork.sendError(sp, "message.auctionhouse.hold_item", ModNetwork.COLOR_WARN);
                return;
            }

            long startPrice = Math.max(1L, payload.startPrice());
            long durationMs = payload.validatedDuration();

            var listing = new AuctionListing(
                sp.getUUID(),
                sp.getName().getString(),
                held.copyWithCount(1),
                startPrice,
                durationMs
            );

            // インベントリから 1個消費
            held.shrink(1);

            auctionData.addListing(listing);

            Component label = durationLabel(durationMs);
            sp.sendSystemMessage(I18n.tr("message.auctionhouse.listed",
                listing.stack.getHoverName(), I18n.amount(startPrice), label));

            AuctionHouseMod.LOGGER.info("[AuctionHouse] auction listed: {} by {} for {}",
                listing.stack.getHoverName().getString(), sp.getName().getString(),
                label.getString());

            // 全プレイヤーへ同期
            sp.level().getServer().getPlayerList().getPlayers().forEach(p ->
                ModNetwork.syncAuctionToPlayer(p, auctionData, economyData));
        });
    }

    // ===== オークション出品取消ハンドラ (C→S) =====
    public static void handleCancelAuction(CancelAuctionPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer sp)) return;

            AuctionSavedData auctionData = AuctionSavedData.get(sp.level());
            EconomySavedData economyData = EconomySavedData.get(sp.level());

            var opt = auctionData.getListing(payload.listingId());
            if (opt.isEmpty()) {
                ModNetwork.sendError(sp, "message.auctionhouse.listing_not_found", ModNetwork.COLOR_WARN);
                return;
            }
            var listing = opt.get();

            // 本人確認
            if (!listing.sellerUUID.equals(sp.getUUID())) {
                ModNetwork.sendError(sp, "message.auctionhouse.cancel_own_only", ModNetwork.COLOR_WARN);
                return;
            }

            // 入札済みは取消不可
            if (listing.hasBid()) {
                ModNetwork.sendError(sp, "message.auctionhouse.cannot_cancel_bid", ModNetwork.COLOR_ERROR);
                return;
            }

            Component itemName = listing.stack.getHoverName();

            // 出品削除してアイテム返却
            auctionData.removeListing(payload.listingId());
            if (!sp.getInventory().add(listing.stack.copy())) {
                sp.drop(listing.stack.copy(), false);
            }

            sp.sendSystemMessage(I18n.tr("message.auctionhouse.cancel_success", itemName));

            AuctionHouseMod.LOGGER.info("[AuctionHouse] auction cancelled: {} by {}",
                itemName.getString(), sp.getName().getString());

            sp.level().getServer().getPlayerList().getPlayers()
                .forEach(p -> ModNetwork.syncAuctionToPlayer(p, auctionData, economyData));
        });
    }

    private static Component durationLabel(long ms) {
        if (ms == SellAuctionPayload.DURATION_1HOUR)  return I18n.tr("screen.auctionhouse.duration.1hour");
        if (ms == SellAuctionPayload.DURATION_30MIN)  return I18n.tr("screen.auctionhouse.duration.30min");
        return I18n.tr("screen.auctionhouse.duration.3min");
    }
}
