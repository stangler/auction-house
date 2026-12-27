# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build & Run

```powershell
mise exec -- .\gradlew.bat build        # build
mise exec -- .\gradlew.bat runClient    # launch dev client
mise exec -- .\gradlew.bat runServer    # launch dev server
```

- Java 25 (managed by mise via `.mise.toml`) / NeoForge 26.1.2.84 / Minecraft 26.1.2 / Gradle 9.6.1
- Distribution jar → `build/libs/auctionhouse-1.0.0.jar`
- No test directory
- Write files as UTF-8 **without BOM**. Do not use PowerShell `Set-Content -Encoding UTF8` (adds BOM).

## Branches

- `main` — NeoForge edition (Minecraft 26.1.2, Java 25). This is what the code here targets.
- `forge-1.20.1` — Forge 1.20.1 edition.

## Architecture

Auction House was split out from the combined AuctionMod. It keeps only the auction side; the flea market lives in the separate `flea-market` mod. Both are standalone mods with no cross-dependency.

### Entry point
`AuctionHouseMod.java` — `@Mod("auctionhouse")`. Registers Items / MenuTypes / Network via the mod `IEventBus`, subscribes `AuctionTickHandler`, `PlayerLoginHandler` and `MobBuyerScheduler` on `NeoForge.EVENT_BUS`, and registers the `/auction` command on `RegisterCommandsEvent`.

### Network layer
NeoForge `RegisterPayloadHandlersEvent` / `PayloadRegistrar`. Each payload implements `CustomPacketPayload` with a `STREAM_CODEC` and `TYPE`.

- **`ModNetwork.java`** — registers all payloads and holds the C→S bid handler. S→C handlers call `ClientNetworkHandler` (guarded so the server JVM never touches client classes).
- **`MarketPackets.java`** — auction list/cancel handlers (`handleSellAuction`, `handleCancelAuction`).
- **`ClientNetworkHandler.java`** — client-only. Never call `Minecraft.getInstance()` from server-side classes; go through here.
- **`payload/*`** — `BidPayload`, `SellAuctionPayload`, `CancelAuctionPayload` (C→S); `OpenAuctionPayload`, `SyncAuctionPayload`, `ErrorMessagePayload` (S→C). Server→client sends use `PacketDistributor.sendToPlayer`; client→server uses `ClientPacketDistributor.sendToServer`.
- C→S handlers run inside `ctx.enqueueWork(...)` so world access happens on the server thread.

### Client rendering
NeoForge 26.x uses `GuiGraphicsExtractor` instead of `GuiGraphics`.

- **`AuctionScreen`** — `extractBackground` paints the dim backdrop; `extractRenderState` draws the panel and calls `super.extractRenderState`. Text is `text(...)` / `centeredText(...)`, item icons are `item(...)`.
- Input: `mouseClicked(MouseButtonEvent, boolean inside)`, `mouseScrolled(double x, double y, double scrollX, double scrollY)`.
- `EditBox` needs no per-tick call in this version; the cursor blink is time-based.

### Localization
All player-facing text is localized. Never hardcode display strings.

- Translation keys live in `src/main/resources/assets/auctionhouse/lang/en_us.json` and `ja_jp.json`. The active language follows the Minecraft client setting.
- Screen strings use `Component.translatable(...)`.
- Server-side messages: build a `Component.translatable(...)` and send it as JSON via `com.example.auctionhouse.util.I18n.toJson(...)`; the client resolves it in its own language. JSON conversion uses `ComponentSerialization.CODEC` + `JsonOps`.
- `SyncAuctionPayload` carries seller / item / bidder names as Component JSON. Player names stay literal; NPC internal IDs (e.g. `villager_a`, `steve`) resolve via `mob.auctionhouse.<id>` (see `MobNames`). Never store localised NPC names in saved data.

### Data persistence (Codec-based `SavedData`)
NeoForge `SavedDataType<T>` + `Codec<T>` (not `CompoundTag`).

- **`AuctionSavedData`** — auction listings (`Map<UUID, AuctionListing>`), saved as `data/auctionhouse/auctions.dat` via `Identifier.fromNamespaceAndPath("auctionhouse", "auctions")`.
- **`EconomySavedData`** — balances (`Map<UUID, Long>`), first-login bonus flag (`Set<UUID>`), and the offline delivery queue (`Map<UUID, List<ItemStack>>`). Saved as `data/auctionhouse/economy.dat`. This is the economy half of the original combined mod's `MarketSavedData` (the listing map was removed).
- `AuctionListing` has its own `Codec` using `ItemStack.CODEC` and a nested bid-history codec.

### Domain model
- **`AuctionListing`** — `id`, `sellerUUID`, `sellerName` (NPC internal ID or player name), `stack`, `startPrice`, `durationMs`, `endTimeMs`, `currentBid`, `topBidderName`, `bidHistory`.
- **`AuctionMenu`** — slotless `AbstractContainerMenu`; data flows only via packets / SavedData.

### Event handlers
- **`AuctionTickHandler`** — `LevelTickEvent.Post` (every 100 ticks, overworld only): settle expired auctions (award / return), refill NPC auctions, re-sync all players. Offline winner/seller UUID lookup goes through `MinecraftServer.services().nameToIdCache()`.
  - Winner online → delivered to inventory (overflow drops at feet); offline → queued in `EconomySavedData`.
  - NPC winner: balance deducted only, item discarded.
  - Unsold: NPC listing discarded / player listing returned.
- **`PlayerLoginHandler`** — first-login $1,000 bonus + offline delivery.
- **`MobBuyerScheduler`** — every 60s: initialize NPC balances ($1,000), then place one random bid on an active auction.

### NPC system
- **`MobConstants`** — bidder NPC IDs (`MOB_NAMES`: villager_a–e, wandering_trader, witch, vindicator, pillager_2) and seller-only IDs (`SELLER_ONLY_NAMES`: steve, alex). `mobUUID(id)` = `UUID.nameUUIDFromBytes(id)`.
- **`MobNames`** — converts an internal ID to a translated `Component` (players stay literal).
- **`MobListingGenerator`** — seeds initial auctions on world load; `replenishAuctionIfNeeded()` refills after settlement.

### Fee
`EconomySavedData.calcFee(price)` — 5%, minimum $1, charged to the seller only on sale. NPC sellers are fee-free.

### Packet flow
```
C→S: BidPayload / SellAuctionPayload / CancelAuctionPayload
S→C: OpenAuctionPayload / SyncAuctionPayload / ErrorMessagePayload
```
