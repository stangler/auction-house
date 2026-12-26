package com.example.auctionhouse.command;

import com.example.auctionhouse.auction.AuctionSavedData;
import com.example.auctionhouse.data.EconomySavedData;
import com.example.auctionhouse.network.ModNetwork;
import com.example.auctionhouse.network.payload.OpenAuctionPayload;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

public class AuctionCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("auction")

            // /auction open
            .then(Commands.literal("open")
                .executes(ctx -> {
                    if (!(ctx.getSource().getEntity() instanceof ServerPlayer sp)) return 0;

                    ModNetwork.sendToPlayer(sp, new OpenAuctionPayload());

                    AuctionSavedData auctionData = AuctionSavedData.get(sp.serverLevel());
                    EconomySavedData economyData = EconomySavedData.get(sp.serverLevel());
                    ModNetwork.syncAuctionToPlayer(sp, auctionData, economyData);

                    return 1;
                })
            )
        );
    }
}
