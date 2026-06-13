package net.sugarysmp;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerScoreboard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

import java.util.HashSet;
import java.util.Set;

public final class BalanceHudSync {
    public static final String OBJECTIVE_NAME = "sugarysmp_balance";
    public static final String PLAYTIME_OBJECTIVE_NAME = "sugarysmp_playtime";
    public static final String SHARDS_OBJECTIVE_NAME = "sugarysmp_shards";
    private static final Component BALANCE_DISPLAY_NAME = Component.literal("Sugary Balance");
    private static final Component PLAYTIME_DISPLAY_NAME = Component.literal("Sugary Playtime");
    private static final Component SHARDS_DISPLAY_NAME = Component.literal("Sugary Shards");
    private static final Set<String> TRACKED_OBJECTIVES = new HashSet<>();

    private BalanceHudSync() {
    }

    public static void syncAll(MinecraftServer server) {
        Objective balanceObjective = ensureObjective(server, OBJECTIVE_NAME, BALANCE_DISPLAY_NAME);
        Objective playtimeObjective = ensureObjective(server, PLAYTIME_OBJECTIVE_NAME, PLAYTIME_DISPLAY_NAME);
        Objective shardsObjective = ensureObjective(server, SHARDS_OBJECTIVE_NAME, SHARDS_DISPLAY_NAME);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sync(player, balanceObjective, playtimeObjective, shardsObjective);
        }
    }

    public static void sync(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        sync(player,
                ensureObjective(server, OBJECTIVE_NAME, BALANCE_DISPLAY_NAME),
                ensureObjective(server, PLAYTIME_OBJECTIVE_NAME, PLAYTIME_DISPLAY_NAME),
                ensureObjective(server, SHARDS_OBJECTIVE_NAME, SHARDS_DISPLAY_NAME));
    }

    private static Objective ensureObjective(MinecraftServer server, String name, Component displayName) {
        ServerScoreboard scoreboard = server.getScoreboard();
        Objective objective = scoreboard.getObjective(name);
        if (objective == null) {
            objective = scoreboard.addObjective(
                    name,
                    ObjectiveCriteria.DUMMY,
                    displayName,
                    ObjectiveCriteria.RenderType.INTEGER,
                    false,
                    (NumberFormat) null);
        }
        if (TRACKED_OBJECTIVES.add(name)) {
            scoreboard.startTrackingObjective(objective);
        }
        return objective;
    }

    private static void sync(ServerPlayer player, Objective balanceObjective, Objective playtimeObjective, Objective shardsObjective) {
        MinecraftServer server = player.level().getServer();
        int cents = toCents(SugaryServices.data(server).economy().balance(player.getUUID()));
        server.getScoreboard()
                .getOrCreatePlayerScore(ScoreHolder.fromGameProfile(player.getGameProfile()), balanceObjective)
                .set(cents);
        int secondsPlayed = player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) / 20;
        server.getScoreboard()
                .getOrCreatePlayerScore(ScoreHolder.fromGameProfile(player.getGameProfile()), playtimeObjective)
                .set(secondsPlayed);
        int shards = SugaryServices.data(server).shards().balance(player.getUUID());
        server.getScoreboard()
                .getOrCreatePlayerScore(ScoreHolder.fromGameProfile(player.getGameProfile()), shardsObjective)
                .set(shards);
    }

    private static int toCents(double amount) {
        double cents = Math.max(0.0, amount) * 100.0;
        return (int) Math.min(Integer.MAX_VALUE, Math.round(cents));
    }
}
