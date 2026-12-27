package com.stormlight.mod.client;

import com.stormlight.mod.core.RadiantOrder;
import com.stormlight.mod.core.Surge;
import com.stormlight.mod.data.StormlightData;
import com.stormlight.mod.item.ShardbladeItem;
import com.stormlight.mod.world.HighstormSavedData;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Renders the Stormlight reserve gauge, active Radiant Order & Ideal, active Surge badge,
 * 10-heartbeat Shardblade summon progress bar, and Highstorm status warning.
 */
public final class StormlightHudOverlay {
    private StormlightHudOverlay() {}

    public static void render(GuiGraphics gui, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator()) return;

        StormlightData data = ClientStormlightState.getData();
        boolean holdingHonorblade = ShardbladeItem.isHoldingJezrienHonorblade(mc.player);
        Font font = mc.font;
        int screenW = gui.guiWidth();
        int screenH = gui.guiHeight();

        // 1. Stormlight Bar (bottom-left compact glowing panel)
        boolean showBar = data.hasStormlight()
                || data.getOrder() != RadiantOrder.NONE
                || holdingHonorblade
                || data.hasBondedDeadBlade();

        if (showBar) {
            int barW = 114;
            int barH = 8;
            int x = 10;
            int y = screenH - 36;

            float ratio = Math.max(0.0f, Math.min(1.0f, data.getStormlight() / Math.max(1.0f, data.getMaxStormlight())));
            int fillW = Math.round(barW * ratio);
            int accentColor = data.getOrder() != RadiantOrder.NONE ? (0xFF000000 | data.getOrder().getColor()) : 0xFF5CE1FF;

            // Background frame
            gui.fill(x - 2, y - 14, x + barW + 2, y + barH + 14, 0x990A1320);
            gui.renderOutline(x - 2, y - 14, barW + 4, barH + 28, 0xAA3B7EA1);

            // Header: Order & Ideal
            String header = data.getOrder() != RadiantOrder.NONE
                    ? data.getOrder().getDisplayName() + " (Ideal " + data.getIdealLevel() + ")"
                    : (holdingHonorblade ? "Jezrien's Honorblade" : "Stormlight");
            gui.drawString(font, header, x + 1, y - 11, accentColor, true);

            // Stormlight fill bar
            gui.fill(x, y, x + barW, y + barH, 0xFF152436);
            if (fillW > 0) {
                gui.fill(x, y, x + fillW, y + barH, accentColor);
                gui.fill(x, y, x + fillW, y + 2, 0x99FFFFFF); // top shimmer highlight
            }

            // Numeric & active surge footer
            Surge activeSurge = data.getActiveSurge(holdingHonorblade);
            String footer = activeSurge != null
                    ? String.format("%.0f SL | %s%s", data.getStormlight(), activeSurge.getDisplayName(),
                    data.isAbrasionActive() ? " [ON]" : "")
                    : String.format("%.0f / %.0f SL", data.getStormlight(), data.getMaxStormlight());
            gui.drawString(font, footer, x + 1, y + barH + 3, 0xFFD8F4FF, true);
        }

        // 2. 10-Heartbeat Dead Shardblade Summon Indicator (center above hotbar)
        if (data.isSummoningBlade()) {
            int total = Math.max(1, data.getSummonTotalTicks());
            int rem = data.getSummonTicksRemaining();
            float progress = 1.0f - ((float) rem / total);
            int beats = Math.min(10, Math.max(1, (int) Math.floor(progress * 10.0f) + 1));

            int bw = 140;
            int bh = 6;
            int bx = (screenW - bw) / 2;
            int by = screenH - 72;

            gui.fill(bx - 2, by - 12, bx + bw + 2, by + bh + 2, 0xAA0C1520);
            gui.fill(bx, by, bx + bw, by + bh, 0xFF1E2B3A);
            gui.fill(bx, by, bx + Math.round(bw * progress), by + bh, 0xFF8BE2FF);

            String label = "Summoning Shardblade — Heartbeat " + beats + "/10";
            gui.drawString(font, label, (screenW - font.width(label)) / 2, by - 10, 0xFFBCEFFF, true);
        }

        // 3. Highstorm Banner (top-center when approaching or active)
        int phase = ClientStormlightState.getHighstormPhase();
        if (phase == HighstormSavedData.PHASE_APPROACHING || phase == HighstormSavedData.PHASE_ACTIVE) {
            String text = phase == HighstormSavedData.PHASE_APPROACHING
                    ? "STORMWALL APPROACHING (" + (ClientStormlightState.getHighstormTicksRemaining() / 20) + "s)"
                    : "HIGHSTORM ACTIVE — SEEK SHELTER / INFUSE SPHERES";
            int color = phase == HighstormSavedData.PHASE_ACTIVE ? 0xFF5CE1FF : 0xFFFFD166;
            int tw = font.width(text);
            int tx = (screenW - tw) / 2;
            gui.fill(tx - 6, 6, tx + tw + 6, 20, 0xAA0A1624);
            gui.drawString(font, text, tx, 9, color, true);
        }
    }
}
