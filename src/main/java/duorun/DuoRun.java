package duorun;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v1.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.LiteralText;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public class DuoRun implements ModInitializer {
    static final Match MATCH = new Match();
    private final Match match = MATCH;

    @Override
    public void onInitialize() {
        ServerTickEvents.END_SERVER_TICK.register(match::tick);
        CommandRegistrationCallback.EVENT.register((dispatcher, dedicated) -> dispatcher.register(literal("duo")
            .then(literal("swap")
                .executes(c -> start(c, true, 60))
                .then(argument("secondes", IntegerArgumentType.integer(15, 600))
                    .executes(c -> start(c, true, IntegerArgumentType.getInteger(c, "secondes")))))
            .then(literal("coop").executes(c -> start(c, false, 0)))
            .then(literal("stop").executes(c -> {
                match.stop(c.getSource().getMinecraftServer(), "Match arrêté.");
                return 1;
            }))
            .then(literal("option")
                .then(literal("aleatoire").executes(c -> toggle(c, "aleatoire", match.randomOrder = !match.randomOrder)))
                .then(literal("demicoeur").executes(c -> toggle(c, "demicoeur", match.halfHeart = !match.halfHeart)))
                .then(literal("icare").executes(c -> toggle(c, "icare", match.icarus = !match.icarus)))
                .then(literal("hardcore").executes(c -> toggle(c, "hardcore", match.hardcore = !match.hardcore))))
            .then(literal("seed")
                .executes(c -> seed(c, ""))
                .then(argument("types", StringArgumentType.greedyString())
                    .executes(c -> seed(c, StringArgumentType.getString(c, "types")))))));
    }

    private int start(CommandContext<ServerCommandSource> c, boolean swap, int seconds) {
        String error = match.start(c.getSource().getMinecraftServer(), swap, seconds);
        if (error != null) c.getSource().sendError(new LiteralText(error));
        return error == null ? 1 : 0;
    }

    private int toggle(CommandContext<ServerCommandSource> c, String name, boolean value) {
        c.getSource().sendFeedback(new LiteralText(name + " : " + (value ? "activé" : "désactivé")), true);
        return 1;
    }

    private int seed(CommandContext<ServerCommandSource> c, String types) {
        SeedFilter.Result r = SeedFilter.find(types, true);
        if (r == null) {
            c.getSource().sendError(new LiteralText("Aucune seed. Types : " + String.join(" ", SeedFilter.TYPES)));
            return 0;
        }
        String json = "{\"text\":\"Seed " + r.type + " : " + r.seed + " (cliquer pour copier)\",\"color\":\"green\","
            + "\"clickEvent\":{\"action\":\"copy_to_clipboard\",\"value\":\"" + r.seed + "\"}}";
        Match.run(c.getSource().getMinecraftServer(), "tellraw @a " + json);
        return 1;
    }
}
