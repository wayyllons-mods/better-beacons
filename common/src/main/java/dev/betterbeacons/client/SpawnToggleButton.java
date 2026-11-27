package dev.betterbeacons.client;

import dev.betterbeacons.BeaconMenuExtension;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.BeaconMenu;

/** Slide switch for the per-beacon hostile spawn blocking toggle. */
public class SpawnToggleButton extends AbstractButton {
    private static final int TRACK_W = 20;
    private static final int TRACK_H = 10;
    private final BeaconMenu menu;
    private final Component label;

    public SpawnToggleButton(int x, int y, int width, int height, BeaconMenu menu) {
        super(x, y, width, height, BeaconPanel.tr("betterbeacons.gui.spawn_toggle", "Block Mobs"));
        this.menu = menu;
        this.label = BeaconPanel.tr("betterbeacons.gui.spawn_toggle", "Block Mobs");
        this.setTooltip(Tooltip.create(BeaconPanel.tr(
            "betterbeacons.gui.spawn_toggle.tooltip",
            "While this beacon is active, natural hostile mob and phantom spawns are blocked within its effect range. Spawners, spawn eggs, raids and patrols are not affected."
        )));
    }

    private boolean isOn() {
        return ((BeaconMenuExtension) this.menu).betterbeacons$isSpawnBlocking();
    }

    @Override
    public void onPress(InputWithModifiers input) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, BeaconMenuExtension.BUTTON_TOGGLE_SPAWN_BLOCKING);
        }
    }

    @Override
    public Component getMessage() {
        return CommonComponents.optionStatus(this.label, this.isOn());
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean on = this.isOn();
        int x = this.getX();
        int y = this.getY();
        boolean hot = this.isHoveredOrFocused();
        g.text(minecraft.font, this.label, x, y + (this.height - 8) / 2, hot ? 0xFF000000 : 0xFF404040, false);

        int tx = x + this.width - TRACK_W;
        int ty = y + (this.height - TRACK_H) / 2;
        // track
        g.fill(tx, ty, tx + TRACK_W, ty + TRACK_H, hot ? 0xFFFFFFFF : 0xFF000000);
        g.fill(tx + 1, ty + 1, tx + TRACK_W - 1, ty + TRACK_H - 1, on ? 0xFF3C9C3C : 0xFF6E6E6E);
        // knob
        int kw = TRACK_H - 2;
        int kx = on ? tx + TRACK_W - 1 - kw : tx + 1;
        int ky = ty + 1;
        g.fill(kx, ky, kx + kw, ky + kw, 0xFF373737);
        g.fill(kx, ky, kx + kw - 1, ky + kw - 1, 0xFFFFFFFF);
        g.fill(kx + 1, ky + 1, kx + kw - 1, ky + kw - 1, 0xFFC6C6C6);
    }

    @Override
    public void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
