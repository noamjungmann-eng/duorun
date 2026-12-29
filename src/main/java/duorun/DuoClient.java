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
    private static String seedType;

    static boolean host(DuoConfig config) {
        SeedFilter.Result result = SeedFilter.find(String.join(" ", config.types), config.nether);
        if (result == null) return false;
        pending = config;
        seedType = result.type.replace('_', ' ');
        opened = null;
        countdown = 0;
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
                if (ok) Lobby.send("JOIN");
                Match.run(server, "tellraw @a {\"text\":\"" + (ok
                    ? "Ton ami est en train de rejoindre..."
                    : "Port 25565 occupé : ferme l'autre serveur et relance.") + "\",\"color\":\"yellow\"}");
            });
        }
        ticks++;
        if (server.getPlayerManager().getPlayerList().size() < 2) {
            countdown = 0;
            if (ticks % 20 == 0) Match.run(server, "gamemode spectator @a");
            return;
        }
        countdown++;
        if (countdown == 40) { // laisse le temps à l'ami de finir son chargement
            MinecraftClient client = MinecraftClient.getInstance();
            String host = client.getSession().getUsername();
            java.util.List<String> names = new java.util.ArrayList<>();
            server.getPlayerManager().getPlayerList().forEach(p -> names.add(p.getEntityName()));
            String first = pending.randomOrder ? names.get(new java.util.Random().nextInt(2))
                : names.contains(host) ? host : names.get(0);
            DuoRun.MATCH.first = first;
            String shown = pending.swap ? first : "tous les deux";
            Lobby.send("COUNT " + shown + ";" + seedType);
            client.execute(() -> client.openScreen(new CountdownScreen(shown, seedType)));
        }
        if (countdown >= 240) {
            DuoConfig config = pending;
            pending = null;
            DuoRun.MATCH.start(server, config);
        }
    }
}
