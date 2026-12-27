package com.example.auctionhouse.auction;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class AuctionListing {

    private static final Codec<BidEntry> BID_ENTRY_CODEC = RecordCodecBuilder.create(inst -> inst.group(
        Codec.STRING.fieldOf("bidder").forGetter(BidEntry::bidderName),
        Codec.LONG.fieldOf("amount").forGetter(BidEntry::amount),
        Codec.LONG.fieldOf("ts").forGetter(BidEntry::timestampMs)
    ).apply(inst, BidEntry::new));

    public static final Codec<AuctionListing> CODEC = RecordCodecBuilder.create(inst -> inst.group(
        Codec.STRING.xmap(UUID::fromString, UUID::toString).fieldOf("id").forGetter(l -> l.id),
        Codec.STRING.xmap(UUID::fromString, UUID::toString).fieldOf("sellerUUID").forGetter(l -> l.sellerUUID),
        Codec.STRING.fieldOf("sellerName").forGetter(l -> l.sellerName),
        ItemStack.CODEC.fieldOf("item").forGetter(l -> l.stack),
        Codec.LONG.fieldOf("startPrice").forGetter(l -> l.startPrice),
        Codec.LONG.fieldOf("durationMs").forGetter(l -> l.durationMs),
        Codec.LONG.fieldOf("endTimeMs").forGetter(l -> l.endTimeMs),
        Codec.LONG.fieldOf("currentBid").forGetter(l -> l.currentBid),
        Codec.STRING.fieldOf("topBidder").forGetter(l -> l.topBidderName),
        BID_ENTRY_CODEC.listOf().fieldOf("bidHistory").forGetter(l -> l.bidHistory)
    ).apply(inst, AuctionListing::new));

    public final UUID id;
    public final UUID sellerUUID;
    public final String sellerName;
    public final ItemStack stack;
    public final long startPrice;
    public final long durationMs;   // 出品時に指定した期間（ms）
    public final long endTimeMs;

    public long currentBid;
    public String topBidderName;
    public final List<BidEntry> bidHistory;

    public record BidEntry(String bidderName, long amount, long timestampMs) {}

    // 新規作成
    public AuctionListing(UUID sellerUUID, String sellerName, ItemStack stack,
                          long startPrice, long durationMs) {
        this.id            = UUID.randomUUID();
        this.sellerUUID    = sellerUUID;
        this.sellerName    = sellerName;
        this.stack         = stack.copy();
        this.startPrice    = startPrice;
        this.durationMs    = durationMs;
        this.endTimeMs     = System.currentTimeMillis() + durationMs;
        this.currentBid    = 0L;
        this.topBidderName = "";
        this.bidHistory    = new ArrayList<>();
    }

    // Codec デシリアライズ用
    public AuctionListing(UUID id, UUID sellerUUID, String sellerName, ItemStack stack,
                          long startPrice, long durationMs, long endTimeMs,
                          long currentBid, String topBidderName,
                          List<BidEntry> bidHistory) {
        this.id             = id;
        this.sellerUUID     = sellerUUID;
        this.sellerName     = sellerName;
        this.stack          = stack;
        this.startPrice     = startPrice;
        this.durationMs     = durationMs;
        this.endTimeMs      = endTimeMs;
        this.currentBid     = currentBid;
        this.topBidderName  = topBidderName;
        this.bidHistory     = bidHistory;
    }

    /** 入札。最低額 = currentBid+1（未入札時はstartPrice）。失敗時false。 */
    public boolean placeBid(String bidderName, long amount) {
        long minimum = currentBid > 0 ? currentBid + 1 : startPrice;
        if (amount < minimum) return false;
        currentBid     = amount;
        topBidderName  = bidderName;
        bidHistory.add(new BidEntry(bidderName, amount, System.currentTimeMillis()));
        return true;
    }

    public boolean isExpired() {
        return System.currentTimeMillis() >= endTimeMs;
    }

    public boolean hasBid() {
        return currentBid > 0;
    }
}
