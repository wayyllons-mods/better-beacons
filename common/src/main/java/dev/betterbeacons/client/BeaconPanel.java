package dev.betterbeacons.client;

import dev.betterbeacons.BeaconLevels;
import dev.betterbeacons.BeaconMenuExtension;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.BeaconMenu;

/**
 * The storage side panel drawn to the left of the vanilla beacon GUI. Everything is drawn with plain
 * fills in vanilla GUI colours; no new textures are required.
 */
public final class BeaconPanel {
    public static final int WIDTH = 88;
    public static final int GAP = 1;
    public static final int HEIGHT = 132;
    /** Panel left edge relative to the vanilla GUI's leftPos. */
    public static final int REL_X = -(WIDTH + GAP);
    /** How far the vanilla GUI is shifted right so that GUI + panel stay centred. */
    public static final int SHIFT = (WIDTH + GAP) / 2;
    public static final int TOGGLE_REL_X = REL_X + 5;
    public static final int TOGGLE_REL_Y = 113;
    public static final int TOGGLE_WIDTH = WIDTH - 10;
    public static final int TOGGLE_HEIGHT = 14;

    private static final int TEXT_COLOR = 0xFF404040;
    private static final int TEXT_X = REL_X + 6;
    private static final int TEXT_MAX_WIDTH = WIDTH - 12;

    private BeaconPanel() {
    }

    public static Component tr(String key, String fallback, Object... args) {
        return Component.translatableWithFallback(key, fallback, args);
    }

    /** Background, in absolute screen coordinates; {@code x}/{@code y} are the vanilla GUI's leftPos/topPos. */
    public static void extractBackground(GuiGraphicsExtractor g, int leftPos, int topPos, BeaconMenu menu) {
        int x = leftPos + REL_X;
        int y = topPos;
        int w = WIDTH;
        int h = HEIGHT;
        // Outer border with rounded corners
        g.fill(x + 1, y, x + w - 1, y + h, 0xFF000000);
        g.fill(x, y + 1, x + w, y + h - 1, 0xFF000000);
        // Body, highlight and shadow bevel (vanilla container panel colours)
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFC6C6C6);
        g.fill(x + 1, y + 1, x + w - 3, y + 3, 0xFFFFFFFF);
        g.fill(x + 1, y + 1, x + 3, y + h - 3, 0xFFFFFFFF);
        g.fill(x + 3, y + h - 3, x + w - 1, y + h - 1, 0xFF555555);
        g.fill(x + w - 3, y + 3, x + w - 1, y + h - 1, 0xFF555555);
        // Slot wells for the 9 storage slots
        for (int i = BeaconMenuExtension.STORAGE_SLOT_START; i < BeaconMenuExtension.STORAGE_SLOT_END && i < menu.slots.size(); i++) {
            var slot = menu.slots.get(i);
            int sx = leftPos + slot.x;
            int sy = topPos + slot.y;
            g.fill(sx - 1, sy - 1, sx + 17, sy + 17, 0xFF8B8B8B);
            g.fill(sx - 1, sy - 1, sx + 17, sy, 0xFF373737);
            g.fill(sx - 1, sy - 1, sx, sy + 17, 0xFF373737);
            g.fill(sx, sy + 16, sx + 17, sy + 17, 0xFFFFFFFF);
            g.fill(sx + 16, sy, sx + 17, sy + 17, 0xFFFFFFFF);
        }
    }

    /** Labels, drawn in the screen's label pass (pose already translated to leftPos/topPos). */
    public static void extractLabels(GuiGraphicsExtractor g, Font font, BeaconMenu menu) {
        BeaconMenuExtension ext = (BeaconMenuExtension) menu;
        int levels = menu.getLevels();
        int phys = ext.betterbeacons$getPhysicalLevel();
        int stored = ext.betterbeacons$getStoredCount();

        text(g, font, tr("betterbeacons.gui.storage", "Storage"), 6);

        Component line1;
        Component line2;
        if (levels <= 0) {
            line1 = tr("betterbeacons.gui.inactive", "Inactive");
            line2 = tr("betterbeacons.gui.needs_base", "Needs 3x3 base");
        } else {
            line1 = tr("betterbeacons.gui.level", "Level %s", levels);
            line2 = tr("betterbeacons.gui.range", "Range %s", BeaconLevels.range(levels));
        }
        text(g, font, line1, 78);
        text(g, font, line2, 89);

        Component line3;
        if (levels >= BeaconLevels.MAX_LEVEL) {
            line3 = tr("betterbeacons.gui.blocks_max", "Blocks %s (max)", stored);
        } else if (levels <= 0 || phys <= 0) {
            line3 = tr("betterbeacons.gui.blocks_count", "Blocks %s", stored);
        } else {
            int need = BeaconLevels.storedNeededFor(phys, levels + 1);
            line3 = tr("betterbeacons.gui.blocks", "Blocks %s/%s", stored, need);
        }
        text(g, font, line3, 100);
    }

    private static void text(GuiGraphicsExtractor g, Font font, Component text, int y) {
        int width = font.width(text);
        if (width <= TEXT_MAX_WIDTH) {
            g.text(font, text, TEXT_X, y, TEXT_COLOR, false);
        } else {
            float scale = (float) TEXT_MAX_WIDTH / width;
            g.pose().pushMatrix();
            g.pose().translate(TEXT_X, y + (1.0F - scale) * 4.0F);
            g.pose().scale(scale, scale);
            g.text(font, text, 0, 0, TEXT_COLOR, false);
            g.pose().popMatrix();
        }
    }

    /** Whether an absolute screen position lies inside the panel. */
    public static boolean contains(double mx, double my, int leftPos, int topPos) {
        int x = leftPos + REL_X;
        return mx >= x && mx < x + WIDTH && my >= topPos && my < topPos + HEIGHT;
    }
}
