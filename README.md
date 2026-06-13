# SugarySMP Economy

Economy mod for Minecraft Java **1.21.11**, with separate builds for **Forge** and **Fabric**.

Money displays use compact suffixes automatically: `$1M`, `$1B`, `$1T`, `$1Qa`, `$1Qi`, `$1Sx`,
up through `$1Vg`, `$1Gg`, and `$1Ce`. Amounts beyond Java's number limit display as `$1GgP+`.

## Pick The Right Jar

- Forge server: use `build/libs/SugarySMP-Economy-1.0-forge-1.21.11.jar`
- Fabric server: use `fabric-build/build/libs/SugarySMP-Economy-1.0-fabric-1.21.11.jar`

Put the matching jar in your server's `mods/` folder. Do not use the Forge jar on Fabric, and do not use the Fabric jar on Forge.

For the right-side money HUD, players also need the matching jar in their own client `mods/` folder. A server-only mod can run commands and economy data, but Minecraft clients cannot display a custom DonutSMP-style HUD unless the client has the renderer installed too.

playit.gg only tunnels your server connection; it does not change whether your server is Fabric or Forge.

## Requirements

- Minecraft Java Edition **1.21.11**
- Java **21+**
- Forge **1.21.11-61.1.8** for the Forge jar, or Fabric Loader **0.19.2+** for the Fabric jar
- No Paper, Spigot, Bukkit, Vault, or Fabric API required

## Money HUD

SugarySMP has two HUD modes.

The server-side HUD is enabled by default and works even when players do not install the mod on their client. It sends a vanilla actionbar line with username, money, shards, and playtime. Players can use `/serverhud off`, `/serverhud on`, or `/serverhud toggle`.

The client-rendered HUD is the custom right-middle panel. It requires players to install the matching mod jar on their client, because servers cannot draw custom screen renderers on vanilla clients. Values sync from the server through hidden vanilla scoreboard objectives, so no custom networking library is needed.

The jars are small because there are no external libraries to bundle. They still include the full SugarySMP implementation: economy storage, auction house, orders, commands, server sync, and the client HUD renderer.

## Price Config

On first server start, the mod creates:

```text
world/sugarysmp/config/prices.properties
```

That file is filled by scanning Minecraft's registered item list. Expensive and rare items have stronger hand-tuned defaults, and the rest get automatic defaults based on their item type, material, block family, food type, mob drop type, or utility.

If you already had the older `world/sugarysmp/prices.properties`, the mod copies it into the new config folder automatically.

Edit the prices in that file, then run:

```text
/prices reload
```

The `/sell hand` and `/sell all` commands use these configured prices. Market list entries are converted into
per-item sell prices using each item's max stack size, so a $64,000 stack market value pays $1,000 for each
64-stack item instead of $64,000 per item.

Ore and processed-material defaults include the Donut-style market numbers you requested: deepslate coal ore
is $100,000, deepslate emerald ore is $750,000, ancient debris is $950,000, netherite scrap is $949,000,
netherite ingots are $3,550,000, and netherite blocks are $33,990,000.

Wood defaults include the requested market list too: logs, planks, doors, fence gates, stripped logs,
and stripped wood use their lowest listed market price for `/sell`.

The block market list also includes the requested glass, stained glass panes, terracotta, wool, stone,
earth, ice, coral fans, iron door, bookshelf, conduit, spyglass, iron bars, sea lantern, and exposed
copper prices.

## AutoSell

Players can add multiple item types to an AutoSell list. Once enabled, the server checks the player's inventory every second and automatically sells matching stacks using `config/prices.properties`. Money is deposited instantly, and chat summaries are batched so AutoSell does not spam the player every second.

Items sold with `/sell` or AutoSell are also added to `/ah` as server shop listings at the exact total price
paid to the seller, so other players can buy those items from the server.

The sell math is handled by `net/sugarysmp/pricing/SellPriceCalculator.java`: single-item price times the
number of blocks/items being sold.

AutoSell settings are saved in:

```text
world/sugarysmp/autosell.properties
```

Some generated defaults are inspired by public DonutSMP auction-price trackers and economy guides. OPs can override every value in `config/prices.properties`.

## Double Ender Chest

