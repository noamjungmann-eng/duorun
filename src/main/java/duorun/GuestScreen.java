package duorun;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

public class GuestScreen extends Screen {
    private final Screen parent;
    private TextFieldWidget ip;

    GuestScreen(Screen parent) {
        super(new LiteralText("Rejoindre"));
        this.parent = parent;
    }

    private static Path ipFile() {
        return MinecraftClient.getInstance().runDirectory.toPath().resolve("duorun-ip.txt");
    }

    @Override
    protected void init() {
        ip = new TextFieldWidget(textRenderer, width / 2 - 100, 50, 200, 20, new LiteralText("IP Radmin de l'hôte"));
        ip.setMaxLength(64);
        try {
            ip.setText(new String(Files.readAllBytes(ipFile()), StandardCharsets.UTF_8).trim());
        } catch (IOException ignored) {
            // première utilisation
        }
        children.add(ip);
        addButton(new ButtonWidget(width / 2 - 100, 76, 200, 20, new LiteralText("Rejoindre la salle"), b -> {
            String address = ip.getText().trim();
            if (address.isEmpty()) return;
            try {
                Files.write(ipFile(), address.getBytes(StandardCharsets.UTF_8));
            } catch (IOException ignored) {
            }
            Lobby.join(address);
        }));
        addButton(new ButtonWidget(width / 2 - 100, height - 30, 200, 20, new LiteralText("Quitter la salle"), b -> {
            Lobby.close();
            client.openScreen(parent);
        }));
    }

    @Override
    public void tick() {
        ip.tick();
    }

    @Override
    public void render(MatrixStack m, int mouseX, int mouseY, float delta) {
        Ui.background(m, width, height);
        drawCenteredString(m, textRenderer, "Rejoindre mon ami (tape son IP, sans :25565)", width / 2, 34, 0xFFFFFF);
        Ui.panel(m, width / 2 - 155, 104, 310, 60);
        if (Lobby.peerName != null) {
            drawCenteredString(m, textRenderer, "§aDans la salle de " + Lobby.peerName, width / 2, 112, 0xFFFFFF);
            drawCenteredString(m, textRenderer, "En attente du lancement par l'hôte", width / 2, 126, 0xAAAAAA);
            textRenderer.drawWithShadow(m, Lobby.settings, width / 2 - textRenderer.getWidth(Lobby.settings) / 2, 144, 0xFFFFFF);
        } else {
            drawCenteredString(m, textRenderer, Lobby.status, width / 2, 126, 0xAAAAAA);
        }
        ip.render(m, mouseX, mouseY, delta);
        super.render(m, mouseX, mouseY, delta);
    }
}
