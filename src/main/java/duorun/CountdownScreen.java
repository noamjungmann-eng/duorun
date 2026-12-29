package duorun;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;

public class CountdownScreen extends Screen {
    private final String first, seedType;
    private int ticks = 200;

    CountdownScreen(String first, String seedType) {
        super(new LiteralText("Départ"));
        this.first = first;
        this.seedType = seedType;
    }

    @Override
    public void tick() {
        if (--ticks <= 0) client.openScreen(null);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void render(MatrixStack m, int mouseX, int mouseY, float delta) {
        Ui.background(m, width, height);
        int cx = width / 2, cy = height / 2;
        Ui.panel(m, cx - 120, cy - 60, 240, 120);
        drawCenteredString(m, textRenderer, "Premier joueur : §a" + first, cx, cy - 45, 0xFFFFFF);
        drawCenteredString(m, textRenderer, "Seed : §e" + seedType, cx, cy - 28, 0xFFFFFF);
        drawCenteredString(m, textRenderer, "Départ dans " + ((ticks + 19) / 20), cx, cy + 5, 0xFFFFFF);
        fill(m, cx - 100, cy + 30, cx - 100 + ticks, cy + 36, Ui.ACCENT);
    }
}
