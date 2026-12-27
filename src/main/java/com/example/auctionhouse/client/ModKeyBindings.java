package com.example.auctionhouse.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.KeyConflictContext;

/**
 * キー割当。キー設定画面で変更できる。
 * 初期キー: [N] オークションを開く
 */
public final class ModKeyBindings {

    /** カテゴリ（key.categories.auctionhouse） */
    public static final String CATEGORY = "key.categories.auctionhouse";

    /** オークション画面を開く（初期キー N） */
    public static final KeyMapping OPEN_AUCTION = new KeyMapping(
        "key.auctionhouse.open_auction",
        KeyConflictContext.IN_GAME,
        InputConstants.Type.KEYSYM,
        InputConstants.KEY_N,
        CATEGORY
    );

    private ModKeyBindings() {}
}
