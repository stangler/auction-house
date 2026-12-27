package com.example.auctionhouse.market;

import com.example.auctionhouse.AuctionHouseMod;
import com.example.auctionhouse.auction.AuctionListing;
import com.example.auctionhouse.auction.AuctionSavedData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;

import java.util.List;

@EventBusSubscriber(modid = AuctionHouseMod.MOD_ID)
public class MobListingGenerator {

    private static final long AUCTION_DURATION_MS = 3 * 60 * 1000L;

    private static List<MobListing> getAuctionListings() {
        return List.of(
            new MobListing("steve",     new ItemStack(Items.NETHERITE_INGOT),  500),
            new MobListing("alex",      new ItemStack(Items.ELYTRA),          2000),
            new MobListing("villager_a", new ItemStack(Items.DIAMOND_SWORD),   300),
            new MobListing("villager_b", new ItemStack(Items.SHULKER_BOX),     200)
        );
    }

    @SubscribeEvent
    public static void onWorldLoad(LevelEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!level.dimension().equals(ServerLevel.OVERWORLD)) return;

        AuctionSavedData auctionData = AuctionSavedData.get(level);
        boolean hasActiveAuction = auctionData.getAll().stream().anyMatch(l -> !l.isExpired());
        if (!hasActiveAuction) {
            List<MobListing> auction = getAuctionListings();
            addAuctionListings(auctionData, auction);
            AuctionHouseMod.LOGGER.info("AuctionHouse: オークション初期出品 {}件登録",
                auction.size());
        }
    }

    /**
     * アクティブなモブ出品が目標数を下回っていたら補充する。
     * AuctionTickHandler の落札/流札処理後に呼ばれる。
     */
    public static void replenishAuctionIfNeeded(AuctionSavedData auctionData) {
        List<MobListing> auctionListings = getAuctionListings();
        long activeMobCount = auctionData.getAll().stream()
            .filter(l -> !l.isExpired())
            .filter(l -> MobConstants.mobUUID(l.sellerName).equals(l.sellerUUID))
            .count();

        int needed = auctionListings.size() - (int) activeMobCount;
        if (needed <= 0) return;

        List<MobListing> toAdd = auctionListings.subList(0, Math.min(needed, auctionListings.size()));
        addAuctionListings(auctionData, toAdd);
        AuctionHouseMod.LOGGER.info("AuctionHouse: オークション自動再出品 {}件補充 (アクティブ残: {})",
            toAdd.size(), activeMobCount);
    }

    private static void addAuctionListings(AuctionSavedData data, List<MobListing> templates) {
        for (MobListing t : templates) {
            data.addListing(new AuctionListing(
                MobConstants.mobUUID(t.sellerName()), t.sellerName(), t.item(),
                t.price(), AUCTION_DURATION_MS));
        }
    }

    record MobListing(String sellerName, ItemStack item, long price) {}
}
