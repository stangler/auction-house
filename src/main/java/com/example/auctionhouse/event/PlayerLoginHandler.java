package com.example.auctionhouse.event;

import com.example.auctionhouse.AuctionHouseMod;
import com.example.auctionhouse.ModItems;
import com.example.auctionhouse.data.EconomySavedData;
import com.example.auctionhouse.util.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.List;

public class PlayerLoginHandler {

    private static final long INITIAL_BONUS = 1_000L;

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;

        EconomySavedData data = EconomySavedData.get(sp.level());

        // 初回のみボーナス付与
        if (!data.hasReceivedBonus(sp.getUUID())) {
            data.markBonusReceived(sp.getUUID());
            data.addBalance(sp.getUUID(), INITIAL_BONUS);
            sp.sendSystemMessage(I18n.tr("message.auctionhouse.welcome", I18n.amount(INITIAL_BONUS)));
            AuctionHouseMod.LOGGER.info("[AuctionHouse] 初回ボーナス付与: {}", sp.getName().getString());
        }

        // オークションのハンマー初回配布（ボーナスとは別フラグで管理。既存ワールドのプレイヤーにも1回だけ渡る）
        if (!data.hasReceivedHammer(sp.getUUID())) {
            data.markHammerGiven(sp.getUUID());
            ItemStack hammer = new ItemStack(ModItems.AUCTION_HAMMER.get());
            if (!sp.getInventory().add(hammer)) {
                ItemEntity drop = new ItemEntity(sp.level(), sp.getX(), sp.getY(), sp.getZ(), hammer);
                drop.setPickUpDelay(0);
                sp.level().addFreshEntity(drop);
            }
            sp.sendSystemMessage(I18n.tr("message.auctionhouse.hammer_given",
                Component.keybind("key.auctionhouse.open_auction")));
            AuctionHouseMod.LOGGER.info("[AuctionHouse] オークションのハンマー配布: {}", sp.getName().getString());
        }

        // 未渡しアイテムの配送
        List<ItemStack> pending = data.getPendingItems(sp.getUUID());
        if (!pending.isEmpty()) {
            int delivered = 0;
            for (ItemStack stack : pending) {
                if (!sp.getInventory().add(stack.copy())) {
                    sp.drop(stack.copy(), false);
                }
                delivered++;
            }
            data.clearPendingItems(sp.getUUID());
            sp.sendSystemMessage(I18n.tr("message.auctionhouse.pending", delivered));
            AuctionHouseMod.LOGGER.info(
                "[AuctionHouse] 未渡しアイテム配送: {} → {}件",
                sp.getName().getString(), delivered);
        }
    }
}
