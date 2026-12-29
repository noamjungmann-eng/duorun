package duorun;

import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.packet.s2c.play.HeldItemChangeS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

final class Match {
    boolean randomOrder, halfHeart, icarus, hardcore;
    String first; // joueur annoncé sur l'écran de départ

    private boolean running, swap, wasDead;
    private int interval, remaining, elapsed;
    private UUID active, waiting;
    private MinecraftServer owner;

    static int run(MinecraftServer server, String command) {
        return server.getCommandManager().execute(server.getCommandSource().withSilent(), command);
    }

    String start(MinecraftServer server, DuoConfig config) {
        randomOrder = config.randomOrder;
        halfHeart = config.halfHeart;
        icarus = config.icarus;
        hardcore = config.hardcore;
        return start(server, config.swap, config.interval);
    }

    String start(MinecraftServer server, boolean swapMode, int seconds) {
        if (running && owner == server) return "Un match est déjà en cours (/duo stop).";
        List<ServerPlayerEntity> players = new ArrayList<>(server.getPlayerManager().getPlayerList());
        if (players.size() != 2) return "Il faut exactement 2 joueurs connectés.";
        int index = randomOrder ? new Random().nextInt(2) : 0;
        if (first != null) index = players.get(1).getEntityName().equals(first) ? 1 : 0;
        first = null;
        ServerPlayerEntity a = players.get(index);
        ServerPlayerEntity b = players.get(1 - index);
        owner = server;
        active = a.getUuid();
        waiting = b.getUuid();
        swap = swapMode;
        interval = remaining = seconds * 20;
        elapsed = 0;
        wasDead = false;

        run(server, "gamemode survival @a");
        run(server, "clear @a");
        run(server, "effect clear @a");
        run(server, "xp set @a 0 levels");
        run(server, "xp set @a 0 points");
        run(server, "advancement revoke @a everything");
        run(server, "time set 0");
        run(server, "attribute " + a.getEntityName() + " minecraft:generic.max_health base set " + (halfHeart ? 1 : 20));
        run(server, "attribute " + b.getEntityName() + " minecraft:generic.max_health base set " + (halfHeart ? 1 : 20));
        for (ServerPlayerEntity p : players) {
            p.setHealth(p.getMaxHealth());
            CompoundTag food = new CompoundTag();
            food.putInt("foodLevel", 20);
            food.putInt("foodTickTimer", 0);
            food.putFloat("foodSaturationLevel", 5);
            food.putFloat("foodExhaustionLevel", 0);
            p.getHungerManager().fromTag(food);
        }
        run(server, "spreadplayers 0 0 0 100 false " + a.getEntityName());
        run(server, "tp " + b.getEntityName() + " " + a.getEntityName());
        if (icarus) {
            for (ServerPlayerEntity p : swap ? players.subList(index, index + 1) : players) {
                run(server, "replaceitem entity " + p.getEntityName() + " armor.chest minecraft:elytra");
                run(server, "give " + p.getEntityName() + " minecraft:firework_rocket 64");
            }
        }
        if (swap) spectate(b, a);
        running = true;
        return null;
    }

    void tick(MinecraftServer server) {
        if (!running) return;
        if (owner != server) { running = false; return; } // monde quitté
        ServerPlayerEntity a = server.getPlayerManager().getPlayer(active);
        ServerPlayerEntity b = server.getPlayerManager().getPlayer(waiting);
        if (a == null || b == null) return; // en pause tant qu'un joueur est déconnecté

        // fin du run : un joueur entre dans le portail de sortie de l'End
        if (a.notInAnyWorld || (!swap && b.notInAnyWorld)) {
            stop(server, "GG ! Temps : " + time(elapsed));
            return;
        }
        boolean dead = !a.isAlive() || (!swap && !b.isAlive());
        if (dead && !wasDead && hardcore) {
            stop(server, "Mort en hardcore. Run terminé à " + time(elapsed));
            return;
        }
        wasDead = dead;
        elapsed++;

        if (swap && a.isAlive()) {
            spectate(b, a);
            if (--remaining <= 0) {
                swap(server, a, b);
                remaining = interval;
                return;
            }
        }
        if (elapsed % 10 == 0) {
            String text = time(elapsed);
            if (swap) {
                text += "  |  " + a.getEntityName() + " joue, swap dans " + ((remaining + 19) / 20) + " s";
            }
            run(server, "title @a actionbar {\"text\":\"" + text + "\"}");
        }
    }

