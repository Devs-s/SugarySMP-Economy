package net.sugarysmp;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.sugarysmp.pricing.SellPriceCalculator;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class SugaryCommands {
    private SugaryCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        registerBalance(dispatcher, "balance");
        registerBalance(dispatcher, "bal");
        registerBalance(dispatcher, "coins");
        registerHudSync(dispatcher);
        registerServerHud(dispatcher);
        registerServerChunks(dispatcher);
        registerBalanceTop(dispatcher);
        registerShards(dispatcher);
        registerShardTop(dispatcher);
        registerAfk(dispatcher);
        registerShop(dispatcher);
        registerVault(dispatcher);
        registerDaily(dispatcher);
        registerHomes(dispatcher);
        registerSpawn(dispatcher);
        registerWarps(dispatcher);
        registerBack(dispatcher);
        registerTeleportRequests(dispatcher);
        registerPlaytime(dispatcher);
        registerTrash(dispatcher);
        registerBounty(dispatcher);
        registerUnsafeEnchant(dispatcher);
        registerPay(dispatcher);
        registerBank(dispatcher);
        registerJobs(dispatcher);
        registerLoans(dispatcher);
        registerLottery(dispatcher);
        registerCoinflip(dispatcher);
        registerCasino(dispatcher);
        registerSellBooster(dispatcher);
        registerSell(dispatcher);
        registerAutoSell(dispatcher);
        registerWorth(dispatcher);
        registerPrices(dispatcher);
        registerAuction(dispatcher);
        registerTotem(dispatcher);
        registerOrders(dispatcher);
        registerEconomy(dispatcher);
        registerRemoveMoney(dispatcher);
    }

    private static void registerBalance(CommandDispatcher<CommandSourceStack> dispatcher, String name) {
        dispatcher.register(Commands.literal(name)
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    EconomyStore economy = SugaryServices.data(ctx.getSource().getServer()).economy();
                    success(ctx.getSource(), "Your balance is " + economy.format(economy.balance(player.getUUID())) + ".");
                    return 1;
                })
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> {
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                            EconomyStore economy = SugaryServices.data(ctx.getSource().getServer()).economy();
                            success(ctx.getSource(), playerName(target) + "'s balance is "
                                    + economy.format(economy.balance(target.getUUID())) + ".");
                            return 1;
                        })));
    }

    private static void registerHudSync(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("hudsync")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .executes(ctx -> {
                    BalanceHudSync.syncAll(ctx.getSource().getServer());
                    success(ctx.getSource(), "Forced HUD scoreboard sync for all online players.");
                    return 1;
                }));
    }

    private static void registerServerHud(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("serverhud")
                .executes(ctx -> serverHudStatus(ctx.getSource()))
                .then(Commands.literal("on")
                        .executes(ctx -> serverHudSet(ctx.getSource(), true)))
                .then(Commands.literal("off")
                        .executes(ctx -> serverHudSet(ctx.getSource(), false)))
                .then(Commands.literal("toggle")
                        .executes(ctx -> serverHudToggle(ctx.getSource()))));
    }

    private static void registerServerChunks(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("serverchunks")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .executes(ctx -> serverChunksStatus(ctx.getSource()))
                .then(Commands.literal("status")
                        .executes(ctx -> serverChunksStatus(ctx.getSource())))
                .then(Commands.literal("scan")
                        .executes(ctx -> serverChunksScan(ctx.getSource())))
                .then(Commands.literal("exportfiles")
                        .executes(ctx -> serverChunksExportFiles(ctx.getSource(), ServerChunkPreloadManager.TARGET_CHUNKS))
                        .then(Commands.argument("maxFiles", IntegerArgumentType.integer(1, ServerChunkPreloadManager.TARGET_CHUNKS))
                                .executes(ctx -> serverChunksExportFiles(ctx.getSource(),
                                        IntegerArgumentType.getInteger(ctx, "maxFiles")))))
                .then(Commands.literal("preload")
                        .executes(ctx -> serverChunksPreload(ctx.getSource(), 1000))
                        .then(Commands.argument("maxChunks", IntegerArgumentType.integer(1, 100000))
                                .executes(ctx -> serverChunksPreload(ctx.getSource(),
                                        IntegerArgumentType.getInteger(ctx, "maxChunks")))))
                .then(Commands.literal("preload9765625")
                        .executes(ctx -> serverChunksStartPreloadQueue(ctx.getSource(), ServerChunkPreloadManager.TARGET_CHUNKS)))
                .then(Commands.literal("preloadqueue")
                        .then(Commands.argument("maxChunks", IntegerArgumentType.integer(1, ServerChunkPreloadManager.TARGET_CHUNKS))
                                .executes(ctx -> serverChunksStartPreloadQueue(ctx.getSource(),
                                        IntegerArgumentType.getInteger(ctx, "maxChunks")))))
                .then(Commands.literal("preloadstatus")
                        .executes(ctx -> serverChunksPreloadStatus(ctx.getSource())))
                .then(Commands.literal("preloadstop")
                        .executes(ctx -> serverChunksPreloadStop(ctx.getSource()))));
    }

    private static int serverHudStatus(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        boolean enabled = SugaryServices.data(source.getServer()).serverHud().enabled(player.getUUID());
        success(source, "Server-side HUD is " + (enabled ? "ON" : "OFF") + ".");
        return 1;
    }

    private static int serverChunksStatus(CommandSourceStack source) {
        ServerChunkIndex.Status status = ServerChunkIndex.status(source.getServer());
        if (!status.exists()) {
            failure(source, "No server chunk index exists yet. Run /serverchunks scan.");
            source.sendSuccess(() -> Component.literal("  File will be: " + status.file())
                    .withStyle(ChatFormatting.GRAY), false);
            return 0;
        }
        success(source, "Server chunk index: " + status.chunks() + " chunk(s) across "
                + status.dimensions() + " dimension(s).");
        source.sendSuccess(() -> Component.literal("  File: " + status.file()).withStyle(ChatFormatting.GRAY), false);
        return 1;
    }

    private static int serverChunksScan(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("[Sugary] Scanning generated region files. This may take a bit.")
                .withStyle(ChatFormatting.YELLOW), false);
        ServerChunkIndex.ScanReport report = ServerChunkIndex.scanAndSave(source.getServer());
        success(source, "Saved " + report.chunks() + " generated chunk(s) across " + report.dimensions()
                + " dimension(s) to " + report.file() + ".");
        return 1;
    }

    private static int serverChunksPreload(CommandSourceStack source, int maxChunks) {
        ServerChunkIndex.LoadReport report = ServerChunkIndex.preload(source.getServer(), maxChunks);
        success(source, "Preloaded " + report.loadedChunks() + "/" + report.indexedChunks()
                + " indexed chunk(s) across " + report.dimensions()
                + " loaded dimension(s). Run again with a higher max if needed.");
        return 1;
    }

    private static int serverChunksExportFiles(CommandSourceStack source, int maxFiles) {
        ServerChunkIndex.ExportReport report = ServerChunkIndex.exportChunkDatFiles(source.getServer(), maxFiles);
        success(source, "Exported " + report.filesWritten() + "/" + report.indexedChunks()
                + " per-chunk .dat file(s) into " + report.folder() + ".");
        return 1;
    }

    private static int serverChunksStartPreloadQueue(CommandSourceStack source, int maxChunks) {
        ServerChunkPreloadManager.StartResult result = ServerChunkPreloadManager.startFromIndex(source.getServer(), maxChunks);
        if (!result.started()) {
            failure(source, "No chunks were queued. Run /serverchunks scan first.");
            return 0;
        }
        success(source, "Queued " + result.queuedChunks() + "/" + result.indexedChunks()
                + " indexed chunk(s) for background preload.");
        return 1;
    }

    private static int serverChunksPreloadStatus(CommandSourceStack source) {
        ServerChunkPreloadManager.Status status = ServerChunkPreloadManager.status();
        success(source, "Preload queue is " + (status.running() ? "RUNNING" : "STOPPED")
                + ". Loaded " + status.loaded() + "/" + status.totalQueued()
                + ", remaining " + status.remaining() + ".");
        return 1;
    }

    private static int serverChunksPreloadStop(CommandSourceStack source) {
        ServerChunkPreloadManager.stop();
        success(source, "Stopped the background chunk preload queue.");
        return 1;
    }

    private static int serverHudSet(CommandSourceStack source, boolean enabled)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SugaryServices.data(source.getServer()).serverHud().setEnabled(player.getUUID(), enabled);
        success(source, "Server-side HUD is now " + (enabled ? "ON" : "OFF") + ".");
        return 1;
    }

    private static int serverHudToggle(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        boolean enabled = SugaryServices.data(source.getServer()).serverHud().toggle(player.getUUID());
        success(source, "Server-side HUD is now " + (enabled ? "ON" : "OFF") + ".");
        return 1;
    }

    private static void registerBalanceTop(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("baltop")
                .executes(ctx -> balanceTop(ctx.getSource(), 1))
                .then(Commands.argument("page", IntegerArgumentType.integer(1))
                        .executes(ctx -> balanceTop(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "page")))));
    }

    private static void registerPay(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pay")
                .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                                .executes(ctx -> {
                                    ServerPlayer sender = ctx.getSource().getPlayerOrException();
                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                    double amount = DoubleArgumentType.getDouble(ctx, "amount");
                                    EconomyStore economy = SugaryServices.data(ctx.getSource().getServer()).economy();

                                    if (sender.getUUID().equals(target.getUUID())) {
                                        failure(ctx.getSource(), "You cannot pay yourself.");
                                        return 0;
                                    }
                                    if (!economy.withdraw(sender.getUUID(), amount)) {
                                        failure(ctx.getSource(), "You do not have enough coins.");
                                        return 0;
                                    }
                                    economy.deposit(target.getUUID(), amount);
                                    BalanceHudSync.sync(sender);
                                    BalanceHudSync.sync(target);
                                    success(ctx.getSource(), "Paid " + playerName(target) + " "
                                            + economy.format(amount) + ".");
                                    target.sendSystemMessage(Component.literal("[Sugary] You received "
                                            + economy.format(amount) + " from " + playerName(sender) + ".")
                                            .withStyle(ChatFormatting.GREEN));
                                    return 1;
                                }))));
    }

    private static void registerBank(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("bank")
                .executes(ctx -> bankStatus(ctx.getSource()))
                .then(Commands.literal("status")
                        .executes(ctx -> bankStatus(ctx.getSource())))
                .then(Commands.literal("deposit")
                        .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                                .executes(ctx -> bankDeposit(ctx.getSource(),
                                        DoubleArgumentType.getDouble(ctx, "amount")))))
                .then(Commands.literal("withdraw")
                        .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                                .executes(ctx -> bankWithdraw(ctx.getSource(),
                                        DoubleArgumentType.getDouble(ctx, "amount")))))
                .then(Commands.literal("interest")
                        .executes(ctx -> bankInterest(ctx.getSource())))
                .then(Commands.literal("top")
                        .executes(ctx -> bankTop(ctx.getSource(), 1))
                        .then(Commands.argument("page", IntegerArgumentType.integer(1))
                                .executes(ctx -> bankTop(ctx.getSource(),
                                        IntegerArgumentType.getInteger(ctx, "page"))))));
    }

    private static void registerJobs(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("jobs")
                .executes(ctx -> jobsInfo(ctx.getSource()))
                .then(Commands.literal("list")
                        .executes(ctx -> jobsList(ctx.getSource())))
                .then(Commands.literal("info")
                        .executes(ctx -> jobsInfo(ctx.getSource())))
                .then(Commands.literal("join")
                        .then(Commands.argument("job", StringArgumentType.word())
                                .executes(ctx -> jobsJoin(ctx.getSource(), StringArgumentType.getString(ctx, "job")))))
                .then(Commands.literal("leave")
                        .executes(ctx -> jobsLeave(ctx.getSource())))
                .then(Commands.literal("work")
                        .executes(ctx -> jobsWork(ctx.getSource()))));
    }

    private static void registerLoans(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("loan")
                .executes(ctx -> loanStatus(ctx.getSource()))
                .then(Commands.literal("status")
                        .executes(ctx -> loanStatus(ctx.getSource())))
                .then(Commands.literal("borrow")
                        .then(Commands.argument("amount", DoubleArgumentType.doubleArg(1.0, LoanStore.MAX_PRINCIPAL))
                                .executes(ctx -> loanBorrow(ctx.getSource(),
                                        DoubleArgumentType.getDouble(ctx, "amount")))))
                .then(Commands.literal("repay")
                        .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                                .executes(ctx -> loanRepay(ctx.getSource(),
                                        DoubleArgumentType.getDouble(ctx, "amount")))))
                .then(Commands.literal("clear")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> loanClear(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"))))));
    }

    private static void registerLottery(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("lottery")
                .executes(ctx -> lotteryStatus(ctx.getSource()))
                .then(Commands.literal("status")
                        .executes(ctx -> lotteryStatus(ctx.getSource())))
                .then(Commands.literal("buy")
                        .executes(ctx -> lotteryBuy(ctx.getSource(), 1))
                        .then(Commands.argument("tickets", IntegerArgumentType.integer(1, 1000))
                                .executes(ctx -> lotteryBuy(ctx.getSource(),
                                        IntegerArgumentType.getInteger(ctx, "tickets")))))
                .then(Commands.literal("odds")
                        .executes(ctx -> lotteryOdds(ctx.getSource())))
                .then(Commands.literal("top")
                        .executes(ctx -> lotteryTop(ctx.getSource())))
                .then(Commands.literal("draw")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .executes(ctx -> lotteryDraw(ctx.getSource()))));
    }

    private static void registerCoinflip(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("coinflip")
                .then(Commands.argument("amount", DoubleArgumentType.doubleArg(1.0))
                        .executes(ctx -> coinflip(ctx.getSource(), DoubleArgumentType.getDouble(ctx, "amount")))));
        dispatcher.register(Commands.literal("cf")
                .then(Commands.argument("amount", DoubleArgumentType.doubleArg(1.0))
                        .executes(ctx -> coinflip(ctx.getSource(), DoubleArgumentType.getDouble(ctx, "amount")))));
    }

    private static void registerCasino(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("casino")
                .executes(ctx -> {
                    CasinoMenu.open(ctx.getSource().getPlayerOrException());
                    return 1;
                })
                .then(Commands.literal("menu")
                        .executes(ctx -> {
                            CasinoMenu.open(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                .then(Commands.literal("help")
                        .executes(ctx -> casinoHelp(ctx.getSource())))
                .then(Commands.literal("stats")
                        .executes(ctx -> casinoStats(ctx.getSource())))
                .then(Commands.literal("coinflip")
                        .then(Commands.argument("amount", DoubleArgumentType.doubleArg(1.0))
                                .executes(ctx -> coinflip(ctx.getSource(),
                                        DoubleArgumentType.getDouble(ctx, "amount")))))
                .then(Commands.literal("slots")
                        .then(Commands.argument("amount", DoubleArgumentType.doubleArg(1.0))
                                .executes(ctx -> casinoSlots(ctx.getSource(),
                                        DoubleArgumentType.getDouble(ctx, "amount")))))
                .then(Commands.literal("dice")
                        .then(Commands.argument("amount", DoubleArgumentType.doubleArg(1.0))
                                .then(Commands.argument("number", IntegerArgumentType.integer(1, 6))
                                        .executes(ctx -> casinoDice(ctx.getSource(),
                                                DoubleArgumentType.getDouble(ctx, "amount"),
                                                IntegerArgumentType.getInteger(ctx, "number"))))))
                .then(Commands.literal("roulette")
                        .then(Commands.argument("amount", DoubleArgumentType.doubleArg(1.0))
                                .then(Commands.argument("color", StringArgumentType.word())
                                        .executes(ctx -> casinoRoulette(ctx.getSource(),
                                                DoubleArgumentType.getDouble(ctx, "amount"),
                                                StringArgumentType.getString(ctx, "color"))))))
                .then(Commands.literal("highlow")
                        .then(Commands.argument("amount", DoubleArgumentType.doubleArg(1.0))
                                .then(Commands.argument("choice", StringArgumentType.word())
                                        .executes(ctx -> casinoHighLow(ctx.getSource(),
                                                DoubleArgumentType.getDouble(ctx, "amount"),
                                                StringArgumentType.getString(ctx, "choice")))))));
    }

    private static void registerSellBooster(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("sellbooster")
                .executes(ctx -> sellBoosterStatus(ctx.getSource()))
                .then(Commands.literal("status")
                        .executes(ctx -> sellBoosterStatus(ctx.getSource())))
                .then(Commands.literal("clear")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> {
                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                    SugaryServices.data(ctx.getSource().getServer()).sellBoosters().clear(target.getUUID());
                                    success(ctx.getSource(), "Cleared sell booster for " + playerName(target) + ".");
                                    return 1;
                                })))
                .then(Commands.literal("give")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("multiplier", DoubleArgumentType.doubleArg(1.01, 100.0))
                                        .then(Commands.argument("minutes", IntegerArgumentType.integer(1, 10080))
                                                .executes(ctx -> giveSellBooster(ctx.getSource(),
                                                        EntityArgument.getPlayer(ctx, "player"),
                                                        DoubleArgumentType.getDouble(ctx, "multiplier"),
                                                        IntegerArgumentType.getInteger(ctx, "minutes"))))))));
    }

    private static int bankStatus(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SugaryData data = SugaryServices.data(source.getServer());
        success(source, "Wallet: " + data.economy().format(data.economy().balance(player.getUUID()))
                + " | Bank: " + data.economy().format(data.bank().balance(player.getUUID()))
                + " | Daily interest: 1% up to " + data.economy().format(BankStore.MAX_INTEREST) + ".");
        return 1;
    }

    private static int bankDeposit(CommandSourceStack source, double amount)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SugaryData data = SugaryServices.data(source.getServer());
        if (!data.economy().withdraw(player.getUUID(), amount)) {
            failure(source, "You do not have enough money to deposit that.");
            return 0;
        }
        data.bank().deposit(player.getUUID(), amount);
        BalanceHudSync.sync(player);
        success(source, "Deposited " + data.economy().format(amount) + ". Bank balance: "
                + data.economy().format(data.bank().balance(player.getUUID())) + ".");
        return 1;
    }

    private static int bankWithdraw(CommandSourceStack source, double amount)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SugaryData data = SugaryServices.data(source.getServer());
        if (!data.bank().withdraw(player.getUUID(), amount)) {
            failure(source, "You do not have enough money in the bank.");
            return 0;
        }
        data.economy().deposit(player.getUUID(), amount);
        BalanceHudSync.sync(player);
        success(source, "Withdrew " + data.economy().format(amount) + ". Bank balance: "
                + data.economy().format(data.bank().balance(player.getUUID())) + ".");
        return 1;
    }

    private static int bankInterest(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SugaryData data = SugaryServices.data(source.getServer());
        BankStore.InterestResult result = data.bank().claimInterest(player.getUUID(), System.currentTimeMillis());
        if (!result.ready()) {
            failure(source, "Bank interest is ready in " + formatDuration(result.remainingMillis()) + ".");
            return 0;
        }
        success(source, "Claimed " + data.economy().format(result.reward()) + " bank interest. Bank balance: "
                + data.economy().format(data.bank().balance(player.getUUID())) + ".");
        return 1;
    }

    private static int bankTop(CommandSourceStack source, int page) {
        SugaryData data = SugaryServices.data(source.getServer());
        List<Map.Entry<UUID, Double>> entries = new ArrayList<>(data.bank().balances().entrySet());
        entries.sort(Map.Entry.<UUID, Double>comparingByValue().reversed());
        if (entries.isEmpty()) {
            failure(source, "No bank balances have been saved yet.");
            return 0;
        }
        int perPage = 10;
        int pages = Math.max(1, (int) Math.ceil(entries.size() / (double) perPage));
        int current = Math.max(1, Math.min(page, pages));
        success(source, "Bank Top page " + current + "/" + pages);
        int start = (current - 1) * perPage;
        for (int i = start; i < Math.min(start + perPage, entries.size()); i++) {
            int rank = i + 1;
            Map.Entry<UUID, Double> entry = entries.get(i);
            source.sendSuccess(() -> Component.literal("  #" + rank + " " + displayName(source, entry.getKey())
                    + " - " + data.economy().format(entry.getValue())).withStyle(ChatFormatting.YELLOW), false);
        }
        return 1;
    }

    private static int jobsList(CommandSourceStack source) {
        SugaryData data = SugaryServices.data(source.getServer());
        source.sendSuccess(() -> Component.literal("[Sugary] Jobs").withStyle(ChatFormatting.GREEN), false);
        for (JobStore.JobType type : JobStore.JobType.values()) {
            source.sendSuccess(() -> Component.literal("  " + type.name().toLowerCase(java.util.Locale.ROOT)
                    + " - " + type.description() + " - " + data.economy().format(type.reward())
                    + " per /jobs work").withStyle(ChatFormatting.YELLOW), false);
        }
        return 1;
    }

    private static int jobsInfo(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SugaryData data = SugaryServices.data(source.getServer());
        JobStore.PlayerJob job = data.jobs().get(player.getUUID());
        if (job == null) {
            failure(source, "You do not have a job. Use /jobs list then /jobs join <job>.");
            return 0;
        }
        success(source, "Job: " + job.type().name().toLowerCase(java.util.Locale.ROOT)
                + " | Paycheck: " + data.economy().format(job.type().reward())
                + " | Total earned: " + data.economy().format(job.totalEarned()) + ".");
        return 1;
    }

    private static int jobsJoin(CommandSourceStack source, String input)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        JobStore.JobType type = JobStore.JobType.parse(input);
        if (type == null) {
            failure(source, "Unknown job. Use /jobs list.");
            return 0;
        }
        SugaryServices.data(source.getServer()).jobs().join(player.getUUID(), type);
        success(source, "Joined job " + type.name().toLowerCase(java.util.Locale.ROOT)
                + ". Use /jobs work every 10 minutes for a paycheck.");
        return 1;
    }

    private static int jobsLeave(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!SugaryServices.data(source.getServer()).jobs().leave(player.getUUID())) {
            failure(source, "You do not have a job.");
            return 0;
        }
        success(source, "Left your job.");
        return 1;
    }

    private static int jobsWork(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SugaryData data = SugaryServices.data(source.getServer());
        JobStore.WorkResult result = data.jobs().work(player.getUUID(), System.currentTimeMillis());
        if (result.type() == null) {
            failure(source, "You need a job first. Use /jobs list then /jobs join <job>.");
            return 0;
        }
        if (!result.ready()) {
            failure(source, "Your next job paycheck is ready in " + formatDuration(result.remainingMillis()) + ".");
            return 0;
        }
        data.economy().deposit(player.getUUID(), result.reward());
        BalanceHudSync.sync(player);
        success(source, "Worked as " + result.type().name().toLowerCase(java.util.Locale.ROOT)
                + " and earned " + data.economy().format(result.reward()) + ".");
        return 1;
    }

    private static int loanStatus(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SugaryData data = SugaryServices.data(source.getServer());
        LoanStore.Loan loan = data.loans().get(player.getUUID());
        if (loan == null) {
            success(source, "You have no active loan. Borrow up to " + data.economy().format(LoanStore.MAX_PRINCIPAL)
                    + " with /loan borrow <amount>.");
            return 1;
        }
        success(source, "Active loan: borrowed " + data.economy().format(loan.principal())
                + ", remaining " + data.economy().format(loan.remaining()) + " including 10% interest.");
        return 1;
    }

    private static int loanBorrow(CommandSourceStack source, double amount)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SugaryData data = SugaryServices.data(source.getServer());
        if (data.loans().get(player.getUUID()) != null) {
            failure(source, "You already have an active loan. Repay it before borrowing again.");
            return 0;
        }
        LoanStore.Loan loan = data.loans().borrow(player.getUUID(), amount);
        data.economy().deposit(player.getUUID(), amount);
        BalanceHudSync.sync(player);
        success(source, "Borrowed " + data.economy().format(amount) + ". You must repay "
                + data.economy().format(loan.remaining()) + ".");
        return 1;
    }

    private static int loanRepay(CommandSourceStack source, double amount)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SugaryData data = SugaryServices.data(source.getServer());
        LoanStore.Loan loan = data.loans().get(player.getUUID());
        if (loan == null) {
            failure(source, "You do not have an active loan.");
            return 0;
        }
        double payment = Math.min(amount, loan.remaining());
        if (!data.economy().withdraw(player.getUUID(), payment)) {
            failure(source, "You do not have enough money to repay that much.");
            return 0;
        }
        LoanStore.RepayResult result = data.loans().repay(player.getUUID(), payment);
        BalanceHudSync.sync(player);
        if (result.complete()) {
            success(source, "Paid " + data.economy().format(result.amount()) + " and fully repaid your loan.");
        } else {
            success(source, "Paid " + data.economy().format(result.amount()) + ". Remaining loan: "
                    + data.economy().format(result.remaining()) + ".");
        }
        return 1;
    }

    private static int loanClear(CommandSourceStack source, ServerPlayer target) {
        if (!SugaryServices.data(source.getServer()).loans().clear(target.getUUID())) {
            failure(source, playerName(target) + " has no active loan.");
            return 0;
        }
        success(source, "Cleared loan for " + playerName(target) + ".");
        return 1;
    }

    private static int lotteryStatus(CommandSourceStack source) {
        SugaryData data = SugaryServices.data(source.getServer());
        LotteryStore lottery = data.lottery();
        success(source, "Lottery pot: " + data.economy().format(lottery.pot())
                + " | Tickets sold: " + lottery.totalTickets()
                + " | Ticket price: " + data.economy().format(LotteryStore.TICKET_PRICE) + ".");
        if (lottery.lastWinner() != null) {
            source.sendSuccess(() -> Component.literal("  Last winner: " + displayName(source, lottery.lastWinner())
                    + " won " + data.economy().format(lottery.lastPrize()) + ".")
                    .withStyle(ChatFormatting.YELLOW), false);
        }
        source.sendSuccess(() -> Component.literal("  Use /lottery buy [tickets], /lottery odds, or /lottery top.")
                .withStyle(ChatFormatting.GRAY), false);
        return 1;
    }

    private static int lotteryBuy(CommandSourceStack source, int tickets)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SugaryData data = SugaryServices.data(source.getServer());
        double cost = tickets * LotteryStore.TICKET_PRICE;
        if (!data.economy().withdraw(player.getUUID(), cost)) {
            failure(source, "You need " + data.economy().format(cost) + " to buy " + tickets + " lottery ticket(s).");
            return 0;
        }
        data.lottery().buy(player.getUUID(), tickets);
        BalanceHudSync.sync(player);
        success(source, "Bought " + tickets + " lottery ticket(s) for " + data.economy().format(cost)
                + ". Pot is now " + data.economy().format(data.lottery().pot()) + ".");
        return 1;
    }

    private static int lotteryOdds(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SugaryData data = SugaryServices.data(source.getServer());
        int mine = data.lottery().tickets(player.getUUID());
        int total = data.lottery().totalTickets();
        if (total <= 0 || mine <= 0) {
            failure(source, "You have no lottery tickets in the current drawing.");
            return 0;
        }
        double odds = (mine * 100.0) / total;
        success(source, "You have " + mine + "/" + total + " ticket(s), odds "
                + String.format(java.util.Locale.ROOT, "%.2f", odds) + "%.");
        return 1;
    }

    private static int lotteryTop(CommandSourceStack source) {
        SugaryData data = SugaryServices.data(source.getServer());
        List<Map.Entry<UUID, Integer>> entries = new ArrayList<>(data.lottery().tickets().entrySet());
        entries.sort(Map.Entry.<UUID, Integer>comparingByValue().reversed());
        if (entries.isEmpty()) {
            failure(source, "No lottery tickets have been bought yet.");
            return 0;
        }
        success(source, "Lottery ticket leaders");
        for (int i = 0; i < Math.min(10, entries.size()); i++) {
            int rank = i + 1;
            Map.Entry<UUID, Integer> entry = entries.get(i);
            source.sendSuccess(() -> Component.literal("  #" + rank + " " + displayName(source, entry.getKey())
                    + " - " + entry.getValue() + " ticket(s)").withStyle(ChatFormatting.YELLOW), false);
        }
        return 1;
    }

    private static int lotteryDraw(CommandSourceStack source) {
        SugaryData data = SugaryServices.data(source.getServer());
        LotteryStore.DrawResult result = data.lottery().draw();
        if (!result.drawn() || result.winner() == null) {
            failure(source, "Cannot draw lottery yet. No tickets have been sold.");
            return 0;
        }
        data.economy().deposit(result.winner(), result.prize());
        ServerPlayer winner = source.getServer().getPlayerList().getPlayer(result.winner());
        if (winner != null) BalanceHudSync.sync(winner);
        source.getServer().getPlayerList().broadcastSystemMessage(Component.literal("[Sugary] Lottery winner: "
                + displayName(source, result.winner()) + " won " + data.economy().format(result.prize())
                + " from " + result.totalTickets() + " ticket(s)!").withStyle(ChatFormatting.GOLD), false);
        return 1;
    }

    private static int coinflip(CommandSourceStack source, double amount)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        boolean win = ThreadLocalRandom.current().nextBoolean();
        return casinoResolve(source, amount, win ? amount * 2.0 : 0.0,
                "Coinflip landed " + (win ? "heads" : "tails") + ".");
    }

    private static int casinoHelp(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("[Sugary] Casino games").withStyle(ChatFormatting.GREEN), false);
        source.sendSuccess(() -> Component.literal("  /casino slots <amount> - match symbols for up to 15x")
                .withStyle(ChatFormatting.YELLOW), false);
        source.sendSuccess(() -> Component.literal("  /casino dice <amount> <1-6> - exact roll pays 5x")
                .withStyle(ChatFormatting.YELLOW), false);
        source.sendSuccess(() -> Component.literal("  /casino roulette <amount> <red|black|green> - red/black pay 2x, green pays 14x")
                .withStyle(ChatFormatting.YELLOW), false);
        source.sendSuccess(() -> Component.literal("  /casino highlow <amount> <low|high> - low 1-49, high 52-100 pays 2x")
                .withStyle(ChatFormatting.YELLOW), false);
        source.sendSuccess(() -> Component.literal("  /casino coinflip <amount> and /casino stats")
                .withStyle(ChatFormatting.GRAY), false);
        return 1;
    }

    private static int casinoStats(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SugaryData data = SugaryServices.data(source.getServer());
        CasinoStore.Stats stats = data.casino().stats(player.getUUID());
        success(source, "Casino stats: " + stats.games() + " games, " + stats.wins() + " wins, "
                + stats.losses() + " losses, wagered " + data.economy().format(stats.wagered())
                + ", paid " + data.economy().format(stats.paidOut()) + ", profit "
                + data.economy().format(stats.profit()) + ".");
        return 1;
    }

    private static int casinoSlots(CommandSourceStack source, double amount)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        String[] symbols = {"diamond", "emerald", "gold", "redstone", "coal", "netherite"};
        int a = ThreadLocalRandom.current().nextInt(symbols.length);
        int b = ThreadLocalRandom.current().nextInt(symbols.length);
        int c = ThreadLocalRandom.current().nextInt(symbols.length);
        double multiplier = 0.0;
        String result;
        if (a == b && b == c) {
            multiplier = a == symbols.length - 1 ? 15.0 : 8.0;
            result = "triple " + symbols[a];
        } else if (a == b || a == c || b == c) {
            multiplier = 2.0;
            result = "pair";
        } else {
            result = "no match";
        }
        return casinoResolve(source, amount, amount * multiplier,
                "Slots rolled [" + symbols[a] + " | " + symbols[b] + " | " + symbols[c] + "] " + result + ".");
    }

    private static int casinoDice(CommandSourceStack source, double amount, int guess)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        int roll = ThreadLocalRandom.current().nextInt(1, 7);
        double payout = roll == guess ? amount * 5.0 : 0.0;
        return casinoResolve(source, amount, payout, "Dice rolled " + roll + ". You guessed " + guess + ".");
    }

    private static int casinoRoulette(CommandSourceStack source, double amount, String color)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        String guess = color.toLowerCase(java.util.Locale.ROOT);
        if (!guess.equals("red") && !guess.equals("black") && !guess.equals("green")) {
            failure(source, "Choose red, black, or green.");
            return 0;
        }
        int roll = ThreadLocalRandom.current().nextInt(37);
        String landed = roll == 0 ? "green" : roll % 2 == 0 ? "black" : "red";
        double multiplier = guess.equals(landed) ? (landed.equals("green") ? 14.0 : 2.0) : 0.0;
        return casinoResolve(source, amount, amount * multiplier,
                "Roulette landed " + landed + " " + roll + ". You picked " + guess + ".");
    }

    private static int casinoHighLow(CommandSourceStack source, double amount, String choice)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        String guess = choice.toLowerCase(java.util.Locale.ROOT);
        if (!guess.equals("low") && !guess.equals("high")) {
            failure(source, "Choose low or high.");
            return 0;
        }
        int roll = ThreadLocalRandom.current().nextInt(1, 101);
        boolean win = (guess.equals("low") && roll <= 49) || (guess.equals("high") && roll >= 52);
        return casinoResolve(source, amount, win ? amount * 2.0 : 0.0,
                "High-low rolled " + roll + ". You picked " + guess + ".");
    }

    private static int casinoResolve(CommandSourceStack source, double wager, double payout, String detail)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SugaryData data = SugaryServices.data(source.getServer());
        if (!data.economy().withdraw(player.getUUID(), wager)) {
            failure(source, "You do not have enough money for that casino bet.");
            return 0;
        }
        if (payout > 0.0) {
            data.economy().deposit(player.getUUID(), payout);
        }
        data.casino().record(player.getUUID(), wager, payout);
        BalanceHudSync.sync(player);
        if (payout > wager) {
            success(source, detail + " You won " + data.economy().format(payout)
                    + " total, profit " + data.economy().format(payout - wager) + ".");
            if (payout >= wager * 10.0) {
                source.getServer().getPlayerList().broadcastSystemMessage(Component.literal("[Sugary] "
                        + playerName(player) + " hit a casino jackpot for " + data.economy().format(payout) + "!")
                        .withStyle(ChatFormatting.GOLD), false);
            }
        } else if (payout == wager) {
            success(source, detail + " Push. Your wager was returned.");
        } else {
            failure(source, detail + " You lost " + data.economy().format(wager) + ".");
        }
        return 1;
    }

    private static int sellBoosterStatus(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SellBoosterStore.Boost boost = SugaryServices.data(source.getServer()).sellBoosters().boost(player.getUUID());
        if (!boost.active()) {
            success(source, "You do not have an active sell booster.");
            return 1;
        }
        success(source, "Active sell booster: " + boost.multiplier() + "x for "
                + formatDuration(boost.remainingMillis()) + ".");
        return 1;
    }

    private static int giveSellBooster(CommandSourceStack source, ServerPlayer target, double multiplier, int minutes) {
        SugaryServices.data(source.getServer()).sellBoosters().activate(target.getUUID(), multiplier, minutes * 60_000L);
        success(source, "Gave " + playerName(target) + " a " + multiplier + "x sell booster for " + minutes + " minutes.");
        target.sendSystemMessage(Component.literal("[Sugary] You received a " + multiplier
                + "x sell booster for " + minutes + " minutes.").withStyle(ChatFormatting.GREEN));
        return 1;
    }

    private static void registerShards(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("shards")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    ShardStore shards = SugaryServices.data(ctx.getSource().getServer()).shards();
                    success(ctx.getSource(), "You have " + shards.format(shards.balance(player.getUUID())) + ".");
                    return 1;
                })
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> {
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                            ShardStore shards = SugaryServices.data(ctx.getSource().getServer()).shards();
                            success(ctx.getSource(), playerName(target) + " has "
                                    + shards.format(shards.balance(target.getUUID())) + ".");
                            return 1;
                        }))
                .then(Commands.literal("give")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                        .executes(ctx -> adminShards(ctx.getSource(), "give",
                                                EntityArgument.getPlayer(ctx, "player"),
                                                IntegerArgumentType.getInteger(ctx, "amount"))))))
                .then(Commands.literal("set")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                        .executes(ctx -> adminShards(ctx.getSource(), "set",
                                                EntityArgument.getPlayer(ctx, "player"),
                                                IntegerArgumentType.getInteger(ctx, "amount"))))))
                .then(Commands.literal("take")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                .executes(ctx -> adminShards(ctx.getSource(), "take",
                                        EntityArgument.getPlayer(ctx, "player"),
                                        IntegerArgumentType.getInteger(ctx, "amount")))))));
    }

    private static void registerShardTop(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("shardtop")
                .executes(ctx -> shardTop(ctx.getSource(), 1))
                .then(Commands.argument("page", IntegerArgumentType.integer(1))
                        .executes(ctx -> shardTop(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "page")))));
    }

    private static int balanceTop(CommandSourceStack source, int page) {
        SugaryData data = SugaryServices.data(source.getServer());
        Map<UUID, Double> balances = data.economy().balances();
        for (ServerPlayer player : source.getServer().getPlayerList().getPlayers()) {
            balances.putIfAbsent(player.getUUID(), data.economy().balance(player.getUUID()));
        }
        List<Map.Entry<UUID, Double>> entries = new ArrayList<>(balances.entrySet());
        entries.sort(Map.Entry.<UUID, Double>comparingByValue().reversed());
        int perPage = 10;
        int pages = Math.max(1, (int) Math.ceil(entries.size() / (double) perPage));
        int current = Math.max(1, Math.min(page, pages));
        success(source, "Balance Top page " + current + "/" + pages);
        int start = (current - 1) * perPage;
        for (int i = start; i < Math.min(start + perPage, entries.size()); i++) {
            int rank = i + 1;
            Map.Entry<UUID, Double> entry = entries.get(i);
            source.sendSuccess(() -> Component.literal("  #" + rank + " " + displayName(source, entry.getKey())
                    + " - " + data.economy().format(entry.getValue())).withStyle(ChatFormatting.YELLOW), false);
        }
        return 1;
    }

    private static int shardTop(CommandSourceStack source, int page) {
        SugaryData data = SugaryServices.data(source.getServer());
        Map<UUID, Integer> balances = data.shards().balances();
        for (ServerPlayer player : source.getServer().getPlayerList().getPlayers()) {
            balances.putIfAbsent(player.getUUID(), data.shards().balance(player.getUUID()));
        }
        List<Map.Entry<UUID, Integer>> entries = new ArrayList<>(balances.entrySet());
        entries.sort(Map.Entry.<UUID, Integer>comparingByValue().reversed());
        int perPage = 10;
        int pages = Math.max(1, (int) Math.ceil(entries.size() / (double) perPage));
        int current = Math.max(1, Math.min(page, pages));
        success(source, "Shard Top page " + current + "/" + pages);
        int start = (current - 1) * perPage;
        for (int i = start; i < Math.min(start + perPage, entries.size()); i++) {
            int rank = i + 1;
            Map.Entry<UUID, Integer> entry = entries.get(i);
            source.sendSuccess(() -> Component.literal("  #" + rank + " " + displayName(source, entry.getKey())
                    + " - " + data.shards().format(entry.getValue())).withStyle(ChatFormatting.YELLOW), false);
        }
        return 1;
    }

    private static void registerAfk(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("afk")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    boolean enabled = AfkManager.toggle(player);
                    success(ctx.getSource(), enabled
                            ? "AFK shard earning enabled. You earn 1 shard per minute."
                            : "AFK shard earning disabled.");
                    return 1;
                }));
    }

    private static void registerShop(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("shop")
                .executes(ctx -> {
                    ShardShopMenu.open(ctx.getSource().getPlayerOrException());
                    return 1;
                }));
    }

    private static void registerVault(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("vault")
                .executes(ctx -> {
                    VaultMenu.open(ctx.getSource().getPlayerOrException());
                    return 1;
                }));
    }

    private static void registerDaily(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("daily")
                .executes(ctx -> claimDaily(ctx.getSource())));
    }

    private static void registerHomes(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("sethome")
                .executes(ctx -> setHome(ctx.getSource(), "home"))
                .then(Commands.argument("name", StringArgumentType.word())
                        .executes(ctx -> setHome(ctx.getSource(), StringArgumentType.getString(ctx, "name")))));
        dispatcher.register(Commands.literal("home")
                .executes(ctx -> goHome(ctx.getSource(), "home"))
                .then(Commands.argument("name", StringArgumentType.word())
                        .executes(ctx -> goHome(ctx.getSource(), StringArgumentType.getString(ctx, "name")))));
        dispatcher.register(Commands.literal("delhome")
                .executes(ctx -> deleteHome(ctx.getSource(), "home"))
                .then(Commands.argument("name", StringArgumentType.word())
                        .executes(ctx -> deleteHome(ctx.getSource(), StringArgumentType.getString(ctx, "name")))));
        dispatcher.register(Commands.literal("homes")
                .executes(ctx -> listHomes(ctx.getSource())));
    }

    private static void registerSpawn(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("spawn")
                .executes(ctx -> goSpawn(ctx.getSource())));
        dispatcher.register(Commands.literal("setspawn")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .executes(ctx -> setSpawn(ctx.getSource())));
    }

    private static void registerWarps(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("warp")
                .executes(ctx -> listWarps(ctx.getSource()))
                .then(Commands.argument("name", StringArgumentType.word())
                        .executes(ctx -> goWarp(ctx.getSource(), StringArgumentType.getString(ctx, "name")))));
        dispatcher.register(Commands.literal("warps")
                .executes(ctx -> listWarps(ctx.getSource())));
        dispatcher.register(Commands.literal("setwarp")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.argument("name", StringArgumentType.word())
                        .executes(ctx -> setWarp(ctx.getSource(), StringArgumentType.getString(ctx, "name")))));
        dispatcher.register(Commands.literal("delwarp")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.argument("name", StringArgumentType.word())
                        .executes(ctx -> deleteWarp(ctx.getSource(), StringArgumentType.getString(ctx, "name")))));
    }

    private static void registerBack(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("back")
                .executes(ctx -> goBack(ctx.getSource())));
    }

    private static void registerTeleportRequests(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("tpa")
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> requestTeleport(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))));
        dispatcher.register(Commands.literal("tpaccept")
                .executes(ctx -> acceptTeleport(ctx.getSource())));
        dispatcher.register(Commands.literal("tpdeny")
                .executes(ctx -> denyTeleport(ctx.getSource())));
    }

    private static void registerPlaytime(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("playtime")
                .executes(ctx -> showPlaytime(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> showPlaytime(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))));
    }

    private static void registerTrash(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("trash")
                .executes(ctx -> {
                    TrashMenu.open(ctx.getSource().getPlayerOrException());
                    return 1;
                }));
    }

    private static void registerBounty(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("bounty")
                .executes(ctx -> listBounties(ctx.getSource()))
                .then(Commands.literal("list")
                        .executes(ctx -> listBounties(ctx.getSource())))
                .then(Commands.literal("set")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("amount", DoubleArgumentType.doubleArg(1.0))
                                        .executes(ctx -> setBounty(ctx.getSource(),
                                                EntityArgument.getPlayer(ctx, "player"),
                                                DoubleArgumentType.getDouble(ctx, "amount"))))))
                .then(Commands.literal("clear")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> clearBounty(ctx.getSource(),
                                        EntityArgument.getPlayer(ctx, "player"))))));
    }

    private static int claimDaily(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SugaryData data = SugaryServices.data(source.getServer());
        DailyRewardStore.Result result = data.dailyRewards().claim(player.getUUID(), System.currentTimeMillis());
        if (!result.ready()) {
            failure(source, "Daily reward is ready in " + formatDuration(result.remainingMillis()) + ".");
            return 0;
        }
        data.economy().deposit(player.getUUID(), result.reward());
        BalanceHudSync.sync(player);
        success(source, "Claimed daily reward " + data.economy().format(result.reward())
                + " (streak " + result.streak() + ").");
        return 1;
    }

    private static int setHome(CommandSourceStack source, String inputName)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        String name = HomeStore.normalize(inputName);
        HomeStore.Home home = new HomeStore.Home(player.level().dimension().identifier().toString(),
                player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        SugaryServices.data(source.getServer()).homes().set(player.getUUID(), name, home);
        success(source, "Set home '" + name + "'.");
        return 1;
    }

    private static int goHome(CommandSourceStack source, String inputName)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        String name = HomeStore.normalize(inputName);
        HomeStore.Home home = SugaryServices.data(source.getServer()).homes().get(player.getUUID(), name);
        if (home == null) {
            failure(source, "Home '" + name + "' does not exist.");
            return 0;
        }
        return teleportToSavedLocation(source, player, home, "Teleported to home '" + name + "'.",
                "Home dimension is not loaded.");
    }

    private static int deleteHome(CommandSourceStack source, String inputName)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        String name = HomeStore.normalize(inputName);
        if (!SugaryServices.data(source.getServer()).homes().remove(player.getUUID(), name)) {
            failure(source, "Home '" + name + "' does not exist.");
            return 0;
        }
        success(source, "Deleted home '" + name + "'.");
        return 1;
    }

    private static int listHomes(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Map<String, HomeStore.Home> homes = SugaryServices.data(source.getServer()).homes().homes(player.getUUID());
        if (homes.isEmpty()) {
            failure(source, "You have no homes. Use /sethome first.");
            return 0;
        }
        success(source, "Homes: " + String.join(", ", homes.keySet()));
        return 1;
    }

    private static int setSpawn(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        HomeStore.Home spawn = currentLocation(player);
        SugaryServices.data(source.getServer()).spawn().set(spawn);
        success(source, "Set the server spawn.");
        return 1;
    }

    private static int goSpawn(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        HomeStore.Home spawn = SugaryServices.data(source.getServer()).spawn().spawn();
        if (spawn == null) {
            ServerLevel overworld = source.getServer().overworld();
            var respawn = overworld.getRespawnData();
            BlockPos pos = respawn.pos();
            spawn = new HomeStore.Home(respawn.dimension().identifier().toString(),
                    pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, respawn.yaw(), respawn.pitch());
        }
        return teleportToSavedLocation(source, player, spawn, "Teleported to spawn.",
                "Spawn dimension is not loaded.");
    }

    private static int setWarp(CommandSourceStack source, String inputName)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        String name = WarpStore.normalize(inputName);
        SugaryServices.data(source.getServer()).warps().set(name, currentLocation(player));
        success(source, "Set warp '" + name + "'.");
        return 1;
    }

    private static int goWarp(CommandSourceStack source, String inputName)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        String name = WarpStore.normalize(inputName);
        HomeStore.Home warp = SugaryServices.data(source.getServer()).warps().get(name);
        if (warp == null) {
            failure(source, "Warp '" + name + "' does not exist.");
            return 0;
        }
        return teleportToSavedLocation(source, player, warp, "Teleported to warp '" + name + "'.",
                "Warp dimension is not loaded.");
    }

    private static int deleteWarp(CommandSourceStack source, String inputName) {
        String name = WarpStore.normalize(inputName);
        if (!SugaryServices.data(source.getServer()).warps().remove(name)) {
            failure(source, "Warp '" + name + "' does not exist.");
            return 0;
        }
        success(source, "Deleted warp '" + name + "'.");
        return 1;
    }

    private static int listWarps(CommandSourceStack source) {
        Map<String, HomeStore.Home> warps = SugaryServices.data(source.getServer()).warps().warps();
        if (warps.isEmpty()) {
            failure(source, "There are no warps yet.");
            return 0;
        }
        success(source, "Warps: " + String.join(", ", warps.keySet()));
        return 1;
    }

    private static int goBack(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        HomeStore.Home back = BackManager.get(player);
        if (back == null) {
            failure(source, "No death location has been saved yet.");
            return 0;
        }
        return teleportToSavedLocation(source, player, back, "Teleported to your last death location.",
                "Death location dimension is not loaded.");
    }

    private static int requestTeleport(CommandSourceStack source, ServerPlayer target)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer requester = source.getPlayerOrException();
        if (requester.getUUID().equals(target.getUUID())) {
            failure(source, "You cannot send a teleport request to yourself.");
            return 0;
        }
        TeleportRequestManager.request(requester, target);
        success(source, "Sent a teleport request to " + playerName(target) + ".");
        target.sendSystemMessage(Component.literal("[Sugary] " + playerName(requester)
                + " wants to teleport to you. Use /tpaccept or /tpdeny within 60 seconds.")
                .withStyle(ChatFormatting.YELLOW));
        return 1;
    }

    private static int acceptTeleport(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer target = source.getPlayerOrException();
        TeleportRequestManager.Request request = TeleportRequestManager.consume(target);
        if (request == null) {
            failure(source, "You do not have an active teleport request.");
            return 0;
        }
        ServerPlayer requester = source.getServer().getPlayerList().getPlayer(request.requester());
        if (requester == null) {
            failure(source, "That player is no longer online.");
            return 0;
        }
        requester.teleportTo((ServerLevel) target.level(), target.getX(), target.getY(), target.getZ(),
                Set.of(), target.getYRot(), target.getXRot(), true);
        success(source, "Accepted " + playerName(requester) + "'s teleport request.");
        requester.sendSystemMessage(Component.literal("[Sugary] Teleported to " + playerName(target) + ".")
                .withStyle(ChatFormatting.GREEN));
        return 1;
    }

    private static int denyTeleport(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer target = source.getPlayerOrException();
        TeleportRequestManager.Request request = TeleportRequestManager.deny(target);
        if (request == null) {
            failure(source, "You do not have an active teleport request.");
            return 0;
        }
        ServerPlayer requester = source.getServer().getPlayerList().getPlayer(request.requester());
        if (requester != null) {
            requester.sendSystemMessage(Component.literal("[Sugary] " + playerName(target)
                    + " denied your teleport request.").withStyle(ChatFormatting.RED));
        }
        success(source, "Denied the teleport request.");
        return 1;
    }

    private static int showPlaytime(CommandSourceStack source, ServerPlayer target) {
        int ticks = target.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME));
        success(source, playerName(target) + " has played for " + formatDuration(ticks * 50L) + ".");
        return 1;
    }

    private static HomeStore.Home currentLocation(ServerPlayer player) {
        return new HomeStore.Home(player.level().dimension().identifier().toString(),
                player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
    }

    private static int teleportToSavedLocation(CommandSourceStack source, ServerPlayer player,
                                               HomeStore.Home location, String successMessage,
                                               String unloadedMessage) {
        ServerLevel level = source.getServer().getLevel(location.dimensionKey());
        if (level == null) {
            failure(source, unloadedMessage);
            return 0;
        }
        player.teleportTo(level, location.x(), location.y(), location.z(), Set.of(),
                location.yaw(), location.pitch(), true);
        success(source, successMessage);
        return 1;
    }

    private static int setBounty(CommandSourceStack source, ServerPlayer target, double amount)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (player.getUUID().equals(target.getUUID())) {
            failure(source, "You cannot place a bounty on yourself.");
            return 0;
        }
        SugaryData data = SugaryServices.data(source.getServer());
        if (!data.economy().withdraw(player.getUUID(), amount)) {
            failure(source, "You do not have enough money for that bounty.");
            return 0;
        }
        data.bounties().add(target.getUUID(), amount);
        BalanceHudSync.sync(player);
        success(source, "Placed " + data.economy().format(amount) + " bounty on " + playerName(target)
                + ". Total bounty: " + data.economy().format(data.bounties().bounty(target.getUUID())) + ".");
        target.sendSystemMessage(Component.literal("[Sugary] A bounty was placed on you: "
                + data.economy().format(data.bounties().bounty(target.getUUID())) + ".").withStyle(ChatFormatting.RED));
        return 1;
    }

    private static int clearBounty(CommandSourceStack source, ServerPlayer target) {
        SugaryServices.data(source.getServer()).bounties().clear(target.getUUID());
        success(source, "Cleared bounty for " + playerName(target) + ".");
        return 1;
    }

    private static int listBounties(CommandSourceStack source) {
        SugaryData data = SugaryServices.data(source.getServer());
        List<Map.Entry<UUID, Double>> entries = new ArrayList<>(data.bounties().bounties().entrySet());
        entries.sort(Map.Entry.<UUID, Double>comparingByValue().reversed());
        if (entries.isEmpty()) {
            failure(source, "There are no active bounties.");
            return 0;
        }
        success(source, "Active bounties");
        for (int i = 0; i < Math.min(10, entries.size()); i++) {
            Map.Entry<UUID, Double> entry = entries.get(i);
            source.sendSuccess(() -> Component.literal("  " + displayName(source, entry.getKey()) + " - "
                    + data.economy().format(entry.getValue())).withStyle(ChatFormatting.YELLOW), false);
        }
        return 1;
    }

    private static void registerUnsafeEnchant(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("unsafeenchant")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("all")
                        .executes(ctx -> unsafeEnchantAll(ctx.getSource(), -1))
                        .then(Commands.argument("level", IntegerArgumentType.integer(1, 255))
                                .executes(ctx -> unsafeEnchantAll(ctx.getSource(),
                                        IntegerArgumentType.getInteger(ctx, "level")))))
                .then(Commands.argument("enchantment", StringArgumentType.word())
                        .executes(ctx -> unsafeEnchantOne(ctx.getSource(),
                                StringArgumentType.getString(ctx, "enchantment"), -1))
                        .then(Commands.argument("level", IntegerArgumentType.integer(1, 255))
                                .executes(ctx -> unsafeEnchantOne(ctx.getSource(),
                                        StringArgumentType.getString(ctx, "enchantment"),
                                        IntegerArgumentType.getInteger(ctx, "level"))))));
    }

    private static void registerSell(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("sell")
                .executes(ctx -> sellHand(ctx.getSource()))
                .then(Commands.literal("hand").executes(ctx -> sellHand(ctx.getSource())))
                .then(Commands.literal("all").executes(ctx -> sellAll(ctx.getSource()))));
    }

    private static void registerAutoSell(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("autosell")
                .executes(ctx -> autoSellStatus(ctx.getSource()))
                .then(Commands.literal("toggle")
                        .executes(ctx -> autoSellToggle(ctx.getSource())))
                .then(Commands.literal("on")
                        .executes(ctx -> autoSellEnabled(ctx.getSource(), true)))
                .then(Commands.literal("off")
                        .executes(ctx -> autoSellEnabled(ctx.getSource(), false)))
                .then(Commands.literal("add")
                        .executes(ctx -> autoSellAddHand(ctx.getSource()))
                        .then(Commands.literal("hand")
                                .executes(ctx -> autoSellAddHand(ctx.getSource())))
                        .then(Commands.argument("item", StringArgumentType.word())
                                .executes(ctx -> autoSellAddItem(ctx.getSource(),
                                        StringArgumentType.getString(ctx, "item")))))
                .then(Commands.literal("remove")
                        .executes(ctx -> autoSellRemoveHand(ctx.getSource()))
                        .then(Commands.literal("hand")
                                .executes(ctx -> autoSellRemoveHand(ctx.getSource())))
                        .then(Commands.argument("item", StringArgumentType.word())
                                .executes(ctx -> autoSellRemoveItem(ctx.getSource(),
                                        StringArgumentType.getString(ctx, "item")))))
                .then(Commands.literal("list")
                        .executes(ctx -> autoSellList(ctx.getSource())))
                .then(Commands.literal("clear")
                        .executes(ctx -> autoSellClear(ctx.getSource()))));
    }

    private static int sellHand(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemStack hand = player.getMainHandItem();
        if (hand.isEmpty() || hand.is(Items.AIR)) {
            failure(source, "Hold an item to sell it.");
            return 0;
        }
        int count = hand.getCount();
        SugaryData data = SugaryServices.data(source.getServer());
        EconomyStore economy = data.economy();
        Item item = hand.getItem();
        SellPriceCalculator.SalePrice salePrice = new SellPriceCalculator(data.prices()).calculate(item, count);
        double multiplier = data.sellBoosters().multiplier(player.getUUID());
        double total = salePrice.total() * multiplier;
        double unitPrice = salePrice.unitPrice() * multiplier;
        hand.shrink(count);
        economy.deposit(player.getUUID(), total);
        data.auctions().addServerListing(item, count, total);
        BalanceHudSync.sync(player);
        String boostText = multiplier > 1.0 ? " with " + multiplier + "x booster" : "";
        success(source, "Sold " + count + "x " + itemName(item) + " at " + economy.format(unitPrice)
                + " each for " + economy.format(total) + boostText + " and listed it on /ah from the server.");
        return 1;
    }

    private static int unsafeEnchantOne(CommandSourceStack source, String enchantmentInput, int requestedLevel)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty() || stack.is(Items.AIR)) {
            failure(source, "Hold an item to unsafe enchant it.");
            return 0;
        }
        Holder.Reference<Enchantment> enchantment = findEnchantment(source, enchantmentInput);
        if (enchantment == null) {
            failure(source, "Unknown enchantment: " + enchantmentInput);
            return 0;
        }
        int level = requestedLevel > 0 ? requestedLevel : enchantment.value().getMaxLevel();
        UnsafeEnchanting.add(stack, enchantment, level);
        success(source, "Applied unsafe enchant " + enchantment.key() + " " + level + " to your held item.");
        return 1;
    }

    private static int autoSellStatus(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        AutoSellStore autoSell = SugaryServices.data(source.getServer()).autoSell();
        int count = autoSell.list(player.getUUID()).size();
        success(source, "AutoSell is " + (autoSell.enabled(player.getUUID()) ? "ON" : "OFF")
                + " with " + count + " item type(s). Use /autosell add hand while holding an item.");
        return 1;
    }

    private static int autoSellToggle(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        AutoSellStore autoSell = SugaryServices.data(source.getServer()).autoSell();
        boolean enabled = !autoSell.enabled(player.getUUID());
        autoSell.setEnabled(player.getUUID(), enabled);
        success(source, "AutoSell is now " + (enabled ? "ON" : "OFF") + ".");
        return 1;
    }

    private static int autoSellEnabled(CommandSourceStack source, boolean enabled)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SugaryServices.data(source.getServer()).autoSell().setEnabled(player.getUUID(), enabled);
        success(source, "AutoSell is now " + (enabled ? "ON" : "OFF") + ".");
        return 1;
    }

    private static int autoSellAddHand(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemStack hand = player.getMainHandItem();
        if (hand.isEmpty() || hand.is(Items.AIR)) {
            failure(source, "Hold an item to add it to AutoSell.");
            return 0;
        }
        return autoSellAdd(source, player, hand.getItem());
    }

    private static int autoSellAddItem(CommandSourceStack source, String itemInput)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Item item = InventoryUtil.parseItem(itemInput);
        if (item == null) {
            failure(source, "Unknown item: " + itemInput);
            return 0;
        }
        return autoSellAdd(source, player, item);
    }

    private static int autoSellAdd(CommandSourceStack source, ServerPlayer player, Item item) {
        SugaryData data = SugaryServices.data(source.getServer());
        boolean added = data.autoSell().add(player.getUUID(), item);
        data.autoSell().setEnabled(player.getUUID(), true);
        success(source, (added ? "Added " : "Already tracking ") + itemName(item)
                + " for AutoSell at " + data.economy().format(data.prices().price(item)) + " each. AutoSell is ON.");
        return 1;
    }

    private static int autoSellRemoveHand(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemStack hand = player.getMainHandItem();
        if (hand.isEmpty() || hand.is(Items.AIR)) {
            failure(source, "Hold an item to remove it from AutoSell.");
            return 0;
        }
        return autoSellRemove(source, player, hand.getItem());
    }

    private static int autoSellRemoveItem(CommandSourceStack source, String itemInput)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Item item = InventoryUtil.parseItem(itemInput);
        if (item == null) {
            failure(source, "Unknown item: " + itemInput);
            return 0;
        }
        return autoSellRemove(source, player, item);
    }

    private static int autoSellRemove(CommandSourceStack source, ServerPlayer player, Item item) {
        boolean removed = SugaryServices.data(source.getServer()).autoSell().remove(player.getUUID(), item);
        success(source, (removed ? "Removed " : "Was not tracking ") + itemName(item) + " for AutoSell.");
        return 1;
    }

    private static int autoSellList(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        AutoSellStore autoSell = SugaryServices.data(source.getServer()).autoSell();
        SugaryData data = SugaryServices.data(source.getServer());
        List<String> items = autoSell.list(player.getUUID());
        success(source, "AutoSell is " + (autoSell.enabled(player.getUUID()) ? "ON" : "OFF")
                + " and tracking " + items.size() + " item type(s).");
        if (items.isEmpty()) {
            source.sendSuccess(() -> Component.literal("  Use /autosell add hand while holding an item.")
                    .withStyle(ChatFormatting.GRAY), false);
            return 1;
        }
        for (String item : items) {
            Item parsed = InventoryUtil.parseItem(item);
            String price = parsed == null ? "unknown price" : data.economy().format(data.prices().price(parsed)) + " each";
            source.sendSuccess(() -> Component.literal("  " + item + " - " + price).withStyle(ChatFormatting.YELLOW), false);
        }
        return 1;
    }

    private static int autoSellClear(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SugaryServices.data(source.getServer()).autoSell().clear(player.getUUID());
        success(source, "Cleared your AutoSell item list.");
        return 1;
    }

    private static int unsafeEnchantAll(CommandSourceStack source, int requestedLevel)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty() || stack.is(Items.AIR)) {
            failure(source, "Hold an item to unsafe enchant it.");
            return 0;
        }
        Registry<Enchantment> registry = source.getServer().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        final int[] applied = {0};
        registry.listElements().forEach(enchantment -> {
            int level = requestedLevel > 0 ? requestedLevel : enchantment.value().getMaxLevel();
            UnsafeEnchanting.add(stack, enchantment, level);
            applied[0]++;
        });
        success(source, "Applied " + applied[0] + " unsafe enchantments to your held item.");
        return 1;
    }

    private static Holder.Reference<Enchantment> findEnchantment(CommandSourceStack source, String input) {
        Identifier id = Identifier.tryParse(input.contains(":") ? input : "minecraft:" + input);
        if (id == null) return null;
        Registry<Enchantment> registry = source.getServer().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        return registry.get(id).orElse(null);
    }

    private static int sellAll(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        int sold = 0;
        double total = 0.0;
        SugaryData data = SugaryServices.data(source.getServer());
        SellPriceCalculator calculator = new SellPriceCalculator(data.prices());
        double multiplier = data.sellBoosters().multiplier(player.getUUID());
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (stack.isEmpty() || stack.is(Items.AIR)) continue;
            int count = stack.getCount();
            Item item = stack.getItem();
            SellPriceCalculator.SalePrice salePrice = calculator.calculate(item, count);
            double boostedTotal = salePrice.total() * multiplier;
            sold += count;
            total += boostedTotal;
            data.auctions().addServerListing(item, count, boostedTotal);
            stack.shrink(count);
        }
        if (sold == 0) {
            failure(source, "No sellable items found.");
            return 0;
        }
        EconomyStore economy = data.economy();
        economy.deposit(player.getUUID(), total);
        BalanceHudSync.sync(player);
        String boostText = multiplier > 1.0 ? " with " + multiplier + "x booster" : "";
        success(source, "Sold " + sold + " items for " + economy.format(total) + boostText
                + " and listed them on /ah from the server.");
        return 1;
    }

    private static void registerWorth(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("worth")
                .executes(ctx -> worthHand(ctx.getSource()))
                .then(Commands.literal("hand").executes(ctx -> worthHand(ctx.getSource())))
                .then(Commands.literal("all").executes(ctx -> worthAll(ctx.getSource())))
                .then(Commands.argument("item", StringArgumentType.word())
                        .executes(ctx -> priceItem(ctx.getSource(), StringArgumentType.getString(ctx, "item")))));
    }

    private static void registerPrices(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("price")
                .then(Commands.argument("item", StringArgumentType.word())
                        .executes(ctx -> priceItem(ctx.getSource(), StringArgumentType.getString(ctx, "item")))));

        dispatcher.register(Commands.literal("prices")
                .executes(ctx -> {
                    SugaryData data = SugaryServices.data(ctx.getSource().getServer());
                    success(ctx.getSource(), "Loaded " + data.prices().size() + "/" + data.prices().scannedItemCount()
                            + " scanned item prices from " + data.prices().path() + ".");
                    return 1;
                })
                .then(Commands.literal("scan")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .executes(ctx -> {
                            SugaryData data = SugaryServices.data(ctx.getSource().getServer());
                            int added = data.prices().scanAndSave();
                            success(ctx.getSource(), "Scanned " + data.prices().scannedItemCount()
                                    + " registered items, added " + added + " missing prices, and saved "
                                    + data.prices().path() + ".");
                            return 1;
                        }))
                .then(Commands.literal("list")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .executes(ctx -> listPrices(ctx.getSource(), dataPrices(ctx.getSource()).entries(), 1, "All prices"))
                        .then(Commands.argument("page", IntegerArgumentType.integer(1))
                                .executes(ctx -> listPrices(ctx.getSource(),
                                        dataPrices(ctx.getSource()).entries(),
                                        IntegerArgumentType.getInteger(ctx, "page"),
                                        "All prices"))))
                .then(Commands.literal("search")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("query", StringArgumentType.word())
                                .executes(ctx -> searchPrices(ctx.getSource(),
                                        StringArgumentType.getString(ctx, "query"), 1))
                                .then(Commands.argument("page", IntegerArgumentType.integer(1))
                                        .executes(ctx -> searchPrices(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "query"),
                                                IntegerArgumentType.getInteger(ctx, "page"))))))
                .then(Commands.literal("reload")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .executes(ctx -> {
                            SugaryData data = SugaryServices.data(ctx.getSource().getServer());
                            data.prices().reload();
                            success(ctx.getSource(), "Reloaded " + data.prices().size() + " item prices from "
                                    + data.prices().path() + ".");
                            return 1;
                        }))
                .then(Commands.literal("sethand")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("price", DoubleArgumentType.doubleArg(0.01))
                                .executes(ctx -> setHandPrice(ctx.getSource(),
                                        DoubleArgumentType.getDouble(ctx, "price")))))
                .then(Commands.literal("set")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("item", StringArgumentType.word())
                                .then(Commands.argument("price", DoubleArgumentType.doubleArg(0.01))
                                        .executes(ctx -> setPrice(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "item"),
                                                DoubleArgumentType.getDouble(ctx, "price"))))))
                .then(Commands.literal("reset")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("item", StringArgumentType.word())
                                .executes(ctx -> resetPrice(ctx.getSource(),
                                        StringArgumentType.getString(ctx, "item"))))));
    }

    private static PriceStore dataPrices(CommandSourceStack source) {
        return SugaryServices.data(source.getServer()).prices();
    }

    private static int worthHand(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemStack hand = player.getMainHandItem();
        if (hand.isEmpty() || hand.is(Items.AIR)) {
            failure(source, "Hold an item to check its value.");
            return 0;
        }
        SugaryData data = SugaryServices.data(source.getServer());
        double price = data.prices().price(hand.getItem());
        double total = price * hand.getCount();
        success(source, hand.getCount() + "x " + itemName(hand.getItem()) + " is worth "
                + data.economy().format(total) + " (" + data.economy().format(price) + " each).");
        return 1;
    }

    private static int worthAll(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SugaryData data = SugaryServices.data(source.getServer());
        int count = 0;
        double total = 0.0;
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (stack.isEmpty() || stack.is(Items.AIR)) continue;
            count += stack.getCount();
            total += stack.getCount() * data.prices().price(stack.getItem());
        }
        if (count == 0) {
            failure(source, "No inventory items found.");
            return 0;
        }
        success(source, "Your sellable inventory is worth " + data.economy().format(total)
                + " across " + count + " items.");
        return 1;
    }

    private static int priceItem(CommandSourceStack source, String itemInput) {
        Item item = InventoryUtil.parseItem(itemInput);
        if (item == null) {
            failure(source, "Unknown item: " + itemInput);
            return 0;
        }
        SugaryData data = SugaryServices.data(source.getServer());
        success(source, itemName(item) + " sells for " + data.prices().formatPrice(data.economy(), item) + " each.");
        return 1;
    }

    private static int setPrice(CommandSourceStack source, String itemInput, double price) {
        Item item = InventoryUtil.parseItem(itemInput);
        if (item == null) {
            failure(source, "Unknown item: " + itemInput);
            return 0;
        }
        SugaryData data = SugaryServices.data(source.getServer());
        data.prices().set(item, price);
        success(source, "Set " + itemName(item) + " sell price to " + data.economy().format(price) + ".");
        return 1;
    }

    private static int setHandPrice(CommandSourceStack source, double price)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemStack hand = player.getMainHandItem();
        if (hand.isEmpty() || hand.is(Items.AIR)) {
            failure(source, "Hold an item to set its price.");
            return 0;
        }
        SugaryData data = SugaryServices.data(source.getServer());
        data.prices().set(hand.getItem(), price);
        success(source, "Set held item " + itemName(hand.getItem()) + " to " + data.economy().format(price) + ".");
        return 1;
    }

    private static int resetPrice(CommandSourceStack source, String itemInput) {
        Item item = InventoryUtil.parseItem(itemInput);
        if (item == null) {
            failure(source, "Unknown item: " + itemInput);
            return 0;
        }
        SugaryData data = SugaryServices.data(source.getServer());
        data.prices().reset(item);
        success(source, "Reset " + itemName(item) + " to generated default "
                + data.prices().formatPrice(data.economy(), item) + ".");
        return 1;
    }

    private static int searchPrices(CommandSourceStack source, String query, int page) {
        PriceStore prices = dataPrices(source);
        return listPrices(source, prices.search(query), page, "Prices matching '" + query + "'");
    }

    private static int listPrices(CommandSourceStack source, List<Map.Entry<String, Double>> entries, int page, String title) {
        SugaryData data = SugaryServices.data(source.getServer());
        int perPage = 8;
        int pages = Math.max(1, (int) Math.ceil(entries.size() / (double) perPage));
        int current = Math.max(1, Math.min(page, pages));
        success(source, title + " page " + current + "/" + pages + " (" + entries.size() + " items)");
        int start = (current - 1) * perPage;
        for (int i = start; i < Math.min(start + perPage, entries.size()); i++) {
            Map.Entry<String, Double> entry = entries.get(i);
            source.sendSuccess(() -> Component.literal("  " + entry.getKey() + " = "
                    + data.economy().format(entry.getValue())).withStyle(ChatFormatting.YELLOW), false);
        }
        source.sendSuccess(() -> Component.literal("Use /prices set <item> <price>, /prices sethand <price>, or edit "
                + data.prices().path() + ".").withStyle(ChatFormatting.GRAY), false);
        return 1;
    }

    private static void registerAuction(CommandDispatcher<CommandSourceStack> dispatcher) {
        var ah = Commands.literal("ah")
                .executes(ctx -> openAuction(ctx.getSource()))
                .then(Commands.literal("list")
                        .executes(ctx -> openAuction(ctx.getSource()))
                        .then(Commands.argument("page", IntegerArgumentType.integer(1))
                                .executes(ctx -> openAuction(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "page")))))
                .then(Commands.literal("search")
                        .then(Commands.argument("query", StringArgumentType.greedyString())
                                .executes(ctx -> searchAuction(ctx.getSource(), StringArgumentType.getString(ctx, "query")))))
                .then(Commands.literal("selling")
                        .executes(ctx -> openOwnAuctions(ctx.getSource())))
                .then(Commands.literal("sell")
                        .then(Commands.argument("price", DoubleArgumentType.doubleArg(0.01))
                                .executes(ctx -> sellAuction(ctx.getSource(), DoubleArgumentType.getDouble(ctx, "price"), -1))
                                .then(Commands.argument("count", IntegerArgumentType.integer(1))
                                        .executes(ctx -> sellAuction(ctx.getSource(),
                                                DoubleArgumentType.getDouble(ctx, "price"),
                                                IntegerArgumentType.getInteger(ctx, "count"))))))
                .then(Commands.literal("buy")
                        .then(Commands.argument("id", StringArgumentType.word())
                                .executes(ctx -> confirmAuctionBuy(ctx.getSource(), StringArgumentType.getString(ctx, "id"), 1))
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 999))
                                        .executes(ctx -> confirmAuctionBuy(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "id"),
                                                IntegerArgumentType.getInteger(ctx, "amount"))))))
                .then(Commands.literal("cancel")
                        .then(Commands.argument("id", StringArgumentType.word())
                                .executes(ctx -> cancelAuction(ctx.getSource(), StringArgumentType.getString(ctx, "id")))));
        dispatcher.register(ah);
    }

    private static void registerTotem(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("totem")
                .executes(ctx -> {
                    AuctionMenu.openTotemConfirm(ctx.getSource().getPlayerOrException());
                    return 1;
                })
                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 999))
                        .executes(ctx -> {
                            AuctionMenu.openTotemConfirm(ctx.getSource().getPlayerOrException(),
                                    IntegerArgumentType.getInteger(ctx, "amount"));
                            return 1;
                        })));
    }

    private static int openAuction(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        return openAuction(source, 1);
    }

    private static int openAuction(CommandSourceStack source, int page)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        AuctionMenu.open(source.getPlayerOrException(), AuctionMenu.ViewMode.ALL, "", Math.max(0, page - 1),
                AuctionMenu.SortMode.RECENT);
        return 1;
    }

    private static int searchAuction(CommandSourceStack source, String query)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        AuctionMenu.openSearch(source.getPlayerOrException(), query);
        return 1;
    }

    private static int openOwnAuctions(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        AuctionMenu.openOwn(source.getPlayerOrException());
        return 1;
    }

    private static int listAuctions(CommandSourceStack source, int page) {
        SugaryData data = SugaryServices.data(source.getServer());
        List<AuctionStore.Listing> listings = data.auctions().active();
        int perPage = 8;
        int pages = Math.max(1, (int) Math.ceil(listings.size() / (double) perPage));
        int current = Math.max(1, Math.min(page, pages));
        success(source, "Auction House page " + current + "/" + pages + " (" + listings.size() + " listings)");
        int start = (current - 1) * perPage;
        for (int i = start; i < Math.min(start + perPage, listings.size()); i++) {
            AuctionStore.Listing listing = listings.get(i);
            source.sendSuccess(() -> Component.literal("  " + listing.id() + " | " + listing.count() + "x "
                    + listing.itemId() + " | " + data.economy().format(listing.price()) + " | seller "
                    + listing.sellerName()).withStyle(ChatFormatting.YELLOW), false);
        }
        source.sendSuccess(() -> Component.literal("Use /ah buy <id> or /ah sell <price> [count].")
                .withStyle(ChatFormatting.GRAY), false);
        return 1;
    }

    private static int sellAuction(CommandSourceStack source, double price, int requestedCount)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemStack hand = player.getMainHandItem();
        if (hand.isEmpty() || hand.is(Items.AIR)) {
            failure(source, "Hold an item to list it.");
            return 0;
        }
        int count = requestedCount < 0 ? hand.getCount() : Math.min(requestedCount, hand.getCount());
        Item item = hand.getItem();
        AuctionPriceRules.Rule priceRule = AuctionPriceRules.forItem(item);
        if (priceRule != null) {
            EconomyStore economy = SugaryServices.data(source.getServer()).economy();
            if (price < priceRule.minimum()) {
                failure(source, "Minimum auction price for " + itemName(item) + " is "
                        + economy.format(priceRule.minimum()) + ".");
                return 0;
            }
            if (priceRule.hasMaximum() && price > priceRule.maximum()) {
                failure(source, "Maximum auction price for " + itemName(item) + " is "
                        + economy.format(priceRule.maximum()) + ".");
                return 0;
            }
        }
        hand.shrink(count);
        AuctionStore.Listing listing = SugaryServices.data(source.getServer()).auctions()
                .add(player.getUUID(), playerName(player), item, count, price);
        success(source, "Listed " + count + "x " + itemName(item) + " for "
                + SugaryServices.data(source.getServer()).economy().format(price) + " with ID " + listing.id() + ".");
        return 1;
    }

    private static int buyAuction(CommandSourceStack source, String id)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer buyer = source.getPlayerOrException();
        SugaryData data = SugaryServices.data(source.getServer());
        AuctionStore.Listing listing = data.auctions().get(id);
        if (listing == null) {
            failure(source, "Auction listing not found.");
            return 0;
        }
        if (!AuctionStore.isServerListing(listing) && listing.seller().equals(buyer.getUUID())) {
            failure(source, "You cannot buy your own listing.");
            return 0;
        }
        Item item = InventoryUtil.parseItem(listing.itemId());
        if (item == null || !data.economy().withdraw(buyer.getUUID(), listing.price())) {
            failure(source, "You cannot buy that listing.");
            return 0;
        }
        if (!AuctionStore.isServerListing(listing)) {
            data.economy().deposit(listing.seller(), listing.price());
        }
        data.auctions().remove(listing.id());
        InventoryUtil.giveOrDrop(buyer, item, listing.count());
        BalanceHudSync.sync(buyer);
        success(source, "Bought " + listing.count() + "x " + listing.itemId() + " for "
                + data.economy().format(listing.price()) + ".");
        ServerPlayer seller = AuctionStore.isServerListing(listing) ? null
                : source.getServer().getPlayerList().getPlayer(listing.seller());
        if (seller != null) {
            BalanceHudSync.sync(seller);
            seller.sendSystemMessage(Component.literal("[Sugary] Your auction " + listing.id() + " sold for "
                    + data.economy().format(listing.price()) + ".").withStyle(ChatFormatting.GREEN));
        }
        return 1;
    }

    private static int confirmAuctionBuy(CommandSourceStack source, String id, int quantity)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        AuctionMenu.openConfirmListing(source.getPlayerOrException(), id, quantity);
        return 1;
    }

    private static int cancelAuction(CommandSourceStack source, String id)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SugaryData data = SugaryServices.data(source.getServer());
        AuctionStore.Listing listing = data.auctions().get(id);
        if (listing == null || !listing.seller().equals(player.getUUID())) {
            failure(source, "Auction listing not found or not yours.");
            return 0;
        }
        Item item = InventoryUtil.parseItem(listing.itemId());
        data.auctions().remove(listing.id());
        if (item != null) InventoryUtil.giveOrDrop(player, item, listing.count());
        success(source, "Cancelled auction " + listing.id() + ".");
        return 1;
    }

    private static void registerOrders(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("orders")
                .executes(ctx -> listOrders(ctx.getSource(), 1))
                .then(Commands.literal("list")
                        .executes(ctx -> listOrders(ctx.getSource(), 1))
                        .then(Commands.argument("page", IntegerArgumentType.integer(1))
                                .executes(ctx -> listOrders(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "page")))))
                .then(Commands.literal("buy")
                        .then(Commands.argument("item", StringArgumentType.word())
                                .then(Commands.argument("quantity", IntegerArgumentType.integer(1))
                                        .then(Commands.argument("price", DoubleArgumentType.doubleArg(0.01))
                                                .executes(ctx -> placeBuyOrder(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "item"),
                                                        IntegerArgumentType.getInteger(ctx, "quantity"),
                                                        DoubleArgumentType.getDouble(ctx, "price")))))))
                .then(Commands.literal("sell")
                        .then(Commands.argument("item", StringArgumentType.word())
                                .then(Commands.argument("quantity", IntegerArgumentType.integer(1))
                                        .then(Commands.argument("price", DoubleArgumentType.doubleArg(0.01))
                                                .executes(ctx -> placeSellOrder(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "item"),
                                                        IntegerArgumentType.getInteger(ctx, "quantity"),
                                                        DoubleArgumentType.getDouble(ctx, "price")))))))
                .then(Commands.literal("cancel")
                        .then(Commands.argument("id", StringArgumentType.word())
                                .executes(ctx -> cancelOrder(ctx.getSource(), StringArgumentType.getString(ctx, "id"))))));
    }

    private static int listOrders(CommandSourceStack source, int page) {
        SugaryData data = SugaryServices.data(source.getServer());
        List<OrderStore.Order> orders = data.orders().active();
        int perPage = 8;
        int pages = Math.max(1, (int) Math.ceil(orders.size() / (double) perPage));
        int current = Math.max(1, Math.min(page, pages));
        success(source, "Orders page " + current + "/" + pages + " (" + orders.size() + " orders)");
        int start = (current - 1) * perPage;
        for (int i = start; i < Math.min(start + perPage, orders.size()); i++) {
            OrderStore.Order order = orders.get(i);
            source.sendSuccess(() -> Component.literal("  " + order.id() + " | " + order.type() + " | "
                    + order.remaining() + "/" + order.quantity() + "x " + order.itemId() + " | "
                    + data.economy().format(order.pricePerItem()) + " each | " + order.ownerName())
                    .withStyle(ChatFormatting.YELLOW), false);
        }
        return 1;
    }

    private static int placeBuyOrder(CommandSourceStack source, String itemInput, int quantity, double price)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Item item = InventoryUtil.parseItem(itemInput);
        SugaryData data = SugaryServices.data(source.getServer());
        double total = quantity * price;
        if (item == null || !data.economy().withdraw(player.getUUID(), total)) {
            failure(source, "Could not place buy order. Check item name and balance.");
            return 0;
        }
        OrderStore.Order order = data.orders().add(player.getUUID(), playerName(player), item, quantity,
                price, OrderStore.OrderType.BUY);
        fillBuyOrder(source, player, order);
        BalanceHudSync.sync(player);
        success(source, "Placed buy order " + order.id() + " for " + quantity + "x " + InventoryUtil.itemId(item)
                + " at " + data.economy().format(price) + " each.");
        return 1;
    }

    private static int placeSellOrder(CommandSourceStack source, String itemInput, int quantity, double price)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Item item = InventoryUtil.parseItem(itemInput);
        SugaryData data = SugaryServices.data(source.getServer());
        if (item == null || !InventoryUtil.remove(player, item, quantity)) {
            failure(source, "Could not place sell order. Check item name and inventory.");
            return 0;
        }
        OrderStore.Order order = data.orders().add(player.getUUID(), playerName(player), item, quantity,
                price, OrderStore.OrderType.SELL);
        fillSellOrder(source, player, order);
        success(source, "Placed sell order " + order.id() + " for " + quantity + "x " + InventoryUtil.itemId(item)
                + " at " + data.economy().format(price) + " each.");
        return 1;
    }

    private static int cancelOrder(CommandSourceStack source, String id)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SugaryData data = SugaryServices.data(source.getServer());
        OrderStore.Order order = data.orders().get(id);
        if (order == null || !order.owner().equals(player.getUUID())) {
            failure(source, "Order not found or not yours.");
            return 0;
        }
        Item item = InventoryUtil.parseItem(order.itemId());
        if (order.type() == OrderStore.OrderType.BUY) {
            data.economy().deposit(player.getUUID(), order.remaining() * order.pricePerItem());
            BalanceHudSync.sync(player);
        } else if (item != null) {
            InventoryUtil.giveOrDrop(player, item, order.remaining());
        }
        data.orders().remove(order.id());
        success(source, "Cancelled order " + order.id() + ".");
        return 1;
    }

    private static void fillBuyOrder(CommandSourceStack source, ServerPlayer buyer, OrderStore.Order buyOrder) {
        SugaryData data = SugaryServices.data(source.getServer());
        for (OrderStore.Order sellOrder : data.orders().active()) {
            if (buyOrder.complete()) break;
            if (sellOrder.type() != OrderStore.OrderType.SELL || !sellOrder.itemId().equals(buyOrder.itemId())
                    || sellOrder.pricePerItem() > buyOrder.pricePerItem()) continue;

            Item item = InventoryUtil.parseItem(buyOrder.itemId());
            if (item == null) continue;
            int amount = Math.min(buyOrder.remaining(), sellOrder.remaining());
            double sellerPayment = amount * sellOrder.pricePerItem();
            double buyerRefund = amount * (buyOrder.pricePerItem() - sellOrder.pricePerItem());

            InventoryUtil.giveOrDrop(buyer, item, amount);
            data.economy().deposit(sellOrder.owner(), sellerPayment);
            if (buyerRefund > 0) data.economy().deposit(buyer.getUUID(), buyerRefund);
            BalanceHudSync.sync(buyer);
            ServerPlayer matchedSeller = source.getServer().getPlayerList().getPlayer(sellOrder.owner());
            if (matchedSeller != null) BalanceHudSync.sync(matchedSeller);
            buyOrder.fill(amount);
            sellOrder.fill(amount);
            if (sellOrder.complete()) data.orders().remove(sellOrder.id());
        }
        if (buyOrder.complete()) data.orders().remove(buyOrder.id());
        data.orders().save();
    }

    private static void fillSellOrder(CommandSourceStack source, ServerPlayer seller, OrderStore.Order sellOrder) {
        SugaryData data = SugaryServices.data(source.getServer());
        for (OrderStore.Order buyOrder : data.orders().active()) {
            if (sellOrder.complete()) break;
            if (buyOrder.type() != OrderStore.OrderType.BUY || !buyOrder.itemId().equals(sellOrder.itemId())
                    || buyOrder.pricePerItem() < sellOrder.pricePerItem()) continue;

            ServerPlayer buyer = source.getServer().getPlayerList().getPlayer(buyOrder.owner());
            Item item = InventoryUtil.parseItem(sellOrder.itemId());
            if (buyer == null || item == null) continue;

            int amount = Math.min(sellOrder.remaining(), buyOrder.remaining());
            double sellerPayment = amount * sellOrder.pricePerItem();
            double buyerRefund = amount * (buyOrder.pricePerItem() - sellOrder.pricePerItem());

            InventoryUtil.giveOrDrop(buyer, item, amount);
            data.economy().deposit(seller.getUUID(), sellerPayment);
            if (buyerRefund > 0) data.economy().deposit(buyer.getUUID(), buyerRefund);
            BalanceHudSync.sync(seller);
            BalanceHudSync.sync(buyer);
            sellOrder.fill(amount);
            buyOrder.fill(amount);
            if (buyOrder.complete()) data.orders().remove(buyOrder.id());
        }
        if (sellOrder.complete()) data.orders().remove(sellOrder.id());
        data.orders().save();
    }

    private static void registerEconomy(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("economy")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("give").then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                                .executes(ctx -> adminEconomy(ctx.getSource(), "give",
                                        EntityArgument.getPlayer(ctx, "player"),
                                        DoubleArgumentType.getDouble(ctx, "amount"))))))
                .then(Commands.literal("set").then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.0))
                                .executes(ctx -> adminEconomy(ctx.getSource(), "set",
                                        EntityArgument.getPlayer(ctx, "player"),
                                        DoubleArgumentType.getDouble(ctx, "amount"))))))
                .then(Commands.literal("take").then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                                .executes(ctx -> adminEconomy(ctx.getSource(), "take",
                                        EntityArgument.getPlayer(ctx, "player"),
                                        DoubleArgumentType.getDouble(ctx, "amount")))))));
    }

    private static void registerRemoveMoney(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("removemoney")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                                .executes(ctx -> adminEconomy(ctx.getSource(), "take",
                                        EntityArgument.getPlayer(ctx, "player"),
                                        DoubleArgumentType.getDouble(ctx, "amount"))))));
        dispatcher.register(Commands.literal("money")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .executes(ctx -> moneyHelp(ctx.getSource()))
                .then(Commands.literal("add")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                                        .executes(ctx -> adminEconomy(ctx.getSource(), "give",
                                                EntityArgument.getPlayer(ctx, "player"),
                                                DoubleArgumentType.getDouble(ctx, "amount"))))))
                .then(Commands.literal("set")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.0))
                                        .executes(ctx -> adminEconomy(ctx.getSource(), "set",
                                                EntityArgument.getPlayer(ctx, "player"),
                                                DoubleArgumentType.getDouble(ctx, "amount"))))))
                .then(Commands.literal("remove")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                                        .executes(ctx -> adminEconomy(ctx.getSource(), "take",
                                                EntityArgument.getPlayer(ctx, "player"),
                                                DoubleArgumentType.getDouble(ctx, "amount"))))))
                .then(Commands.literal("remove-all")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> adminEconomy(ctx.getSource(), "set",
                                        EntityArgument.getPlayer(ctx, "player"), 0.0))))
                .then(Commands.literal("clear")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> adminEconomy(ctx.getSource(), "set",
                                        EntityArgument.getPlayer(ctx, "player"), 0.0))))
                .then(Commands.literal("check")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> moneyCheck(ctx.getSource(),
                                        EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("help")
                        .executes(ctx -> moneyHelp(ctx.getSource()))));
    }

    private static int moneyCheck(CommandSourceStack source, ServerPlayer target) {
        EconomyStore economy = SugaryServices.data(source.getServer()).economy();
        success(source, playerName(target) + "'s balance is " + economy.format(economy.balance(target.getUUID())) + ".");
        return 1;
    }

    private static int moneyHelp(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("[Sugary] Money admin commands:")
                .withStyle(ChatFormatting.GREEN), false);
        source.sendSuccess(() -> Component.literal("  /money add <player> <amount>").withStyle(ChatFormatting.YELLOW), false);
        source.sendSuccess(() -> Component.literal("  /money remove <player> <amount>").withStyle(ChatFormatting.YELLOW), false);
        source.sendSuccess(() -> Component.literal("  /money remove-all <player>").withStyle(ChatFormatting.YELLOW), false);
        source.sendSuccess(() -> Component.literal("  /money set <player> <amount>").withStyle(ChatFormatting.YELLOW), false);
        source.sendSuccess(() -> Component.literal("  /money check <player>").withStyle(ChatFormatting.YELLOW), false);
        return 1;
    }

    private static int adminEconomy(CommandSourceStack source, String action, ServerPlayer target, double amount) {
        EconomyStore economy = SugaryServices.data(source.getServer()).economy();
        switch (action) {
            case "give" -> economy.deposit(target.getUUID(), amount);
            case "set" -> economy.set(target.getUUID(), amount);
            case "take" -> {
                if (!economy.withdraw(target.getUUID(), amount)) {
                    failure(source, "Target does not have enough coins.");
                    return 0;
                }
            }
            default -> {
                return 0;
            }
        }
        success(source, "Updated " + playerName(target) + "'s balance to "
                + economy.format(economy.balance(target.getUUID())) + ".");
        BalanceHudSync.sync(target);
        return 1;
    }

    private static int adminShards(CommandSourceStack source, String action, ServerPlayer target, int amount) {
        ShardStore shards = SugaryServices.data(source.getServer()).shards();
        switch (action) {
            case "give" -> shards.deposit(target.getUUID(), amount);
            case "set" -> shards.set(target.getUUID(), amount);
            case "take" -> {
                if (!shards.withdraw(target.getUUID(), amount)) {
                    failure(source, "Target does not have enough shards.");
                    return 0;
                }
            }
            default -> {
                return 0;
            }
        }
        BalanceHudSync.sync(target);
        success(source, "Updated " + playerName(target) + "'s shards to "
                + shards.format(shards.balance(target.getUUID())) + ".");
        return 1;
    }

    private static String itemName(Item item) {
        return InventoryUtil.itemId(item);
    }

    private static String playerName(ServerPlayer player) {
        return player.getName().getString();
    }

    private static String displayName(CommandSourceStack source, UUID uuid) {
        ServerPlayer online = source.getServer().getPlayerList().getPlayer(uuid);
        return online == null ? uuid.toString().substring(0, 8) : playerName(online);
    }

    private static String formatDuration(long millis) {
        long totalSeconds = Math.max(0L, millis / 1000L);
        long hours = totalSeconds / 3600L;
        long minutes = (totalSeconds % 3600L) / 60L;
        long seconds = totalSeconds % 60L;
        if (hours > 0L) return hours + "h " + minutes + "m";
        if (minutes > 0L) return minutes + "m " + seconds + "s";
        return seconds + "s";
    }

    private static void success(CommandSourceStack source, String message) {
        source.sendSuccess(() -> Component.literal("[Sugary] " + message).withStyle(ChatFormatting.GREEN), false);
    }

    private static void failure(CommandSourceStack source, String message) {
        source.sendFailure(Component.literal("[Sugary] " + message).withStyle(ChatFormatting.RED));
    }
}
