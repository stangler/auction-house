package com.example.auctionhouse.network.payload;

import com.example.auctionhouse.AuctionHouseMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * C→S: キー入力などでオークション画面を開く要求。
 * サーバー側で /auction open と同じ処理（OpenAuctionPayload 送信 + 同期）を行う。
 */
public record RequestOpenAuctionPayload() implements CustomPacketPayload {

    public static final Identifier ID_LOC =
        Identifier.fromNamespaceAndPath(AuctionHouseMod.MOD_ID, "request_open_auction");

    public static final CustomPacketPayload.Type<RequestOpenAuctionPayload> TYPE =
        new CustomPacketPayload.Type<>(ID_LOC);

    public static final StreamCodec<FriendlyByteBuf, RequestOpenAuctionPayload> STREAM_CODEC =
        StreamCodec.unit(new RequestOpenAuctionPayload());

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
