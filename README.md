[English](README.md) | [日本語](README.ja.md)

# Auction House (Forge 1.20.1)

An auction house system for Minecraft with a US-dollar-based virtual currency. List one item for a fixed duration, bid against other players and NPC bidders, and watch the bid history — even in single player.

> This is the **Forge 1.20.1** edition. The flea market has been split into a separate mod: [Flea Market](https://github.com/stangler/flea-market).

## Features

- **Open without typing commands**: right-click the **Auction Hammer** (`auction_hammer`) or press **N** (rebindable in Options → Controls → Key Binds, category "Auction House") to open the auction. You get one Auction Hammer on your first login; if you lose it, craft another with 2 iron ingots + 1 stick.
- **Auction**: list one item for 3 minutes, 30 minutes or 1 hour (up to 3 active listings per player). Bids are announced in chat, and bid history appears when you hover over a listing.
- **NPC bidders**: villagers and other NPCs list items and place bids on their own.
- **Currency**: every player receives $1,000 on first login.
- **Fee**: 5% (at least $1) is taken from the seller only when an item sells. NPC listings are fee-free.
- **Offline delivery**: items won, or returned unsold, while you are offline arrive at your next login.
- **English and Japanese**: all in-game text follows your Minecraft language setting (`en_us` / `ja_jp`). NPC names are localized as well.

## Requirements

- Minecraft Java Edition 1.20.1
- Forge 47.4.0 or later
- Java 17

For multiplayer, install the mod on both the server and every client.

## Installation

1. Install Forge for Minecraft 1.20.1.
2. Put `auctionhouse-1.1.0-forge-1.20.1.jar` into your `mods` folder.
3. Start Minecraft with the Forge profile.

## Opening the auction

There are three ways to open the auction house. You do not need to know any commands.

1. **Auction Hammer item** — right-click it. You receive one on your first login and it is never consumed.
2. **Key** — press **N** by default. Rebind it in *Options → Controls → Key Binds → Auction House → Open Auction House*. The key only sends a request to the server; the server opens the screen, exactly like `/auction open`.
3. **Command** — `/auction open`.

The Auction Hammer can be crafted again if lost: 2 iron ingots side by side on top, 1 stick below the left one (a three-slot shaped recipe).

Both the Auction Hammer and the Dollar Coin are available in the creative tab **Auction House**.

## Commands

| Command | Description |
|---|---|
| `/auction open` | Open the auction house |

## How auctions work

- The first bid must be at least the starting price; each later bid must be higher than the current one.
- A listing with no bids can be cancelled. Once someone has bid, it cannot.
- Unsold items are returned to the seller.

**Known limitation:** bidding does not reserve money. A player who spends it before the auction ends can still receive the item.

## Saved data

Data is stored in the world folder: `data/auctionhouse_economy.dat` and `data/auctionhouse_auctions.dat`.

## Building from source

Requires Java 17.

```powershell
mise exec -- .\gradlew.bat build
```

The JAR is written to `build/libs/`. On Linux / macOS, use `mise exec -- ./gradlew build`.

## License

[MIT License](LICENSE)
