package duorun;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.DataPackSettings;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.registry.RegistryTracker;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameMode;
import net.minecraft.world.GameRules;
import net.minecraft.world.gen.GeneratorOptions;
import net.minecraft.world.level.LevelInfo;

import java.util.OptionalLong;

public class DuoClient implements ClientModInitializer {
    static DuoConfig pending;
    private static int ticks, countdown;
    private static MinecraftServer opened;

    static boolean host(DuoConfig config) {
        SeedFilter.Result result = SeedFilter.find(String.join(" ", config.types), config.nether);
        if (result == null) return false;
        pending = config;
        opened = null;
        countdown = 100;
        LevelInfo info = new LevelInfo("DuoRun", GameMode.SURVIVAL, false, Difficulty.EASY, false,
            new GameRules(), DataPackSettings.SAFE_MODE);
        GeneratorOptions options = GeneratorOptions.getDefaultOptions().withHardcore(false, OptionalLong.of(result.seed));
        MinecraftClient.getInstance().method_29607("DuoRun-" + System.currentTimeMillis(), info,
            RegistryTracker.create(), options);
        return true;
    }

    @Override
    public void onInitializeClient() {
        ServerTickEvents.END_SERVER_TICK.register(this::tick);
    }

    /** Attend l'ami : ouvre le LAN, met l'hôte en spectateur, puis lance le match. */
    private void tick(MinecraftServer server) {
        if (pending == null || server.getPlayerManager().getPlayerList().isEmpty()) return;
        if (opened != server) {
            opened = server;
            MinecraftClient.getInstance().execute(() -> {
                boolean ok = server.openToLan(GameMode.SURVIVAL, false, 25565);
                Match.run(server, "tellraw @a {\"text\":\"" + (ok
                    ? "En attente de ton ami : connexion directe vers TON-IP-VPN:25565"
                    : "Port 25565 occupé : ferme l'autre serveur et relance.") + "\",\"color\":\"yellow\"}");
            });
        }
        ticks++;
        if (server.getPlayerManager().getPlayerList().size() < 2) {
            countdown = 100;
            if (ticks % 20 == 0) Match.run(server, "gamemode spectator @a");
            return;
        }
        if (countdown % 20 == 0 && countdown > 0) {
            Match.run(server, "title @a title {\"text\":\"" + countdown / 20 + "\"}");
        }
        if (--countdown <= 0) {
            DuoConfig config = pending;
            pending = null;
            DuoRun.MATCH.start(server, config);
        }
    }
}
