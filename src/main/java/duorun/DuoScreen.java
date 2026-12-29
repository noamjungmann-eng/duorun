package duorun;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;

import java.util.function.BooleanSupplier;

public class DuoScreen extends Screen {
    private static final DuoConfig CONFIG = new DuoConfig();
    private static boolean initialised;
    private static final int[] INTERVALS = {15, 30, 45, 60, 90, 120, 180, 300};
    private static final String[] NAMES = {"Village", "Épave", "Temple du désert", "Portail en ruine", "Trésor enfoui"};

    private final Screen parent;
    private String status = "Choisis au moins un type de seed";

    public DuoScreen(Screen parent) {
        super(new LiteralText("DuoRun"));
        this.parent = parent;
        if (!initialised) {
            for (String type : SeedFilter.TYPES) CONFIG.types.add(type);
            initialised = true;
        }
    }

    @Override
    protected void init() {
        DuoClient.pending = null;
        int left = width / 2 - 155, right = width / 2 + 5, y = 32;

        cycle(left, y, () -> "Mode : " + (CONFIG.swap ? "Swap" : "Coop"), () -> CONFIG.swap = !CONFIG.swap);
        cycle(right, y, () -> "Swap toutes les " + CONFIG.interval + " s", () -> CONFIG.interval = nextInterval());
        y += 22;
        for (int i = 0; i < SeedFilter.TYPES.length; i++) {
            String type = SeedFilter.TYPES[i], name = NAMES[i];
            toggle(i % 2 == 0 ? left : right, y + (i / 2) * 22, name, () -> CONFIG.types.contains(type), () -> {
                if (!CONFIG.types.remove(type)) CONFIG.types.add(type);
            });
        }
        toggle(right, y + 44, "Bastion + forteresse", () -> CONFIG.nether, () -> CONFIG.nether = !CONFIG.nether);
        y += 70;
        toggle(left, y, "Ordre aléatoire", () -> CONFIG.randomOrder, () -> CONFIG.randomOrder = !CONFIG.randomOrder);
        toggle(right, y, "Demi-cœur", () -> CONFIG.halfHeart, () -> CONFIG.halfHeart = !CONFIG.halfHeart);
        toggle(left, y + 22, "Icare (élytres)", () -> CONFIG.icarus, () -> CONFIG.icarus = !CONFIG.icarus);
        toggle(right, y + 22, "Hardcore", () -> CONFIG.hardcore, () -> CONFIG.hardcore = !CONFIG.hardcore);
        y += 50;

        addButton(new ButtonWidget(left, y, 150, 20, new LiteralText("Héberger un run"), b -> {
            if (CONFIG.types.isEmpty()) {
                status = "Active au moins un type de seed !";
            } else if (!DuoClient.host(CONFIG)) {
                status = "Aucune seed trouvée, réessaie.";
            }
        }));
        addButton(new ButtonWidget(right, y, 150, 20, new LiteralText("Rejoindre mon ami"),
            b -> client.openScreen(new MultiplayerScreen(this))));
        addButton(new ButtonWidget(width / 2 - 75, y + 22, 150, 20, new LiteralText("Retour"),
            b -> client.openScreen(parent)));
    }

    private int nextInterval() {
        for (int value : INTERVALS) if (value > CONFIG.interval) return value;
        return INTERVALS[0];
    }

    private void toggle(int x, int y, String name, BooleanSupplier value, Runnable action) {
        cycle(x, y, () -> name + " : " + (value.getAsBoolean() ? "§aOui" : "§cNon"), action);
    }

    private void cycle(int x, int y, java.util.function.Supplier<String> label, Runnable action) {
        addButton(new ButtonWidget(x, y, 150, 20, new LiteralText(label.get()), b -> {
            action.run();
            b.setMessage(new LiteralText(label.get()));
        }));
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        renderBackground(matrices);
        drawCenteredString(matrices, textRenderer, "DuoRun", width / 2, 8, 0xFFFFFF);
        drawCenteredString(matrices, textRenderer, status, width / 2, 20, 0xAAAAAA);
        super.render(matrices, mouseX, mouseY, delta);
    }
}
