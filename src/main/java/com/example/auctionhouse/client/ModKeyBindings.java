package com.example.auctionhouse.client;

import com.example.auctionhouse.AuctionHouseMod;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

/**
 * キー割当。キー設定画面で変更できる。
 * 初期キー: [N] オークションを開く
 */
public final class ModKeyBindings {

    public static final KeyMapping.Category CATEGORY =
        new KeyMapping.Category(Identifier.fromNamespaceAndPath(AuctionHouseMod.MOD_ID, "category"));

    /** オークション画面を開く（初期キー N） */
    public static final KeyMapping OPEN_AUCTION = new KeyMapping(
        "key.auctionhouse.open_auction",
        InputConstants.KEY_N,
        CATEGORY
    );

    private ModKeyBindings() {}

    public static void registerAll(RegisterKeyMappingsEvent event) {
        event.registerCategory(CATEGORY);
        event.register(OPEN_AUCTION);
    }
}
