package duorun;

import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.util.math.MatrixStack;

/** Couleurs et cadres communs aux écrans DuoRun. */
final class Ui {
    static final int ACCENT = 0xFF2FD3A5, PANEL = 0xD0101820;

    static void background(MatrixStack m, int width, int height) {
        DrawableHelper.fill(m, 0, 0, width, height, 0xFF0B1117);
        DrawableHelper.fill(m, 0, 0, width, 3, ACCENT);
    }

    static void panel(MatrixStack m, int x, int y, int w, int h) {
        DrawableHelper.fill(m, x, y, x + w, y + h, PANEL);
        DrawableHelper.fill(m, x, y, x + 2, y + h, ACCENT);
    }
}