SugarySMP Economy includes a built-in 54-slot ender chest. Right-clicking an ender chest or running `/vault`
opens the doubled inventory. Slots 1-27 are the player's real vanilla ender chest; slots 28-54 are saved by
SugarySMP in `world/sugarysmp/double_ender_chests/`. Shulker boxes inside the doubled ender chest can be opened
from the vault menu without placing them.

## Extra SMP Features

- `/daily` gives a daily money reward with a streak bonus.
- `/bounty set <player> <amount>` lets players fund bounties that pay out to whoever kills the target.
- `/bank` lets players store money separately, withdraw/deposit, and claim daily bank interest.
- `/jobs` gives players role-based paychecks every 10 minutes.
- `/loan` lets players borrow up to $50,000 and repay it with 10% interest.
- `/lottery` lets players buy tickets into a server-wide pot that OPs can draw.
- `/coinflip <amount>` adds a simple 50/50 money risk game.
- `/casino` adds multiple money games: slots, dice, roulette, high-low, coinflip, and saved casino stats.
- OPs can give timed sell boosters with `/sellbooster give <player> <multiplier> <minutes>`.
- `/sethome`, `/home`, `/delhome`, and `/homes` give players persistent named homes.
- `/spawn`, `/setspawn`, `/warp`, `/setwarp`, `/delwarp`, and `/warps` add server spawn and public warp travel.
- `/back` sends players back to their last death location.
- `/tpa`, `/tpaccept`, and `/tpdeny` add player-safe teleport requests.
- `/playtime [player]` shows total server playtime.
- `/trash` opens a throw-away inventory for deleting unwanted items.

## Shards And Shop

SugarySMP includes a second currency called shards, inspired by DonutSMP's public Money/Shards economy loop.

- `/afk` toggles AFK shard earning
- AFK players earn 1 shard per minute
- Player kills reward 10 shards
- `/shop` opens the Shard Shop GUI
- Shards are saved in `world/sugarysmp/shards.properties`

The shard shop includes spawners, key tokens, XP bottles, totems, diamonds, ender pearls, and golden apples.

## Unsafe Enchanting

SugarySMP lets OPs and anvils create unsafe enchanted items. Enchanted books/items can be combined onto any item in an anvil without vanilla compatibility checks, including curses and normally incompatible enchantment pairs. When the same enchantment is merged more than once, the highest level wins, so Efficiency V plus Efficiency I stays Efficiency V.

## Auction GUI

`/ah` opens a vanilla chest-style auction UI. The top section shows auction listings and server shop listings, while the bottom section is the player's own inventory.

Auction controls:

- Totem: opens the server Totem of Undying shop
- Hopper: cycles the filter between lowest price, highest price, and recently listed
- Anvil: reloads the auction view
- Sign: search hint, use `/ah search <letters>`
- Chest: shows your own auction listings
- Arrow: next/previous page

Buying from the auction opens a confirm screen first, so players do not accidentally buy items.

Auction listings last 3 days. Expired server shop listings are deleted. Expired player listings are returned
to the seller automatically when they are online.

The `/ah` server shop also sells food/farm animal spawn eggs and useful passive mob eggs, including cow,
chicken, pig, sheep, rabbit, mooshroom, cod, salmon, goat, bee, turtle, armadillo, frog, horse, donkey,
llama, camel, cat, wolf, parrot, fox, panda, axolotl, squid, glow squid, allay, and more.

Auction listings for the configured ore/material market items are checked against their minimum and maximum
market prices. For example, ancient debris must be listed between $950,000 and $61,770,000, and netherite
blocks must be at least $33,990,000 and no more than $2,300,000,000.

## Building

Windows PowerShell:

```powershell
.\build.ps1
```

Linux/macOS:

```bash
chmod +x build.sh
./build.sh
```

The build creates both jars:

```text
build/libs/SugarySMP-Economy-1.0-forge-1.21.11.jar
fabric-build/build/libs/SugarySMP-Economy-1.0-fabric-1.21.11.jar
```

## Commands

