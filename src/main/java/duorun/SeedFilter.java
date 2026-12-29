package duorun;

import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.VanillaLayeredBiomeSource;
import net.minecraft.world.gen.feature.StructureFeature;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** Filtre les seeds 1.16.1 : une structure de départ près de 0,0, plus bastion et forteresse dans le Nether. */
final class SeedFilter {
    static final String[] TYPES = {"village", "shipwreck", "desert_pyramid", "ruined_portal", "buried_treasure"};
    private static final int OVERWORLD_RADIUS = 9; // en chunks
    private static final int NETHER_RADIUS = 10;

    static final class Result {
        final long seed;
        final String type;
        Result(long seed, String type) { this.seed = seed; this.type = type; }
    }

    static Result find(String wanted, boolean nether) {
        List<String> types = new ArrayList<>(Arrays.asList(wanted.trim().isEmpty() ? TYPES : wanted.trim().split("\\s+")));
        if (!Arrays.asList(TYPES).containsAll(types)) return null;
        Random random = new Random();
        String type = types.get(random.nextInt(types.size()));
        long deadline = System.currentTimeMillis() + 20_000;
        while (System.currentTimeMillis() < deadline) {
            long seed = random.nextLong();
            if ((!nether || hasNether(seed)) && hasStart(seed, type)) return new Result(seed, type);
        }
        return null;
    }

    private static boolean hasStart(long seed, String type) {
        List<int[]> candidates = new ArrayList<>();
        switch (type) {
            case "village": addRegions(candidates, seed, 32, 8, 10387312); break;
            case "desert_pyramid": addRegions(candidates, seed, 32, 8, 14357617); break;
            case "shipwreck": addRegions(candidates, seed, 24, 4, 165745295); break;
            case "ruined_portal": addRegions(candidates, seed, 40, 15, 34222645); break;
            default:
                for (int x = -OVERWORLD_RADIUS; x <= OVERWORLD_RADIUS; x++) {
                    for (int z = -OVERWORLD_RADIUS; z <= OVERWORLD_RADIUS; z++) {
                        if (regionRandom(seed, x, z, 10387320).nextFloat() < 0.01F) candidates.add(new int[]{x, z});
                    }
                }
        }
        candidates.removeIf(p -> Math.abs(p[0]) > OVERWORLD_RADIUS || Math.abs(p[1]) > OVERWORLD_RADIUS);
        if (candidates.isEmpty()) return false;
        VanillaLayeredBiomeSource biomes = new VanillaLayeredBiomeSource(seed, false, false);
        StructureFeature<?> feature = StructureFeature.STRUCTURES.get(type);
        for (int[] p : candidates) {
            Biome biome = biomes.getBiomeForNoiseGen(p[0] * 4 + 2, 0, p[1] * 4 + 2);
            if (biome.hasStructureFeature(feature)) return true;
        }
        return false;
    }

    private static boolean hasNether(long seed) {
        boolean bastion = false, fortress = false;
        for (int rx = -1; rx <= 0; rx++) {
            for (int rz = -1; rz <= 0; rz++) {
                Random r = regionRandom(seed, rx, rz, 30084232);
                int x = rx * 27 + r.nextInt(23);
                int z = rz * 27 + r.nextInt(23);
                if (Math.abs(x) > NETHER_RADIUS || Math.abs(z) > NETHER_RADIUS) continue;
                // En 1.16.1 la position et le type sortent du même générateur : 2/5 forteresse, 3/5 bastion
                if (r.nextInt(5) < 2) fortress = true; else bastion = true;
            }
        }
        return bastion && fortress;
    }

    private static void addRegions(List<int[]> out, long seed, int spacing, int separation, int salt) {
        for (int rx = -1; rx <= 0; rx++) {
            for (int rz = -1; rz <= 0; rz++) {
                Random r = regionRandom(seed, rx, rz, salt);
                out.add(new int[]{rx * spacing + r.nextInt(spacing - separation), rz * spacing + r.nextInt(spacing - separation)});
            }
        }
    }

    private static Random regionRandom(long seed, int x, int z, int salt) {
        return new Random(x * 341873128712L + z * 132897987541L + seed + salt);
    }
}
