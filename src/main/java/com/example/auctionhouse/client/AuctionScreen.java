package com.example.auctionhouse.client;

import com.example.auctionhouse.network.payload.BidPayload;
import com.example.auctionhouse.network.payload.CancelAuctionPayload;
import com.example.auctionhouse.network.payload.SellAuctionPayload;
import com.example.auctionhouse.network.payload.SyncAuctionPayload;
import com.example.auctionhouse.util.I18n;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class AuctionScreen extends Screen {

    private static final String K = "screen.auctionhouse.";

    private List<SyncAuctionPayload.AuctionDto> listings = new ArrayList<>();
    private long balance = 0;

    // ── タブ ────────────────────────────────────────────
    private static final int TAB_LIST = 0;
    private static final int TAB_SELL = 1;
    private int currentTab = TAB_LIST;

    // ── 一覧タブ ─────────────────────────────────────────
    private int selectedRow = -1;
    private int scrollOffset = 0;
    private static final int MAX_ROWS = 7;
    private static final int ROW_HEIGHT = 20;

    private EditBox bidBox;
    private Button bidButton;
    private Button scrollUpBtn;
    private Button scrollDownBtn;

    // ── 出品タブ ─────────────────────────────────────────
    private EditBox sellPriceBox;
    private Button sellButton;
    private Button btnDur3min;
    private Button btnDur30min;
    private Button btnDur1hour;
    private long selectedDuration = SellAuctionPayload.DURATION_3MIN;

    // ── 共通 ─────────────────────────────────────────────
    private Component statusMessage = Component.empty();
    private int statusColor = 0xFFFFFFFF;
    private int statusTimer = 0;

    public AuctionScreen() {
        super(Component.translatable(K + "title"));
    }

    // =====================================================
    // init
    // =====================================================
    @Override
    protected void init() {
        super.init();

        int w = this.width;
        int h = this.height;
        int panelW = Math.min(520, w - 40);
        int panelX = (w - panelW) / 2;

        initListTab(panelX, panelW, h);
        initSellTab(panelX, panelW, h);
        applyTabVisibility();
    }

    private void initListTab(int panelX, int panelW, int h) {
        bidBox = new EditBox(this.font,
            panelX + 90, h - 52, 130, 18,
            Component.translatable(K + "bid_label"));
        bidBox.setMaxLength(12);
        bidBox.setHint(Component.translatable(K + "bid_hint"));
        bidBox.setFilter(s -> s.isEmpty() || s.matches("\\d+"));
        this.addRenderableWidget(bidBox);

        bidButton = Button.builder(
            Component.translatable(K + "bid_button"),
            btn -> doPlaceBid()
        ).bounds(panelX + 228, h - 54, 80, 20).build();
        this.addRenderableWidget(bidButton);

        scrollUpBtn = Button.builder(Component.literal("▲"),
            btn -> scrollOffset = Math.max(0, scrollOffset - 1))
            .bounds(panelX + panelW - 20, getListY() - 2, 18, 18).build();
        this.addRenderableWidget(scrollUpBtn);

        scrollDownBtn = Button.builder(Component.literal("▼"),
            btn -> scrollOffset = Math.min(
                Math.max(0, listings.size() - rowsVisible()), scrollOffset + 1))
            .bounds(panelX + panelW - 20, getListY() + 18, 18, 18).build();
        this.addRenderableWidget(scrollDownBtn);
    }

    private void initSellTab(int panelX, int panelW, int h) {
        int centerX = panelX + panelW / 2;
        int baseY   = 92;

        // 開始価格入力
        sellPriceBox = new EditBox(this.font,
            centerX - 80, baseY, 160, 18,
            Component.translatable(K + "sell_price_label"));
        sellPriceBox.setMaxLength(12);
        sellPriceBox.setHint(Component.translatable(K + "sell_price_hint"));
        sellPriceBox.setFilter(s -> s.isEmpty() || s.matches("\\d+"));
        this.addRenderableWidget(sellPriceBox);

        // 期間選択ボタン（3個横並び）
        int bw = 60;
        int bh = 18;
        int bGap = 6;
        int totalBw = bw * 3 + bGap * 2;
        int bStartX = centerX - totalBw / 2;
        int bY = baseY + 32;

        btnDur3min = Button.builder(
            Component.translatable(K + "duration.3min"),
            btn -> selectDuration(SellAuctionPayload.DURATION_3MIN))
            .bounds(bStartX, bY, bw, bh).build();
        this.addRenderableWidget(btnDur3min);

        btnDur30min = Button.builder(
            Component.translatable(K + "duration.30min"),
            btn -> selectDuration(SellAuctionPayload.DURATION_30MIN))
            .bounds(bStartX + bw + bGap, bY, bw, bh).build();
        this.addRenderableWidget(btnDur30min);

        btnDur1hour = Button.builder(
            Component.translatable(K + "duration.1hour"),
            btn -> selectDuration(SellAuctionPayload.DURATION_1HOUR))
            .bounds(bStartX + (bw + bGap) * 2, bY, bw, bh).build();
        this.addRenderableWidget(btnDur1hour);

        // 出品ボタン
        sellButton = Button.builder(
            Component.translatable(K + "sell_button"),
            btn -> doSellAuction())
            .bounds(centerX - 50, bY + 28, 100, 20).build();
        this.addRenderableWidget(sellButton);

        updateDurationButtons();
    }

    // ── タブ切り替えヘルパー ───────────────────────────────
    private void selectTab(int tab) {
        currentTab = tab;
        applyTabVisibility();
    }

    private void applyTabVisibility() {
        boolean list = (currentTab == TAB_LIST);
        boolean sell = (currentTab == TAB_SELL);

        bidBox.visible       = list;
        bidButton.visible    = list;
        scrollUpBtn.visible  = list;
        scrollDownBtn.visible = list;

        sellPriceBox.visible  = sell;
        sellButton.visible    = sell;
        btnDur3min.visible    = sell;
        btnDur30min.visible   = sell;
        btnDur1hour.visible   = sell;
    }

    // ── 期間選択 ─────────────────────────────────────────
    private void selectDuration(long ms) {
        selectedDuration = ms;
        updateDurationButtons();
    }

    private void updateDurationButtons() {
        btnDur3min.setMessage(durationButtonLabel(
            Component.translatable(K + "duration.3min"), selectedDuration == SellAuctionPayload.DURATION_3MIN));
        btnDur30min.setMessage(durationButtonLabel(
            Component.translatable(K + "duration.30min"), selectedDuration == SellAuctionPayload.DURATION_30MIN));
        btnDur1hour.setMessage(durationButtonLabel(
            Component.translatable(K + "duration.1hour"), selectedDuration == SellAuctionPayload.DURATION_1HOUR));
    }

    private Component durationButtonLabel(Component base, boolean selected) {
        return selected
            ? Component.literal("§a§l▶").append(base)
            : base;
    }

    // ── 自分の出品判定（sellerId の UUID 一致）───────────────
    private UUID getLocalPlayerId() {
        if (this.minecraft != null && this.minecraft.player != null) {
            return this.minecraft.player.getUUID();
        }
        return null;
    }

    private boolean isOwnListing(SyncAuctionPayload.AuctionDto dto) {
        UUID id = getLocalPlayerId();
        return id != null && id.equals(dto.sellerId());
    }

    // =====================================================
    // render (NeoForge 26.x: GuiGraphicsExtractor)
    // =====================================================
    @Override
    public void extractBackground(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
        gfx.fill(0, 0, this.width, this.height, 0xC0101018);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float delta) {
        this.extractBackground(gfx, mouseX, mouseY, delta);

        int w      = this.width;
        int h      = this.height;
        int panelW = Math.min(520, w - 40);
        int panelX = (w - panelW) / 2;
        int panelY = 20;

        // タイトル・残高
        gfx.centeredText(this.font, Component.translatable(K + "title"), w / 2, panelY, 0xFFFFDD44);
        gfx.text(this.font,
            Component.translatable(K + "balance", I18n.amount(balance)), panelX, panelY, 0xFF00FF88);

        // ── タブ描画 ──────────────────────────────────────
        renderTabs(gfx, panelX, panelW, panelY + 12);

        if (currentTab == TAB_LIST) {
            renderListTab(gfx, mouseX, mouseY, panelX, panelW, panelY, h);
        } else {
            renderSellTab(gfx, panelX, panelW);
        }

        // ステータスメッセージ
        if (statusTimer > 0) {
            statusTimer--;
            int alpha = Math.min(255, statusTimer * 8);
            int col   = (statusColor & 0x00FFFFFF) | (alpha << 24);
            if (alpha >= 4) gfx.centeredText(this.font, statusMessage, w / 2, h - 18, col);
        }

        super.extractRenderState(gfx, mouseX, mouseY, delta);

        if (currentTab == TAB_LIST) {
            renderBidHistoryTooltip(gfx, mouseX, mouseY);
        }
    }

    private void renderTabs(GuiGraphicsExtractor gfx, int panelX, int panelW, int y) {
        int tabW = 88;
        int tabH = 14;

        // 一覧タブ
        boolean listSel = (currentTab == TAB_LIST);
        gfx.fill(panelX, y, panelX + tabW, y + tabH,
            listSel ? 0xFF334466 : 0xFF222233);
        gfx.centeredText(this.font, Component.translatable(K + "tab.list"),
            panelX + tabW / 2, y + 3, listSel ? 0xFFFFFFFF : 0xFF888888);

        // 出品タブ
        boolean sellSel = (currentTab == TAB_SELL);
        gfx.fill(panelX + tabW + 2, y, panelX + tabW * 2 + 2, y + tabH,
            sellSel ? 0xFF334466 : 0xFF222233);
        gfx.centeredText(this.font, Component.translatable(K + "tab.sell"),
            panelX + tabW + 2 + tabW / 2, y + 3, sellSel ? 0xFFFFFFFF : 0xFF888888);
    }

    private void renderListTab(GuiGraphicsExtractor gfx, int mouseX, int mouseY,
                                int panelX, int panelW, int panelY, int h) {
        int listY  = getListY();
        int tableW = panelW - 22;

        // ヘッダー行
        int headerY = panelY + 28;
        gfx.fill(panelX, headerY, panelX + tableW, headerY + 15, 0xFF444466);
        gfx.text(this.font, Component.translatable(K + "col.seller"),      col(panelX, 0), headerY + 4, 0xFFCCCCFF);
        gfx.text(this.font, Component.translatable(K + "col.item"),        col(panelX, 1), headerY + 4, 0xFFCCCCFF);
        gfx.text(this.font, Component.translatable(K + "col.current_bid"), col(panelX, 2), headerY + 4, 0xFFCCCCFF);
        gfx.text(this.font, Component.translatable(K + "col.time_left"),   col(panelX, 3), headerY + 4, 0xFFCCCCFF);
        if (listWidth() >= 300) gfx.text(this.font, Component.translatable(K + "col.duration"), col(panelX, 4), headerY + 4, 0xFFCCCCFF);

        // 出品一覧
        int end = Math.min(scrollOffset + rowsVisible(), listings.size());
        for (int i = scrollOffset; i < end; i++) {
            var dto  = listings.get(i);
            int rowY = listY + (i - scrollOffset) * ROW_HEIGHT;
            boolean isSelected = (i == selectedRow);
            boolean isOwn      = isOwnListing(dto);

            int rowBg = isSelected ? 0xFF223355
                : (i % 2 == 0 ? 0xFF1E1E2E : 0xFF252535);
            gfx.fill(panelX, rowY, panelX + tableW, rowY + ROW_HEIGHT - 1, rowBg);
            if (isSelected) {
                gfx.fill(panelX, rowY, panelX + tableW, rowY + 1, 0xFF5577AA);
                gfx.fill(panelX, rowY + ROW_HEIGHT - 2, panelX + tableW, rowY + ROW_HEIGHT - 1, 0xFF5577AA);
            }

            gfx.text(this.font, fit(dto.sellerNameComponent().getString(), col(panelX, 1) - col(panelX, 0) - 4), col(panelX, 0), rowY + 6, 0xFFCCCCCC);

            ItemStack icon = makeIconStack(dto.itemId(), dto.itemCount());
            gfx.item(icon, col(panelX, 1), rowY + 2);
            gfx.text(this.font, fit(dto.itemNameComponent().getString(), col(panelX, 2) - col(panelX, 1) - 24), col(panelX, 1) + 20, rowY + 6, 0xFFFFFFFF);

            if (dto.currentBid() > 0) {
                gfx.text(this.font,
                    Component.literal("$" + I18n.amount(dto.currentBid())),
                    col(panelX, 2), rowY + 6, 0xFFFFDD44);
            } else {
                gfx.text(this.font,
                    Component.literal("$" + I18n.amount(dto.startPrice()) + " ~"),
                    col(panelX, 2), rowY + 6, 0xFF888855);
            }

            long secs     = dto.remainingSecs();
            Component timeStr = formatTime(secs);
            int timeColor  = secs <= 60 ? 0xFFFF4444 : secs <= 300 ? 0xFFFF8833 : 0xFF88CCFF;
            gfx.text(this.font, timeStr, col(panelX, 3), rowY + 6, timeColor);

            // 出品期間
            if (listWidth() >= 300) gfx.text(this.font,
                formatDuration(dto.durationMs()), col(panelX, 4), rowY + 6, 0xFFAA88CC);

            // 自分の出品 → 取消ボタン（入札ありの場合はグレーアウト）
            // 他人の出品 → 入札ボタン
            int btnX = panelX + tableW - 44;
            boolean hov = mouseX >= btnX && mouseX <= btnX + 42
                       && mouseY >= rowY && mouseY <= rowY + ROW_HEIGHT - 1;

            if (isOwn) {
                boolean hasBid = dto.currentBid() > 0;
                if (hasBid) {
                    // 入札済み → グレー（取消不可を視覚的に表現）
                    gfx.fill(btnX, rowY + 2, btnX + 42, rowY + ROW_HEIGHT - 3, 0xFF333333);
                    gfx.centeredText(this.font, Component.translatable(K + "btn.cannot_cancel"), btnX + 21, rowY + 6, 0xFF666666);
                } else {
                    // 取消可能 → 赤系
                    gfx.fill(btnX, rowY + 2, btnX + 42, rowY + ROW_HEIGHT - 3,
                        hov ? 0xFF550000 : 0xFF330000);
                    gfx.centeredText(this.font, Component.translatable(K + "btn.cancel"),
                        btnX + 21, rowY + 6, hov ? 0xFFFF8888 : 0xFFCC4444);
                }
            } else {
                // 入札ボタン（青系）
                gfx.fill(btnX, rowY + 2, btnX + 42, rowY + ROW_HEIGHT - 3,
                    hov ? 0xFF004488 : 0xFF002244);
                gfx.centeredText(this.font, Component.translatable(K + "btn.bid"),
                    btnX + 21, rowY + 6, hov ? 0xFF88DDFF : 0xFF4499CC);
            }
        }

        if (listings.isEmpty()) {
            gfx.centeredText(this.font,
                Component.translatable(K + "empty"), this.width / 2, listY + 30, 0xFF888888);
        }

        // 入札エリア
        int areaY = h - 82;
        gfx.fill(panelX, areaY, panelX + panelW, h - 26, 0xFF1A1A33);
        gfx.fill(panelX, areaY, panelX + panelW, areaY + 1, 0xFF445588);

        if (selectedRow >= 0 && selectedRow < listings.size()) {
            var sel = listings.get(selectedRow);
            gfx.text(this.font,
                Component.translatable(K + "selected",
                    truncate(sel.itemNameComponent().getString(), 20),
                    I18n.amount(sel.minimumBid())),
                panelX + 4, areaY + 5, 0xFFAAAAFF);
            if (!sel.topBidderComponent().getString().isEmpty()) {
                gfx.text(this.font,
                    Component.translatable(K + "top_bidder", sel.topBidderComponent()),
                    panelX + 4, areaY + 16, 0xFFFF8844);
            }
        } else {
            gfx.text(this.font,
                Component.translatable(K + "select_prompt"),
                panelX + 4, areaY + 10, 0xFF666688);
        }

        gfx.text(this.font, Component.translatable(K + "bid_amount"), panelX + 4, h - 46, 0xFFCCCCCC);
    }

    private void renderSellTab(GuiGraphicsExtractor gfx, int panelX, int panelW) {
        int centerX = panelX + panelW / 2;
        int baseY   = 56;

        // パネル背景
        gfx.fill(panelX, baseY, panelX + panelW, baseY + 140, 0xFF1A1A33);
        gfx.fill(panelX, baseY, panelX + panelW, baseY + 1, 0xFF445588);

        // 手持ちアイテムプレビュー
        var held = this.minecraft.player != null ? this.minecraft.player.getMainHandItem() : ItemStack.EMPTY;
        int previewX = centerX - 8;
        int previewY = baseY + 8;
        if (!held.isEmpty()) {
            gfx.item(held, previewX, previewY);
            gfx.centeredText(this.font,
                held.getHoverName(),
                centerX, previewY + 18, 0xFFFFFFFF);
        } else {
            gfx.centeredText(this.font,
                Component.translatable(K + "hold_item"),
                centerX, previewY + 4, 0xFFFF6666);
        }

        // ラベル類（開始価格は入力時に手数料プレビューを inline 表示）
        Component feeStr = feePreviewText(sellPriceBox.getValue());
        Component priceLabel = feeStr == null
            ? Component.translatable(K + "start_price")
            : Component.translatable(K + "start_price").append("  →  ").append(feeStr);
        int priceColor    = feeStr == null ? 0xFFCCCCCC : 0xFFFFAA44;
        gfx.centeredText(this.font, priceLabel, centerX, baseY + 58, priceColor);
        gfx.centeredText(this.font, Component.translatable(K + "duration"), centerX, baseY + 86, 0xFFCCCCCC);
    }

    // =====================================================
    // 入札履歴ツールチップ
    // =====================================================
    private void renderBidHistoryTooltip(GuiGraphicsExtractor gfx, int mouseX, int mouseY) {
        int w      = this.width;
        int panelW = Math.min(520, w - 40);
        int panelX = (w - panelW) / 2;
        int tableW = panelW - 22;
        int listY  = getListY();

        int hoveredRow = -1;
        int end = Math.min(scrollOffset + rowsVisible(), listings.size());
        for (int i = scrollOffset; i < end; i++) {
            int rowY = listY + (i - scrollOffset) * ROW_HEIGHT;
            if (mouseY >= rowY && mouseY < rowY + ROW_HEIGHT
             && mouseX >= panelX && mouseX < panelX + tableW - 44) {
                hoveredRow = i;
                break;
            }
        }
        if (hoveredRow < 0) return;

        var dto     = listings.get(hoveredRow);
        var history = dto.bidHistory();

        int lineH      = 11;
        int padding    = 5;
        int tipW       = 220;
        int entryCount = history.isEmpty() ? 1 : Math.min(5, history.size());
        int tipH       = padding * 2 + lineH + entryCount * lineH + 2;

        int tipX = mouseX + 10;
        if (tipX + tipW > w - 4) tipX = mouseX - tipW - 10;
        int tipY = mouseY - tipH / 2;
        tipY = Math.max(4, Math.min(tipY, this.height - tipH - 4));

        gfx.fill(tipX - 1, tipY - 1, tipX + tipW + 1, tipY + tipH + 1, 0xFF445566);
        gfx.fill(tipX,     tipY,     tipX + tipW,     tipY + tipH,     0xF0090E18);

        gfx.text(this.font, Component.translatable(K + "history.title"), tipX + padding, tipY + padding, 0xFFAAAAFF);

        int yBase = tipY + padding + lineH + 2;
        if (history.isEmpty()) {
            gfx.text(this.font, Component.translatable(K + "history.none"), tipX + padding, yBase, 0xFF555577);
        } else {
            int startIdx = Math.max(0, history.size() - 5);
            int dispIdx  = 0;
            for (int j = history.size() - 1; j >= startIdx; j--, dispIdx++) {
                var entry   = history.get(j);
                long agoSecs = (System.currentTimeMillis() - entry.timestampMs()) / 1000;
                Component line = Component.literal(entry.bidderComponent().getString()
                    + "  $" + I18n.amount(entry.amount())
                    + "  ").append(formatAgo(agoSecs));
                int color = (dispIdx == 0) ? 0xFFFFDD44 : 0xFF999999;
                gfx.text(this.font, truncate(line.getString(), 24),
                    tipX + padding, yBase + dispIdx * lineH, color);
            }
        }
    }

    // =====================================================
    // アクション
    // =====================================================
    private void doPlaceBid() {
        if (selectedRow < 0 || selectedRow >= listings.size()) {
            showStatus(Component.translatable(K + "status.select_listing"), 0xFFFF8888);
            return;
        }
        String txt = bidBox.getValue().trim();
        if (txt.isEmpty()) { showStatus(Component.translatable(K + "status.enter_bid"), 0xFFFF8888); return; }
        long amount;
        try {
            amount = Long.parseLong(txt);
        } catch (NumberFormatException e) {
            showStatus(Component.translatable(K + "status.invalid_amount"), 0xFFFF8888);
            return;
        }
        var dto = listings.get(selectedRow);
        if (amount < dto.minimumBid()) {
            showStatus(Component.translatable(K + "status.min_bid", I18n.amount(dto.minimumBid())), 0xFFFF8844);
            return;
        }
        if (amount > balance) {
            showStatus(Component.translatable(K + "status.insufficient", I18n.amount(balance)), 0xFFFF4444);
            return;
        }
        ClientPacketDistributor.sendToServer(new BidPayload(dto.listingId(), amount));
        showStatus(Component.translatable(K + "status.bid_sent", I18n.amount(amount)), 0xFF44FF88);
        bidBox.setValue("");
    }

    private void doSellAuction() {
        if (this.minecraft == null || this.minecraft.player == null) return;

        var held = this.minecraft.player.getMainHandItem();
        if (held.isEmpty()) {
            showStatus(Component.translatable(K + "status.hold_item"), 0xFFFF8888);
            return;
        }

        String txt = sellPriceBox.getValue().trim();
        if (txt.isEmpty()) { showStatus(Component.translatable(K + "status.enter_start_price"), 0xFFFF8888); return; }

        long price;
        try {
            price = Long.parseLong(txt);
        } catch (NumberFormatException e) {
            showStatus(Component.translatable(K + "status.invalid_amount"), 0xFFFF8888);
            return;
        }
        if (price <= 0) { showStatus(Component.translatable(K + "status.min_one_dollar"), 0xFFFF8888); return; }

        ClientPacketDistributor.sendToServer(new SellAuctionPayload(price, selectedDuration));
        showStatus(Component.translatable(K + "status.listed"), 0xFF44FF88);
        sellPriceBox.setValue("");
    }

    private void doCancelAuction(UUID listingId) {
        ClientPacketDistributor.sendToServer(new CancelAuctionPayload(listingId));
        showStatus(Component.translatable(K + "status.cancel_sent"), 0xFFFFAA44);
    }

    // =====================================================
    // 公開 API（ClientNetworkHandler から呼ばれる）
    // =====================================================
    public void updateListings(List<SyncAuctionPayload.AuctionDto> newListings, long newBalance) {
        this.listings = new ArrayList<>(newListings);
        this.balance  = newBalance;
        this.scrollOffset = Math.min(scrollOffset, Math.max(0, listings.size() - rowsVisible()));
        if (selectedRow >= listings.size()) selectedRow = -1;
    }

    // =====================================================
    // 入力イベント (NeoForge 26.x: MouseButtonEvent)
    // =====================================================
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean inside) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();

        if (button == 0) {
            int w      = this.width;
            int panelW = Math.min(520, w - 40);
            int panelX = (w - panelW) / 2;
            int panelY = 20;

            // ── タブクリック判定 ──────────────────────────
            int tabY = panelY + 12;
            int tabW = 88;
            int tabH = 14;
            if (mouseY >= tabY && mouseY <= tabY + tabH) {
                if (mouseX >= panelX && mouseX <= panelX + tabW) {
                    selectTab(TAB_LIST);
                    return true;
                }
                if (mouseX >= panelX + tabW + 2 && mouseX <= panelX + tabW * 2 + 2) {
                    selectTab(TAB_SELL);
                    return true;
                }
            }

            // ── 一覧タブの行クリック判定 ──────────────────
            if (currentTab == TAB_LIST) {
                int tableW = panelW - 22;
                int listY  = getListY();
                int btnX   = panelX + tableW - 44;

                int end = Math.min(scrollOffset + rowsVisible(), listings.size());
                for (int i = scrollOffset; i < end; i++) {
                    int rowY = listY + (i - scrollOffset) * ROW_HEIGHT;

                    // ボタン領域クリック判定
                    if (mouseX >= btnX && mouseX <= btnX + 42
                     && mouseY >= rowY && mouseY <= rowY + ROW_HEIGHT - 1) {
                        var dto   = listings.get(i);
                        boolean isOwn   = isOwnListing(dto);
                        boolean hasBid  = dto.currentBid() > 0;

                        if (isOwn && !hasBid) {
                            // 取消
                            doCancelAuction(dto.listingId());
                        } else if (!isOwn) {
                            // 行選択 + 最低入札額をセット
                            selectedRow = i;
                            bidBox.setValue(String.valueOf(dto.minimumBid()));
                        }
                        // isOwn && hasBid → 何もしない（グレーアウト）
                        return true;
                    }

                    // 行全体クリック → 選択のみ（自分の出品でも選択は許可）
                    if (mouseX >= panelX && mouseX < panelX + tableW
                     && mouseY >= rowY && mouseY <= rowY + ROW_HEIGHT - 1) {
                        selectedRow = i;
                        bidBox.setValue(String.valueOf(listings.get(i).minimumBid()));
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(event, inside);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (currentTab == TAB_LIST) {
            if (scrollY > 0) scrollOffset = Math.max(0, scrollOffset - 1);
            else scrollOffset = Math.min(Math.max(0, listings.size() - rowsVisible()), scrollOffset + 1);
        }
        return true;
    }

    // =====================================================
    // ユーティリティ
    // =====================================================
    private ItemStack makeIconStack(String itemId, int count) {
        try {
            var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(itemId));
            return new ItemStack(item, count);
        } catch (Exception e) {
            return ItemStack.EMPTY;
        }
    }

    private int col(int panelX, int colIndex) {
        // 0:出品者 1:アイテム 2:現在入札額 3:残り時間 4:出品期間
        int[] offsets = {4, 96, 228, 332, 396};
        return panelX + Math.round(offsets[colIndex] * columnScale());
    }

    /** 右端ボタンを除いた幅が足りない場合は列を詰める */
    private float columnScale() {
        return Math.min(1.0F, listWidth() / 428.0F);
    }

    private int listWidth() {
        return Math.min(520, this.width - 40) - 22 - 46;
    }

    /** 下の入札エリアに重ならない行数 */
    private int rowsVisible() {
        return Math.max(1, Math.min(MAX_ROWS, (this.height - 82 - getListY()) / ROW_HEIGHT));
    }

    /** 表示幅(px)に収まるように省略する */
    private String fit(String str, int maxWidth) {
        if (this.font.width(str) <= maxWidth) return str;
        return this.font.plainSubstrByWidth(str, maxWidth - this.font.width("…")) + "…";
    }

    /** 一覧タブのリスト開始Y座標（タブ+ヘッダー分を加算）*/
    private int getListY() { return 20 + 14 + 16 + 14; }

    private Component formatTime(long secs) {
        if (secs <= 0) return Component.translatable(K + "end");
        long h = secs / 3600, m = (secs % 3600) / 60, s = secs % 60;
        if (h > 0) return Component.literal(String.format("%d:%02d:%02d", h, m, s));
        return Component.literal(String.format("%d:%02d", m, s));
    }

    /** 出品期間(ms)を "3分" / "30分" / "1時間" に変換。0は "―" */
    private Component formatDuration(long ms) {
        if (ms <= 0)            return Component.literal("―");
        if (ms < 600_000)       return Component.translatable(K + "duration.3min");
        if (ms < 3_000_000)     return Component.translatable(K + "duration.30min");
        return Component.translatable(K + "duration.1hour");
    }

    private Component formatAgo(long secs) {
        if (secs < 60) return Component.translatable(K + "ago.seconds", secs);
        if (secs < 3600) return Component.translatable(K + "ago.minutes", secs / 60);
        return Component.translatable(K + "ago.hours", secs / 3600);
    }

    private String truncate(String str, int max) {
        return str.length() <= max ? str : str.substring(0, max - 1) + "…";
    }

    /** 出品価格から手数料プレビュー文字列を生成（クライアント側計算） */
    private Component feePreviewText(String input) {
        if (input.isEmpty()) return null;
        try {
            long price = Long.parseLong(input);
            if (price <= 0) return null;
            long fee = Math.max(1L, Math.round(price * 0.05));
            return Component.translatable(K + "fee", I18n.amount(fee));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public void showStatus(Component msg, int color) {
        statusMessage = msg; statusColor = color; statusTimer = 80;
    }

    @Override public boolean isPauseScreen() { return false; }
}
