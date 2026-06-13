package net.sugarysmp.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreHolder;
import net.sugarysmp.BalanceHudSync;
import net.sugarysmp.EconomyStore;

public final class BalanceHudRenderer {
    private BalanceHudRenderer() {
    }

    public static void render(GuiGraphics graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }

        ScoreHolder holder = ScoreHolder.fromGameProfile(minecraft.player.getGameProfile());
        Objective balanceObjective = minecraft.level.getScoreboard().getObjective(BalanceHudSync.OBJECTIVE_NAME);
        ReadOnlyScoreInfo balanceScore = balanceObjective == null ? null
                : minecraft.level.getScoreboard().getPlayerScoreInfo(holder, balanceObjective);
        Objective playtimeObjective = minecraft.level.getScoreboard().getObjective(BalanceHudSync.PLAYTIME_OBJECTIVE_NAME);
        ReadOnlyScoreInfo playtimeScore = playtimeObjective == null ? null
                : minecraft.level.getScoreboard().getPlayerScoreInfo(holder, playtimeObjective);
        Objective shardsObjective = minecraft.level.getScoreboard().getObjective(BalanceHudSync.SHARDS_OBJECTIVE_NAME);
        ReadOnlyScoreInfo shardsScore = shardsObjective == null ? null
                : minecraft.level.getScoreboard().getPlayerScoreInfo(holder, shardsObjective);

        String name = minecraft.player.getGameProfile().name();
        String money = EconomyStore.formatCompact((balanceScore == null ? 0 : balanceScore.value()) / 100.0);
        String shards = (shardsScore == null ? 0 : shardsScore.value()) + " shards";
        String playtime = formatPlaytime(playtimeScore == null ? 0 : playtimeScore.value());
        Font font = minecraft.font;
        int boxWidth = Math.max(112, Math.max(Math.max(font.width(name), font.width(money)),
                Math.max(font.width(shards), font.width(playtime))) + 22);
        int boxHeight = 54;
        int x = graphics.guiWidth() - boxWidth;
        int y = graphics.guiHeight() / 2 - boxHeight / 2;

        graphics.fill(x, y, x + boxWidth, y + boxHeight, 0xB0000000);
        graphics.fill(x, y, x + 3, y + boxHeight, 0xFFFFC247);
        graphics.fill(x + 3, y, x + boxWidth, y + 1, 0x55FFFFFF);
        graphics.drawString(font, name, x + 12, y + 6, 0xFFFFFFFF, true);
        graphics.drawString(font, money, x + 12, y + 18, 0xFF54FF54, true);
        graphics.drawString(font, shards, x + 12, y + 30, 0xFFB884FF, true);
        graphics.drawString(font, playtime, x + 12, y + 42, 0xFFFFF3B0, true);
    }

    private static String formatPlaytime(int seconds) {
        int hours = seconds / 3600;
        int minutes = (seconds % 3600) / 60;
        if (hours > 0) {
            return hours + "h " + minutes + "m";
        }
        return minutes + "m";
    }
}