    private void spectate(ServerPlayerEntity watcher, ServerPlayerEntity target) {
        if (!watcher.isSpectator()) run(watcher.server, "gamemode spectator " + watcher.getEntityName());
        if (watcher.world != target.world) {
            watcher.setCameraEntity(watcher);
            watcher.teleport((ServerWorld) target.world, target.getX(), target.getY(), target.getZ(), target.yaw, target.pitch);
        }
        watcher.setCameraEntity(target);
    }

    /** "from" joue, "to" regarde : "to" reprend exactement son état. */
    private void swap(MinecraftServer server, ServerPlayerEntity from, ServerPlayerEntity to) {
        from.closeHandledScreen();
        Entity vehicle = from.getVehicle();
        Vec3d velocity = from.getVelocity();
        float fall = from.fallDistance;
        from.stopRiding();

        to.setCameraEntity(to);
        run(server, "gamemode survival " + to.getEntityName());
        to.teleport((ServerWorld) from.world, from.getX(), from.getY(), from.getZ(), from.yaw, from.pitch);

        to.inventory.deserialize(from.inventory.serialize(new ListTag()));
        to.inventory.selectedSlot = from.inventory.selectedSlot;
        to.networkHandler.sendPacket(new HeldItemChangeS2CPacket(to.inventory.selectedSlot));
        for (int i = 0; i < from.getEnderChestInventory().size(); i++) {
            to.getEnderChestInventory().setStack(i, from.getEnderChestInventory().getStack(i).copy());
        }

        CompoundTag food = new CompoundTag();
        from.getHungerManager().toTag(food);
        to.getHungerManager().fromTag(food);

        to.clearStatusEffects();
        for (StatusEffectInstance effect : from.getStatusEffects()) {
            to.addStatusEffect(new StatusEffectInstance(effect));
        }
        to.setHealth(from.getHealth());
        to.setAir(from.getAir());
        to.extinguish();
        if (from.isOnFire()) to.setOnFireFor(8);

        to.experienceLevel = from.experienceLevel;
        to.experienceProgress = from.experienceProgress;
        to.totalExperience = from.totalExperience;
        to.addExperienceLevels(0); // force l'envoi au client

        to.fallDistance = fall;
        to.setVelocity(velocity);
        to.velocityModified = true;
        if (vehicle != null) to.startRiding(vehicle, true);

        from.inventory.deserialize(new ListTag());
        from.extinguish();
        spectate(from, to);

        active = to.getUuid();
        waiting = from.getUuid();
        run(server, "title " + to.getEntityName() + " title {\"text\":\"À toi !\",\"color\":\"gold\"}");
    }

    void stop(MinecraftServer server, String message) {
        if (!running) return;
        running = false;
        ServerPlayerEntity a = server.getPlayerManager().getPlayer(active);
        ServerPlayerEntity b = server.getPlayerManager().getPlayer(waiting);
        if (swap && b != null) {
            b.setCameraEntity(b);
            run(server, "gamemode survival " + b.getEntityName());
            if (a != null && !a.notInAnyWorld) run(server, "tp " + b.getEntityName() + " " + a.getEntityName());
        }
        if (a != null) run(server, "attribute " + a.getEntityName() + " minecraft:generic.max_health base set 20");
        if (b != null) run(server, "attribute " + b.getEntityName() + " minecraft:generic.max_health base set 20");
        run(server, "tellraw @a {\"text\":\"" + message + "\",\"color\":\"yellow\"}");
    }

    private static String time(int ticks) {
        int s = ticks / 20;
        return String.format("%02d:%02d:%02d", s / 3600, s / 60 % 60, s % 60);
    }
}
