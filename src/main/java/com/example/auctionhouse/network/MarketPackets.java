package com.example.auctionhouse.network;

import com.example.auctionhouse.AuctionHouseMod;
import com.example.auctionhouse.auction.AuctionListing;
import com.example.auctionhouse.auction.AuctionSavedData;
import com.example.auctionhouse.auction.SellRules;
import com.example.auctionhouse.data.EconomySavedData;
import com.example.auctionhouse.network.payload.CancelAuctionPayload;
import com.example.auctionhouse.network.payload.SellAuctionPayload;
import com.example.auctionhouse.util.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class MarketPackets {

    public static void handleSellAuction(SellAuctionPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer sp)) return;

            if (payload.startPrice() <= 0) {
                ModNetwork.sendError(sp, "message.auctionhouse.invalid_price", ModNetwork.COLOR_WARN);
                return;
            }
            if (!SellRules.isSlotInRange(payload.slot())) {
                ModNetwork.sendError(sp, "message.auctionhouse.invalid_slot", ModNetwork.COLOR_WARN);
                return;
            }

            EconomySavedData economyData = EconomySavedData.get(sp.level());
            AuctionSavedData auctionData = AuctionSavedData.get(sp.level());

            long myListings = auctionData.getAll().stream()
                .filter(l -> !l.isExpired() && l.sellerUUID.equals(sp.getUUID()))
                .count();
            if (myListings >= 3) {
                ModNetwork.sendError(sp, "message.auctionhouse.limit_reached", ModNetwork.COLOR_WARN);
                return;
            }

            var inventory = sp.getInventory();
            ItemStack stack = inventory.getItem(payload.slot());
            if (stack.isEmpty()) {
                ModNetwork.sendError(sp, "message.auctionhouse.empty_slot", ModNetwork.COLOR_WARN);
                return;
            }
            if (!SellRules.isSellable(stack)) {
                ModNetwork.sendError(sp, "message.auctionhouse.item_not_sellable", ModNetwork.COLOR_WARN);
                return;
            }

            long startPrice = payload.startPrice();
            long durationMs = payload.validatedDuration();
            ItemStack sold = stack.copy();

            var listing = new AuctionListing(
                sp.getUUID(),
                sp.getName().getString(),
                sold,
                startPrice,
                durationMs
            );

            inventory.removeItem(payload.slot(), stack.getCount());
            sp.containerMenu.broadcastChanges();

            auctionData.addListing(listing);

            Component label = durationLabel(durationMs);
            sp.sendSystemMessage(I18n.tr("message.auctionhouse.listed",
                listing.stack.getHoverName(), I18n.amount(startPrice), label));

            AuctionHouseMod.LOGGER.info("[AuctionHouse] auction listed: {} x{} by {} for {}",
                listing.stack.getHoverName().getString(), sold.getCount(), sp.getName().getString(),
                label.getString());

            sp.level().getServer().getPlayerList().getPlayers().forEach(p ->
                ModNetwork.syncAuctionToPlayer(p, auctionData, economyData));
        });
    }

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

            if (!listing.sellerUUID.equals(sp.getUUID())) {
                ModNetwork.sendError(sp, "message.auctionhouse.cancel_own_only", ModNetwork.COLOR_WARN);
                return;
            }

            if (listing.hasBid()) {
                ModNetwork.sendError(sp, "message.auctionhouse.cannot_cancel_bid", ModNetwork.COLOR_ERROR);
                return;
            }

            Component itemName = listing.stack.getHoverName();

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