| Command | Description |
|---|---|
| `/balance` `/bal` `/coins` | Check your balance |
| `/balance <player>` | Check another online player's balance |
| `/serverhud on/off/toggle` | Control the server-side actionbar HUD |
| `/hudsync` | OP/admin: force sync for the client-rendered HUD |
| `/serverchunks status` | OP/admin: show the saved server chunk index status |
| `/serverchunks scan` | OP/admin: scan all generated chunks in all loaded dimensions and save `server_chunks.dat` |
| `/serverchunks exportfiles [maxFiles]` | OP/admin: export one `.dat` file per indexed chunk under numbered folders in `world/sugarysmp/chunks/` |
| `/serverchunks preload [maxChunks]` | OP/admin: load indexed chunks from `server_chunks.dat` in a controlled batch |
| `/serverchunks preload9765625` | OP/admin: queue up to 9,765,625 indexed chunks for background loading |
| `/serverchunks preloadstatus` | OP/admin: check the background preload queue |
| `/serverchunks preloadstop` | OP/admin: stop the background preload queue |
| `/baltop [page]` | Show the richest known players |
| `/shards` | Check your shard balance |
| `/shards <player>` | Check another online player's shards |
| `/shardtop [page]` | Show the top shard balances |
| `/shards give/set/take <player> <amount>` | OP/admin: manage shards |
| `/afk` | Toggle AFK shard earning |
| `/shop` | Open the Shard Shop GUI |
| `/vault` | Open your ender chest, including expanded ender chest sizes, and click stored shulkers to access their contents |
| `/daily` | Claim your daily money reward |
| `/sethome [name]` | Save a home location |
| `/home [name]` | Teleport to a saved home |
| `/delhome [name]` | Delete a saved home |
| `/homes` | List your homes |
| `/spawn` | Teleport to the server spawn |
| `/setspawn` | OP/admin: set the server spawn |
| `/warp <name>` | Teleport to a public warp |
| `/warps` | List public warps |
| `/setwarp <name>` | OP/admin: create or update a public warp |
| `/delwarp <name>` | OP/admin: delete a public warp |
| `/back` | Teleport to your last death location |
| `/tpa <player>` | Ask to teleport to another player |
| `/tpaccept` | Accept a teleport request |
| `/tpdeny` | Deny a teleport request |
| `/playtime [player]` | Show total playtime |
| `/trash` | Open a disposable trash inventory |
| `/bounty` or `/bounty list` | List active bounties |
| `/bounty set <player> <amount>` | Place a bounty |
| `/bounty clear <player>` | OP/admin: clear a bounty |
| `/unsafeenchant <enchantment> [level]` | OP/admin: force one enchantment onto the held item |
| `/unsafeenchant all [level]` | OP/admin: force every enchantment onto the held item |
| `/pay <player> <amount>` | Pay another online player |
| `/bank` or `/bank status` | Show wallet, bank balance, and interest info |
| `/bank deposit <amount>` | Move money from wallet into the bank |
| `/bank withdraw <amount>` | Move money from bank into wallet |
| `/bank interest` | Claim daily 1% bank interest, capped at $250,000 |
| `/bank top [page]` | Show the largest bank balances |
| `/jobs list` | Show available jobs and paychecks |
| `/jobs join <job>` | Join a job: miner, farmer, hunter, logger, fisher, or trader |
| `/jobs work` | Claim your job paycheck every 10 minutes |
| `/jobs info` | Show your current job and total job earnings |
| `/jobs leave` | Leave your current job |
| `/loan` or `/loan status` | Show your active loan |
| `/loan borrow <amount>` | Borrow up to $50,000 from the server |
| `/loan repay <amount>` | Repay your loan |
| `/loan clear <player>` | OP/admin: clear a player's loan |
| `/lottery` or `/lottery status` | Show lottery pot, tickets sold, and last winner |
| `/lottery buy [tickets]` | Buy lottery tickets for $10,000 each |
| `/lottery odds` | Show your chance to win the current drawing |
| `/lottery top` | Show who owns the most lottery tickets |
| `/lottery draw` | OP/admin: draw the lottery winner and pay the pot |
| `/coinflip <amount>` `/cf <amount>` | Bet money on a 50/50 coinflip |
| `/casino` or `/casino menu` | Open the casino GUI |
| `/casino help` | Show casino games and payouts as text |
| `/casino stats` | Show your casino games, wins, losses, wagered money, paid money, and profit |
| `/casino slots <amount>` | Spin slots; pairs pay 2x, triples pay 8x, netherite jackpot pays 15x |
| `/casino dice <amount> <1-6>` | Guess the dice roll; exact guess pays 5x |
| `/casino roulette <amount> <red/black/green>` | Red/black pay 2x, green pays 14x |
| `/casino highlow <amount> <low/high>` | Low 1-49 or high 52-100 pays 2x |
| `/casino coinflip <amount>` | Bet through the casino command |
| `/sellbooster` | Show your active sell booster |
| `/sellbooster give <player> <multiplier> <minutes>` | OP/admin: give a timed sell payout booster |
| `/sellbooster clear <player>` | OP/admin: remove a sell booster |
| `/sell hand` | Sell the item stack in your hand |
| `/sell all` | Sell all inventory items |
| `/autosell` | Show your AutoSell status |
| `/autosell add hand` | Add the held item type and turn AutoSell on |
| `/autosell add <item>` | Add an item type to AutoSell |
| `/autosell remove hand` | Remove the held item type |
| `/autosell remove <item>` | Remove an item type |
| `/autosell list` | List your AutoSell items and prices |
| `/autosell clear` | Clear your AutoSell list |
| `/autosell on/off/toggle` | Control AutoSell |
| `/worth hand` | Check the sell value of your held stack |
| `/worth all` | Check the sell value of your inventory |
| `/price <item>` | Check one item's configured sell price |
| `/ah` or `/ah list [page]` | Open the auction GUI |
| `/ah search <letters>` | Search the auction GUI by item name |
| `/ah selling` | Open your own auction listings |
| `/ah sell <price> [count]` | List held items on the auction house |
| `/ah buy <id>` | Open buy confirmation for a listing |
| `/ah cancel <id>` | Cancel your auction listing |
| `/totem` | Open confirmation to buy a Totem of Undying for $25,000 |
| `/orders` or `/orders list [page]` | List buy/sell orders |
| `/orders buy <item> <qty> <price>` | Place a buy order |
| `/orders sell <item> <qty> <price>` | Place a sell order |
| `/orders cancel <id>` | Cancel your order |
| `/prices` | Show how many item prices are loaded |
| `/prices scan` | OP/admin: rescan all registered items and add missing prices |
| `/prices list [page]` | OP/admin: browse the scanned price list |
| `/prices search <query> [page]` | OP/admin: search scanned item prices |
| `/prices reload` | OP/admin: reload `config/prices.properties` |
| `/prices set <item> <price>` | OP/admin: update one item price |
| `/prices sethand <price>` | OP/admin: update the held item's price |
| `/prices reset <item>` | OP/admin: reset one item to its generated default |
| `/economy give <player> <amount>` | OP/admin: give coins |
| `/economy set <player> <amount>` | OP/admin: set balance |
| `/economy take <player> <amount>` | OP/admin: take coins |
| `/money add <player> <amount>` | OP/admin: add coins |
| `/money remove <player> <amount>` | OP/admin: remove coins |
| `/money remove-all <player>` | OP/admin: set a balance to $0 |
| `/money clear <player>` | OP/admin: alias for `/money remove-all` |
| `/money set <player> <amount>` | OP/admin: set balance |
| `/money check <player>` | OP/admin: check balance |
| `/money help` | OP/admin: show money commands |
| `/removemoney <player> <amount>` | OP/admin: remove coins |

Use item ids like `diamond`, `iron_ingot`, or `minecraft:diamond`.

## Data

Data is stored in the world folder under:

```text
world/sugarysmp/
```

This folder contains economy data, bank balances, jobs, loans, lottery data, casino stats, sell boosters, auction listings, orders, and the generated item price config.

The Fabric build registers commands with a small Mixin so Fabric API is not required.

## Server Chunk Index

`/serverchunks scan` scans every already-generated region file for every loaded dimension and saves a binary index at:

```text
world/sugarysmp/server_chunks.dat
```

Minecraft worlds are effectively infinite, so this does not generate or load an infinite world. It records the chunks that already exist on disk. `/serverchunks preload [maxChunks]` can then load indexed chunks from that file in controlled batches from the server side.

`/serverchunks exportfiles` also creates one `.dat` file per indexed chunk under numbered folders:

```text
world/sugarysmp/chunks/1/
world/sugarysmp/chunks/2/
world/sugarysmp/chunks/3/
```

Each numbered folder holds up to 1000 chunk `.dat` files, so a very large export is split across folders instead of putting millions of files in one directory.

`/serverchunks preload9765625` queues up to `9,765,625` indexed chunks and loads them gradually in the background so the server is not asked to load millions of chunks in one command tick.
