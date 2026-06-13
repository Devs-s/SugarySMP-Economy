package net.sugarysmp.client;

import net.minecraft.resources.Identifier;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.gui.overlay.ForgeLayeredDraw;
import net.sugarysmp.SugarySMP;

public final class SugarySMPForgeClient {
    private static final Identifier BALANCE_HUD =
            Identifier.fromNamespaceAndPath(SugarySMP.MOD_ID, "balance_hud");

    private SugarySMPForgeClient() {
    }

    public static void init() {
        AddGuiOverlayLayersEvent.BUS.addListener(event -> event.getLayeredDraw().addAbove(
                ForgeLayeredDraw.POST_SLEEP_STACK,
                BALANCE_HUD,
                ForgeLayeredDraw.SCOREBOARD,
                (graphics, delta) -> BalanceHudRenderer.render(graphics)));
    }
}
