[English](README.md) | [日本語](README.ja.md)

# Auction House (Forge / Minecraft 1.20.1)

A Minecraft mod that adds an auction house with US dollar currency. Select a stack from your inventory to list for a set duration, compete with other players and NPCs, check bid history, and play in single-player.

> This is the **Forge** branch for Minecraft 1.20.1 (Java 17). The NeoForge 26.1.2 (Java 25) version is on [`main`](https://github.com/stangler/auction-house/tree/main). Flea market features are split into the separate [Flea Market](https://github.com/stangler/flea-market) mod.

## Features

- **No commands needed**: Right-click the **Auction Hammer** (`auction_hammer`) or press **N** (configurable in Controls -> Key Binds -> Auction House -> Open Auction House). One hammer is given on first login; craft it with 2 iron ingots + 1 stick if lost.
- **Auctions**: Click a stack in the 36-slot inventory grid (27 main + 9 hotbar) on the Sell tab and list for 3 min, 30 min, or 1 hour (up to 3 active per player). Auction Hammer and Dollar Coin cannot be listed. Bids announce in chat, and hovering a row shows bid history.
- **NPC participation**: Villagers and other NPCs list items and place bids.
- **Currency**: $1,000 starting balance on first login.
- **Fee**: 5% (minimum $1) deducted from the seller only when an item sells. NPC listings are fee-free.
- **Offline delivery**: Items won or unsold while offline arrive on next login.
- **English & Japanese**: Follows Minecraft's language setting (`en_us` / `ja_jp`), including NPC names.

## Requirements

- Minecraft Java Edition 1.20.1
- Forge 47.4.0+
- Java 17

In multiplayer, install on both the server and all clients. Protocol version is 2; mismatched versions are rejected.

## Installation

1. Install Forge for Minecraft 1.20.1.
2. Place `auctionhouse-1.2.0-forge-1.20.1.jar` into `mods`.
3. Launch Minecraft with the Forge profile.

## Opening the Auction House

1. **Auction Hammer** — Right-click (not consumed).
2. **Keybind** — Default **N** (*Options -> Controls -> Key Binds -> Auction House -> Open Auction House*).
3. **Command** — `/auction open`.

Crafting recipe (3 slots): 2 iron ingots on the top row, 1 stick below on the left.

Obtain Auction Hammer and `dollar_coin` from the **Auction House** creative tab.

## Commands

| Command | Description |
|---|---|
| `/auction open` | Open the Auction House |

## Auction Rules

- On the **Sell** tab, select a stack from your inventory, set a start price and duration, and click **List item**.
- First bid must be at least the start price; subsequent bids must exceed the current bid.
- Listings without bids can be cancelled; listings with bids cannot.
- Unsold items are returned to the seller.

**Known limitation:** Bids do not reserve funds; winners who spend their balance before completion still receive the item.

## Save Data

Stored under `data/auctionhouse/economy.dat` and `data/auctionhouse/auctions.dat` in the world folder.

## Building from Source

Requires Java 17.

```powershell
mise exec -- .\gradlew.bat build
```

The JAR is output to `build/libs/`. On Linux / macOS, use `mise exec -- ./gradlew build`.

## License

[MIT License](LICENSE)