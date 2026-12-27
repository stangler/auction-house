package com.example.auctionhouse.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

/**
 * 残高・初回ボーナス・未渡しアイテムキューを永続化する。
 * 元の MarketSavedData から出品リストを除いた経済部分のみ。
 */
public class EconomySavedData extends SavedData {

    private static final String NAME = "auctionhouse_economy";

    private final Map<UUID, Long> balances = new HashMap<>();
    private final Set<UUID> bonusReceived = new HashSet<>();

    /** オークションのハンマーを渡したプレイヤー（初回ボーナスとは別管理） */
    private final Set<UUID> hammerGiven = new HashSet<>();

    /** オフライン落札者・流札返却先へのアイテム未渡しキュー */
    private final Map<UUID, List<ItemStack>> pendingItems = new HashMap<>();

    @Override
    public CompoundTag save(CompoundTag tag) {
        CompoundTag balanceTag = new CompoundTag();
        balances.forEach((id, amount) -> balanceTag.putLong(id.toString(), amount));
        tag.put("balances", balanceTag);

        ListTag bonusList = new ListTag();
        for (UUID id : bonusReceived) {
            bonusList.add(StringTag.valueOf(id.toString()));
        }
        tag.put("bonusReceived", bonusList);

        ListTag hammerList = new ListTag();
        for (UUID id : hammerGiven) {
            hammerList.add(StringTag.valueOf(id.toString()));
        }
        tag.put("hammerGiven", hammerList);

        CompoundTag pendingTag = new CompoundTag();
        pendingItems.forEach((id, stacks) -> {
            ListTag stackList = new ListTag();
            for (ItemStack stack : stacks) {
                stackList.add(stack.save(new CompoundTag()));
            }
            pendingTag.put(id.toString(), stackList);
        });
        tag.put("pendingItems", pendingTag);
        return tag;
    }

    private static EconomySavedData load(CompoundTag tag) {
        EconomySavedData data = new EconomySavedData();

        CompoundTag balanceTag = tag.getCompound("balances");
        for (String key : balanceTag.getAllKeys()) {
            data.balances.put(UUID.fromString(key), balanceTag.getLong(key));
        }

        ListTag bonusList = tag.getList("bonusReceived", Tag.TAG_STRING);
        for (int i = 0; i < bonusList.size(); i++) {
            data.bonusReceived.add(UUID.fromString(bonusList.getString(i)));
        }

        // 旧バージョンのセーブには存在しない → 空扱い（既存プレイヤーにもハンマーが1回渡る）
        ListTag hammerList = tag.getList("hammerGiven", Tag.TAG_STRING);
        for (int i = 0; i < hammerList.size(); i++) {
            data.hammerGiven.add(UUID.fromString(hammerList.getString(i)));
        }

        CompoundTag pendingTag = tag.getCompound("pendingItems");
        for (String key : pendingTag.getAllKeys()) {
            ListTag stackList = pendingTag.getList(key, Tag.TAG_COMPOUND);
            List<ItemStack> stacks = new ArrayList<>();
            for (int i = 0; i < stackList.size(); i++) {
                stacks.add(ItemStack.of(stackList.getCompound(i)));
            }
            data.pendingItems.put(UUID.fromString(key), stacks);
        }
        return data;
    }

    public static EconomySavedData get(ServerLevel level) {
        return level.getServer()
            .overworld()
            .getDataStorage()
            .computeIfAbsent(EconomySavedData::load, EconomySavedData::new, NAME);
    }

    // ===== 手数料 =====

    /** 出品手数料：5%・最低$1（モブ出品者には適用しない） */
    public static long calcFee(long price) {
        return Math.max(1L, Math.round(price * 0.05));
    }

    // ===== 残高操作 =====

    public long getBalance(UUID playerId) {
        return balances.getOrDefault(playerId, 0L);
    }

    public void setBalance(UUID playerId, long amount) {
        balances.put(playerId, Math.max(0, amount));
        setDirty();
    }

    public void addBalance(UUID playerId, long amount) {
        setBalance(playerId, getBalance(playerId) + amount);
    }

    // ===== 初回ボーナス管理 =====

    public boolean hasReceivedBonus(UUID playerId) {
        return bonusReceived.contains(playerId);
    }

    public void markBonusReceived(UUID playerId) {
        bonusReceived.add(playerId);
        setDirty();
    }

    // ===== オークションのハンマー配布管理（初回ボーナスとは別フラグ） =====

    public boolean hasReceivedHammer(UUID playerId) {
        return hammerGiven.contains(playerId);
    }

    public void markHammerGiven(UUID playerId) {
        hammerGiven.add(playerId);
        setDirty();
    }

    // ===== 未渡しアイテムキュー =====

    /** オフライン落札者のアイテムをキューに追加 */
    public void addPendingItem(UUID playerId, ItemStack stack) {
        pendingItems.computeIfAbsent(playerId, k -> new ArrayList<>()).add(stack.copy());
        setDirty();
    }

    /** キューのアイテム一覧を取得（空ならemptyList） */
    public List<ItemStack> getPendingItems(UUID playerId) {
        return List.copyOf(pendingItems.getOrDefault(playerId, List.of()));
    }

    /** 配送完了後にキューをクリア */
    public void clearPendingItems(UUID playerId) {
        pendingItems.remove(playerId);
        setDirty();
    }
}
