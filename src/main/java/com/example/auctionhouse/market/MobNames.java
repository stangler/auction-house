package com.example.auctionhouse.market;

import com.example.auctionhouse.util.I18n;
import net.minecraft.network.chat.Component;

/**
 * NPC 内部IDを翻訳 Component に変換する。
 * プレイヤー名は literal のまま返す。
 */
public final class MobNames {

    private MobNames() {}

    private static final String PREFIX = "mob.auctionhouse.";

    public static Component display(String name) {
        if (name == null || name.isEmpty()) return Component.empty();
        if (MobConstants.isMobId(name)) {
            return I18n.tr(PREFIX + name);
        }
        return Component.literal(name);
    }
}
