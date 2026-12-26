package com.example.auctionhouse.market;

import com.example.auctionhouse.auction.AuctionListing;
import com.example.auctionhouse.auction.AuctionSavedData;
import com.example.auctionhouse.data.EconomySavedData;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.*;
import java.util.stream.Collectors;

public class MobBuyerScheduler {

    private static final long   MOB_INITIAL_BALANCE = 10_000L;
    private static final int    INTERVAL_TICKS      = 1200;   // 60秒（20tick/秒）
    private static final double BID_MAX_MULT        = 1.50;   // currentBid の最大150%

    private int tickCounter = 0;
    private final Random random = new Random();

    @SubscribeEvent
    public void onTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.level instanceof ServerLevel level)) return;
        if (!level.dimension().equals(ServerLevel.OVERWORLD)) return;

        tickCounter++;
        if (tickCounter < INTERVAL_TICKS) return;
        tickCounter = 0;

        EconomySavedData economy = EconomySavedData.get(level);
        AuctionSavedData auction = AuctionSavedData.get(level);

        initMobBalances(economy);
        doAuctionBid(economy, auction);
    }

    /** 未初期化モブに ¥10,000 付与 */
    private void initMobBalances(EconomySavedData economy) {
        for (String name : MobConstants.MOB_NAMES) {
            UUID uuid = MobConstants.mobUUID(name);
            if (economy.getBalance(uuid) == 0L) {
                economy.setBalance(uuid, MOB_INITIAL_BALANCE);
            }
        }
    }

    /** ランダムな1件に入札。出品者・最高入札者・残高不足のモブは除外。 */
    private void doAuctionBid(EconomySavedData economy, AuctionSavedData auction) {
        List<AuctionListing> active = auction.getAll().stream()
            .filter(l -> !l.isExpired())
            .collect(Collectors.toList());
        if (active.isEmpty()) return;

        AuctionListing target = active.get(random.nextInt(active.size()));

        long minimum = target.currentBid > 0 ? target.currentBid + 1 : target.startPrice;
        long maxBid  = (long)((target.currentBid > 0 ? target.currentBid : target.startPrice)
- BID_MAX_MULT);
        if (maxBid < minimum) return;

        long bidAmount = minimum + (maxBid > minimum
            ? (long)(random.nextDouble() * (maxBid - minimum))
            : 0L);

        List<String> candidates = Arrays.stream(MobConstants.MOB_NAMES)
            .filter(name -> !name.equals(target.sellerName))
            .filter(name -> !name.equals(target.topBidderName))
            .filter(name -> economy.getBalance(MobConstants.mobUUID(name)) >= bidAmount)
            .collect(Collectors.toList());
        if (candidates.isEmpty()) return;

        String mobName = candidates.get(random.nextInt(candidates.size()));
        auction.placeBid(target.id, mobName, bidAmount);
    }
}
