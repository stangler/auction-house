package com.example.auctionhouse.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.*;

/**
 * 残高・初回ボーナス・未渡しアイテムキューを永続化する。
 * 元の MarketSavedData から出品リストを除いた経済部分のみ。
 */
public class EconomySavedData extends SavedData {

    private static final Codec<Map<UUID, Long>> BALANCES_CODEC =
        Codec.unboundedMap(Codec.STRING.xmap(UUID::fromString, UUID::toString), Codec.LONG);

    private static final Codec<List<ItemStack>> ITEM_LIST_CODEC = ItemStack.CODEC.listOf();

    private static final Codec<Map<UUID, List<ItemStack>>> PENDING_CODEC =
        Codec.unboundedMap(Codec.STRING.xmap(UUID::fromString, UUID::toString), ITEM_LIST_CODEC);

    private static final Codec<EconomySavedData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
        BALANCES_CODEC.fieldOf("balances").forGetter(data -> data.balances),
        Codec.STRING.xmap(UUID::fromString, UUID::toString)
            .listOf().fieldOf("bonusReceived").forGetter(data -> new ArrayList<>(data.bonusReceived)),
        PENDING_CODEC.fieldOf("pendingItems").forGetter(data -> data.pendingItems),
        Codec.STRING.xmap(UUID::fromString, UUID::toString)
            .listOf().optionalFieldOf("hammerGiven", List.of()).forGetter(data ->
                new ArrayList<>(data.hammerGiven))
    ).apply(inst, EconomySavedData::fromParts));

    public static final SavedDataType<EconomySavedData> TYPE = new SavedDataType<>(
        Identifier.fromNamespaceAndPath("auctionhouse", "economy"),
        EconomySavedData::new,
        CODEC,
        null
    );

    /** Codec デシリアライズ用 */
    private static EconomySavedData fromParts(Map<UUID, Long> balances,
                                              List<UUID> bonusReceived,
                                              Map<UUID, List<ItemStack>> pendingItems,
                                              List<UUID> hammerGiven) {
        EconomySavedData data = new EconomySavedData();
        data.balances.putAll(balances);
        data.bonusReceived.addAll(bonusReceived);
        data.pendingItems.putAll(pendingItems);
        data.hammerGiven.addAll(hammerGiven);
        return data;
    }

    private final Map<UUID, Long> balances = new HashMap<>();
    private final Set<UUID> bonusReceived = new HashSet<>();

    /** オークションのハンマーを渡したプレイヤー（初回ボーナスとは別管理） */
    private final Set<UUID> hammerGiven = new HashSet<>();

    /** オフライン落札者・流札返却先へのアイテム未渡しキュー */
    private final Map<UUID, List<ItemStack>> pendingItems = new HashMap<>();

    public static EconomySavedData get(ServerLevel level) {
        return level.getServer()
            .overworld()
            .getDataStorage()
            .computeIfAbsent(TYPE);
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
