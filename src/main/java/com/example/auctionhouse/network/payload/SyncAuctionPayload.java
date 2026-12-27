package com.example.auctionhouse.network.payload;

import com.example.auctionhouse.AuctionHouseMod;
import com.example.auctionhouse.auction.AuctionListing;
import com.example.auctionhouse.market.MobNames;
import com.example.auctionhouse.util.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** S→C: オークション出品一覧の同期 */
public record SyncAuctionPayload(
    List<AuctionDto> listings,
    long balance
) implements CustomPacketPayload {

    public static final Identifier ID_LOC =
        Identifier.fromNamespaceAndPath(AuctionHouseMod.MOD_ID, "sync_auction");

    public static final CustomPacketPayload.Type<SyncAuctionPayload> TYPE =
        new CustomPacketPayload.Type<>(ID_LOC);

    public static final StreamCodec<FriendlyByteBuf, SyncAuctionPayload> STREAM_CODEC =
        new StreamCodec<>() {
            @Override
            public SyncAuctionPayload decode(FriendlyByteBuf buf) {
                int size = buf.readVarInt();
                List<AuctionDto> list = new ArrayList<>(size);
                for (int i = 0; i < size; i++) list.add(AuctionDto.decode(buf));
                long balance = buf.readLong();
                return new SyncAuctionPayload(list, balance);
            }

            @Override
            public void encode(FriendlyByteBuf buf, SyncAuctionPayload payload) {
                buf.writeVarInt(payload.listings().size());
                for (AuctionDto dto : payload.listings()) dto.encode(buf);
                buf.writeLong(payload.balance());
            }
        };

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }

    public record BidHistoryEntry(String bidderName, long amount, long timestampMs) {
        public void encode(FriendlyByteBuf buf) {
            buf.writeUtf(bidderName);
            buf.writeLong(amount);
            buf.writeLong(timestampMs);
        }
        public static BidHistoryEntry decode(FriendlyByteBuf buf) {
            return new BidHistoryEntry(buf.readUtf(), buf.readLong(), buf.readLong());
        }
        /** bidderName は Component JSON */
        public Component bidderComponent() { return I18n.fromJson(bidderName); }
    }

    /**
     * sellerId = 出品者のUUID（プレイヤー出品の「自分の出品」判定用。NPC出品は mobUUID）。
     * sellerName / itemName / topBidderName は Component JSON で送り、クライアント言語で表示する。
     */
    public record AuctionDto(
        UUID listingId,
        UUID sellerId,
        String sellerName,
        String itemName,
        int itemCount,
        long startPrice,
        long currentBid,
        String topBidderName,
        long endTimeMs,
        List<BidHistoryEntry> bidHistory,
        String itemId,
        long durationMs
    ) {
        public void encode(FriendlyByteBuf buf) {
            buf.writeUUID(listingId);
            buf.writeUUID(sellerId);
            buf.writeUtf(sellerName);
            buf.writeUtf(itemName);
            buf.writeVarInt(itemCount);
            buf.writeLong(startPrice);
            buf.writeLong(currentBid);
            buf.writeUtf(topBidderName);
            buf.writeLong(endTimeMs);
            buf.writeVarInt(bidHistory.size());
            for (BidHistoryEntry e : bidHistory) e.encode(buf);
            buf.writeUtf(itemId);
            buf.writeLong(durationMs);
        }

        public static AuctionDto decode(FriendlyByteBuf buf) {
            UUID   listingId     = buf.readUUID();
            UUID   sellerId      = buf.readUUID();
            String sellerName    = buf.readUtf();
            String itemName      = buf.readUtf();
            int    itemCount     = buf.readVarInt();
            long   startPrice    = buf.readLong();
            long   currentBid    = buf.readLong();
            String topBidderName = buf.readUtf();
            long   endTimeMs     = buf.readLong();
            int histSize = buf.readVarInt();
            List<BidHistoryEntry> history = new ArrayList<>(histSize);
            for (int i = 0; i < histSize; i++) history.add(BidHistoryEntry.decode(buf));
            String itemId = buf.readUtf();
            long durationMs = buf.readLong();
            return new AuctionDto(listingId, sellerId, sellerName, itemName, itemCount,
                startPrice, currentBid, topBidderName, endTimeMs, history, itemId, durationMs);
        }

        public static AuctionDto from(AuctionListing listing) {
            List<BidHistoryEntry> history = new ArrayList<>(listing.bidHistory.size());
            for (AuctionListing.BidEntry e : listing.bidHistory) {
                history.add(new BidHistoryEntry(
                    I18n.toJson(MobNames.display(e.bidderName())),
                    e.amount(), e.timestampMs()));
            }
            String itemId = BuiltInRegistries.ITEM.getKey(listing.stack.getItem()).toString();
            return new AuctionDto(
                listing.id, listing.sellerUUID,
                I18n.toJson(MobNames.display(listing.sellerName)),
                I18n.toJson(listing.stack.getHoverName()),
                listing.stack.getCount(),
                listing.startPrice, listing.currentBid,
                I18n.toJson(MobNames.display(listing.topBidderName)),
                listing.endTimeMs, history, itemId, listing.durationMs
            );
        }

        public long remainingSecs() {
            return Math.max(0, (endTimeMs - System.currentTimeMillis()) / 1000);
        }

        public long minimumBid() {
            return currentBid > 0 ? currentBid + 1 : startPrice;
        }

        public Component sellerNameComponent() { return I18n.fromJson(sellerName); }
        public Component itemNameComponent()   { return I18n.fromJson(itemName); }
        public Component topBidderComponent()  { return I18n.fromJson(topBidderName); }
    }
}
