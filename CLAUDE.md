# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build & Run

```powershell
mise exec -- .\gradlew.bat build        # build
mise exec -- .\gradlew.bat runClient    # launch dev client
mise exec -- .\gradlew.bat runServer    # launch dev server
```

- Java 17 (managed by mise via `.mise.toml`) / Forge 47.4.0 / Minecraft 1.20.1 / Gradle 9.x
- Distribution jar → `build/libs/auctionhouse-forge-1.20.1-1.0.0.jar`
- No test directory
- Write files as UTF-8 **without BOM**. Do not use PowerShell `Set-Content -Encoding UTF8` (adds BOM).

## Architecture

Auction House was split out from the combined AuctionMod. It keeps only the auction side; the flea market lives in the separate `flea-market` mod. Both are standalone Forge mods with no cross-dependency.

### Entry point
`AuctionHouseMod.java` — `@Mod("auctionhouse")`. Registers Items / MenuTypes / Network via `IEventBus`, subscribes `AuctionTickHandler`, `PlayerLoginHandler` and `MobBuyerScheduler`, and registers the `/auction` command on `RegisterCommandsEvent`.

### Network layer
Forge 1.x `SimpleChannel` with `FriendlyByteBuf` codecs. Each payload is a `record` with static `encode`/`decode`.

- **`ModNetwork.java`** — registers all payloads and holds the C→S bid handler. S→C handlers delegate to `ClientNetworkHandler` via `DistExecutor.unsafeRunWhenOn(DIST.CLIENT)`.
- **`MarketPackets.java`** — auction list/cancel handlers (`handleSellAuction`, `handleCancelAuction`).
- **`ClientNetworkHandler.java`** — client-only. Never call `Minecraft.getInstance()` from server-side classes; go through here.
- **`payload/*`** — `BidPayload`, `SellAuctionPayload`, `CancelAuctionPayload` (C→S); `OpenAuctionPayload`, `SyncAuctionPayload`, `ErrorMessagePayload` (S→C).

### Localization
All player-facing text is localized. Never hardcode display strings.

- Translation keys live in `src/main/resources/assets/auctionhouse/lang/en_us.json` and `ja_jp.json`. The active language follows the Minecraft client setting.
- Screen strings use `Component.translatable(...)`.
- Server-side messages: build a `Component.translatable(...)` and send it as JSON via `com.example.auctionhouse.util.I18n.toJson(...)`; the client resolves it in its own language.
- `SyncAuctionPayload` carries seller / item / bidder names as Component JSON. Player names stay literal; NPC internal IDs (e.g. `villager_a`, `steve`) resolve via `mob.auctionhouse.<id>` (see `MobNames`). Never store localised NPC names in saved data.

### Data persistence (NBT `SavedData`)
- **`AuctionSavedData`** — auction listings (`Map<UUID, AuctionListing>`), saved as `data/auctionhouse_auctions.dat`.
- **`EconomySavedData`** — balances (`Map<UUID, Long>`), first-login bonus flag (`Set<UUID>`), and the offline delivery queue (`Map<UUID, List<ItemStack>>`). Saved as `data/auctionhouse_economy.dat`. This is the economy half of the original combined mod's `MarketSavedData` (the listing map was removed).

### Domain model
- **`AuctionListing`** — `id`, `sellerUUID`, `sellerName` (NPC internal ID or player name), `stack`, `startPrice`, `durationMs`, `endTimeMs`, `currentBid`, `topBidderName`, `bidHistory`.
- **`AuctionMenu`** — slotless `AbstractContainerMenu`; data flows only via packets / SavedData.

### Event handlers
- **`AuctionTickHandler`** — `LevelTickEvent` (every 100 ticks, overworld only): settle expired auctions (award / return), refill NPC auctions, re-sync all players.
  - Winner online → delivered to inventory; offline → queued in `EconomySavedData`.
  - NPC winner: balance deducted only, item discarded.
  - Unsold: NPC listing discarded / player listing returned.
- **`PlayerLoginHandler`** — first-login ¥10,000 bonus + offline delivery.
- **`MobBuyerScheduler`** — every 60s: initialize NPC balances (¥10,000), then place one random bid on an active auction.

### NPC system
- **`MobConstants`** — bidder NPC IDs (`MOB_NAMES`: villager_a–e, wandering_trader, witch, vindicator, pillager_2) and seller-only IDs (`SELLER_ONLY_NAMES`: steve, alex). `mobUUID(id)` = `UUID.nameUUIDFromBytes(id)`.
- **`MobNames`** — converts an internal ID to a translated `Component` (players stay literal).
- **`MobListingGenerator`** — seeds initial auctions on world load; `replenishAuctionIfNeeded()` refills after settlement.

### Fee
`EconomySavedData.calcFee(price)` — 5%, minimum ¥1, charged to the seller only on sale. NPC sellers are fee-free.

### Packet flow
```
C→S: BidPayload / SellAuctionPayload / CancelAuctionPayload
S→C: OpenAuctionPayload / SyncAuctionPayload / ErrorMessagePayload
```
