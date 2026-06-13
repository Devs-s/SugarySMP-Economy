package net.sugarysmp;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;

public final class ShardRewards {
    public static final int PLAYER_KILL_SHARDS = 10;

    private ShardRewards() {
    }

    public static void awardPlayerKill(ServerPlayer victim, DamageSource source) {
        if (!(source.getEntity() instanceof ServerPlayer killer)) return;
        if (killer.getUUID().equals(victim.getUUID())) return;

        SugaryServices.data(killer.level().getServer()).shards().deposit(killer.getUUID(), PLAYER_KILL_SHARDS);
        BalanceHudSync.sync(killer);
        killer.sendSystemMessage(Component.literal("[Sugary] Player kill reward: +"
                + PLAYER_KILL_SHARDS + " shards.").withStyle(ChatFormatting.AQUA));

        SugaryData data = SugaryServices.data(killer.level().getServer());
        double bounty = data.bounties().claim(victim.getUUID());
        if (bounty > 0.0) {
            data.economy().deposit(killer.getUUID(), bounty);
            BalanceHudSync.sync(killer);
            killer.sendSystemMessage(Component.literal("[Sugary] Claimed " + data.economy().format(bounty)
                    + " bounty for defeating " + victim.getName().getString() + ".").withStyle(ChatFormatting.GOLD));
            victim.sendSystemMessage(Component.literal("[Sugary] Your bounty was claimed by "
                    + killer.getName().getString() + ".").withStyle(ChatFormatting.RED));
        }
    }
}
