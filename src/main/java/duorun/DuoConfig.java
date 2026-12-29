package duorun;

import java.util.LinkedHashSet;
import java.util.Set;

/** Réglages choisis dans le menu, conservés tant que le jeu est ouvert. */
public final class DuoConfig {
    public boolean swap = true, randomOrder, halfHeart, icarus, hardcore, nether = true;
    public int interval = 60;
    public final Set<String> types = new LinkedHashSet<>();
}
