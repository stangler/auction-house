package com.example.auctionhouse.item;

import com.example.auctionhouse.command.AuctionCommand;
import com.example.auctionhouse.util.I18n;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * オークションのハンマー: 右クリックでオークション画面を開く。
 * 開く処理は /auction open と同じ（OpenAuctionPayload 送信 + 同期）。
 * 右クリックしても消費しない。
 */
public class AuctionHammerItem extends Item {

    public AuctionHammerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            AuctionCommand.openAuction(sp);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack itemStack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> builder, TooltipFlag tooltipFlag) {
        builder.accept(I18n.tr("tooltip.auctionhouse.auction_hammer.1").withStyle(ChatFormatting.GRAY));
        builder.accept(I18n.tr("tooltip.auctionhouse.auction_hammer.2",
            Component.keybind("key.auctionhouse.open_auction")).withStyle(ChatFormatting.DARK_GRAY));
    }
}
