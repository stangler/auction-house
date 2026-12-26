[English](README.md) | [日本語](README.ja.md)

# Auction House (Forge 1.20.1)

Minecraft にオークションを追加する Mod です。通貨は米ドル。アイテム1個を期間付きで出品し、他のプレイヤーや NPC と入札で競り合えます。入札履歴も確認でき、シングルプレイでも遊べます。

> これは **Forge 1.20.1** 版です。フリーマーケット機能は別 Mod [Flea Market](https://github.com/stangler/flea-market) に分離されています。

## 主な機能

- **オークション**: アイテム1個を3分・30分・1時間で出品(1人につき同時3件まで)。入札はチャットで通知され、一覧の行にマウスを乗せると入札履歴を表示。
- **NPC の参加**: 村人などの NPC が出品し、オークションへの入札も行います。
- **通貨**: 初回ログイン時に $10,000 を付与。
- **手数料**: 売れた場合のみ、出品者から5%(最低$1)。NPC の出品は手数料無料。
- **オフライン配送**: オフライン中の落札品や流札品は、次回ログイン時に届きます。
- **日英対応**: ゲーム内の表示は Minecraft の言語設定(`en_us` / `ja_jp`)に追従します。NPC 名も翻訳されます。

## 動作環境

- Minecraft Java Edition 1.20.1
- Forge 47.4.0 以降
- Java 17

マルチプレイでは、サーバーと全クライアントの両方に導入してください。

## インストール

1. Minecraft 1.20.1 用の Forge を導入します。
2. `auctionhouse-forge-1.20.1-1.0.0.jar` を `mods` フォルダに入れます。
3. Forge のプロファイルで Minecraft を起動します。

## コマンド

| コマンド | 説明 |
|---|---|
| `/auction open` | オークションを開く |

## オークションのルール

- 最初の入札は開始価格以上、以降は現在の金額より高い必要があります。
- 入札がない出品は取消できます。入札後は取消できません。
- 売れなかったアイテムは出品者に返却されます。

**既知の制限:** 入札しても残高は確保されません。終了前に使い切ったプレイヤーでも、アイテムを受け取れます。

## セーブデータ

ワールドフォルダの `data/auctionhouse_economy.dat` と `data/auctionhouse_auctions.dat` に保存されます。

## ソースからのビルド

Java 17 が必要です。

```powershell
mise exec -- .\gradlew.bat build
```

JAR は `build/libs/` に出力されます。Linux / macOS では `mise exec -- ./gradlew build` を使います。

## ライセンス

[MIT License](LICENSE)
