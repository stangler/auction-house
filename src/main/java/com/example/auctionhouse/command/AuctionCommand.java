package com.example.auctionhouse.command;

import com.example.auctionhouse.auction.AuctionSavedData;
import com.example.auctionhouse.data.EconomySavedData;
import com.example.auctionhouse.network.ModNetwork;
import com.example.auctionhouse.network.payload.OpenAuctionPayload;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

public class AuctionCommand {

    /**
     * オークション画面を開く共通処理。
     * /auction open・オークションのハンマーの右クリック・キー入力（C→S要求）のすべてがここを通る。
     */
    public static void openAuction(ServerPlayer sp) {
        PacketDistributor.sendToPlayer(sp, new OpenAuctionPayload());

        AuctionSavedData auctionData = AuctionSavedData.get(sp.level());
        EconomySavedData economyData = EconomySavedData.get(sp.level());
        ModNetwork.syncAuctionToPlayer(sp, auctionData, economyData);
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("auction")

            // /auction open
            .then(Commands.literal("open")
                .executes(ctx -> {
                    if (!(ctx.getSource().getEntity() instanceof ServerPlayer sp)) return 0;
                    openAuction(sp);
                    return 1;
                })
            )
        );
    }
}
