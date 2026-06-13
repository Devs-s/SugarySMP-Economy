package net.sugarysmp;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Path;

public final class SugaryData {
    private final MinecraftServer server;
    private final EconomyStore economy;
    private final ShardStore shards;
    private final AutoSellStore autoSell;
    private final ServerHudStore serverHud;
    private final PriceStore prices;
    private final AuctionStore auctions;
    private final OrderStore orders;
    private final DoubleEnderChestStore doubleEnderChest;
    private final DailyRewardStore dailyRewards;
    private final BountyStore bounties;
    private final HomeStore homes;
    private final WarpStore warps;
    private final SpawnStore spawn;
    private final BankStore bank;
    private final SellBoosterStore sellBoosters;
    private final CasinoStore casino;
    private final JobStore jobs;
    private final LoanStore loans;
    private final LotteryStore lottery;
    private final AuctionReturnStore auctionReturns;

    public SugaryData(MinecraftServer server) {
        this.server = server;
        Path folder = server.getWorldPath(LevelResource.ROOT).resolve("sugarysmp");
        Path config = folder.resolve("config");
        this.economy = new EconomyStore(folder.resolve("economy.properties"));
        this.shards = new ShardStore(folder.resolve("shards.properties"));
        this.autoSell = new AutoSellStore(folder.resolve("autosell.properties"));
        this.serverHud = new ServerHudStore(folder.resolve("serverhud.properties"));
        this.prices = new PriceStore(config.resolve("prices.properties"), folder.resolve("prices.properties"));
        this.auctions = new AuctionStore(folder.resolve("auctions.properties"));
        this.orders = new OrderStore(folder.resolve("orders.properties"));
        this.doubleEnderChest = new DoubleEnderChestStore(server, folder.resolve("double_ender_chests"));
        this.dailyRewards = new DailyRewardStore(folder.resolve("daily.properties"));
        this.bounties = new BountyStore(folder.resolve("bounties.properties"));
        this.homes = new HomeStore(folder.resolve("homes.properties"));
        this.warps = new WarpStore(folder.resolve("warps.properties"));
        this.spawn = new SpawnStore(folder.resolve("spawn.properties"));
        this.bank = new BankStore(folder.resolve("bank.properties"));
        this.sellBoosters = new SellBoosterStore(folder.resolve("sell_boosters.properties"));
        this.casino = new CasinoStore(folder.resolve("casino.properties"));
        this.jobs = new JobStore(folder.resolve("jobs.properties"));
        this.loans = new LoanStore(folder.resolve("loans.properties"));
        this.lottery = new LotteryStore(folder.resolve("lottery.properties"));
        this.auctionReturns = new AuctionReturnStore(folder.resolve("auction_returns.properties"));
    }

    public MinecraftServer server() {
        return server;
    }

    public EconomyStore economy() {
        return economy;
    }

    public ShardStore shards() {
        return shards;
    }

    public AutoSellStore autoSell() {
        return autoSell;
    }

    public ServerHudStore serverHud() {
        return serverHud;
    }

    public PriceStore prices() {
        return prices;
    }

    public AuctionStore auctions() {
        return auctions;
    }

    public OrderStore orders() {
        return orders;
    }

    public DoubleEnderChestStore doubleEnderChest() {
        return doubleEnderChest;
    }

    public DailyRewardStore dailyRewards() {
        return dailyRewards;
    }

    public BountyStore bounties() {
        return bounties;
    }

    public HomeStore homes() {
        return homes;
    }

    public WarpStore warps() {
        return warps;
    }

    public SpawnStore spawn() {
        return spawn;
    }

    public BankStore bank() {
        return bank;
    }

    public SellBoosterStore sellBoosters() {
        return sellBoosters;
    }

    public CasinoStore casino() {
        return casino;
    }

    public JobStore jobs() {
        return jobs;
    }

    public LoanStore loans() {
        return loans;
    }

    public LotteryStore lottery() {
        return lottery;
    }

    public AuctionReturnStore auctionReturns() {
        return auctionReturns;
    }

    public void saveAll() {
        economy.save();
        shards.save();
        autoSell.save();
        serverHud.save();
        prices.save();
        auctions.save();
        orders.save();
        doubleEnderChest.saveAll();
        dailyRewards.save();
        bounties.save();
        homes.save();
        warps.save();
        spawn.save();
        bank.save();
        sellBoosters.save();
        casino.save();
        jobs.save();
        loans.save();
        lottery.save();
        auctionReturns.save();
    }
}
