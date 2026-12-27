package com.example.auctionhouse.network.payload;

import net.minecraft.network.FriendlyByteBuf;

/**
 * C→S: キー入力などでオークション画面を開く要求。
 * サーバー側で /auction open と同じ処理（OpenAuctionPayload 送信 + 同期）を行う。
 */
public record RequestOpenAuctionPayload() {

    public void encode(FriendlyByteBuf buf) {
    }

    public static RequestOpenAuctionPayload decode(FriendlyByteBuf buf) {
        return new RequestOpenAuctionPayload();
    }
}
