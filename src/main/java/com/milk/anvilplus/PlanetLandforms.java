package com.milk.anvilplus;

import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;

import java.util.function.Predicate;

import static net.minecraft.world.level.levelgen.RandomSupport.mixStafford13;

/** Seeded terrain on two scales: continuous mountain belts and local erosion/impact features. */
final class PlanetLandforms {
    static final int VERSION = 2;
    private final int spacing;
    private static final int RADIUS = 110;
    private static final int SEA = PlanetGenerator.SEA;
    private final long seed;
    private final double uplift;
    private final boolean volcanic, frozen, dry;
    private final ImprovedNoise fold, fracture, warp;

    enum Form { ARCH, CRATER, SPIRES, PEAK, CANYON }
    private static final Form[] FORMS = Form.values();
    private static final double[] SPOKE_X = {0, 1, 0.5, -0.5, -1, -0.5, 0.5};
    private static final double[] SPOKE_Z = {0, 0, 0.866, 0.866, 0, -0.866, -0.866};

    record Site(Form form, int x, int z, double cos, double sin, double size, double lift) {}
    record Profile(double height, int floor, int roof) {
        Profile(double height) { this(height, 0, 0); }
    }

    PlanetLandforms(long seed, double relief, boolean volcanic, boolean frozen, boolean dry,
                    boolean rolling, boolean airless) {
        spacing = !rolling ? 448 : airless ? 960 : 768;
        this.seed = seed;
        this.volcanic = volcanic;
        this.frozen = frozen;
        this.dry = dry;
        uplift = 0.84 + relief / 260;
        // Independent stream: never shift the mineral, river or atmosphere random sequences.
        var random = new XoroshiroRandomSource(seed ^ 0x3f8a04df168a00cbL);
        fold = new ImprovedNoise(random);
        fracture = new ImprovedNoise(random);
        warp = new ImprovedNoise(random);
    }

    private int cell(int coordinate) {
        return Math.floorDiv(coordinate + spacing / 2, spacing);
    }

    private Site site(int cx, int cz) {
        long h = mixStafford13(seed ^ mixStafford13(ChunkPos.asLong(cx, cz) ^ 0x534B594CL));
        double angle = ((h >>> 32) & 1023) * (Math.PI / 512);
        double cos = Math.cos(angle), sin = Math.sin(angle);
        int x = cx * spacing + (int) ((h >>> 8) & 255) * 216 / 255 - 108;
        int z = cz * spacing + (int) ((h >>> 16) & 255) * 216 / 255 - 108;
        Form form = FORMS[(int) ((h >>> 24) & 255) % FORMS.length];
        if (cx == 0 && cz == 0) {
            // At the first landing the long axis runs across the view, not under the player.
            int distance = spacing == 448 ? 107 : spacing / 2 - 122;
            x = (int) Math.round(-sin * distance);
            z = (int) Math.round(cos * distance);
            if (volcanic) form = Form.CRATER;
            else if (frozen) form = Form.PEAK;
        }
        double size = 0.84 + ((h >>> 44) & 255) / 1600.0;
        double lift = uplift * (0.9 + (h & 255) / 1280.0);
        if (spacing != 448) lift *= spacing == 960 ? 0.54 : 0.67;
        return new Site(form, x, z, cos, sin, size, lift);
    }

    // The one-column halo stays clear of both features even in the smallest legacy cell.
    Site at(int x, int z) {
        return site(cell(x), cell(z));
    }

    Site nearest(Form form, int x, int z) {
        return nearest(form, x, z, site -> true);
    }

    Site nearest(Form form, int x, int z, Predicate<Site> allowed) {
        Site best = null;
        long distance = Long.MAX_VALUE;
        int cx = cell(x), cz = cell(z);
        for (int i = cx - 5; i <= cx + 5; i++) for (int j = cz - 5; j <= cz + 5; j++) {
            Site candidate = site(i, j);
            if (candidate.form != form) continue;
            long dx = candidate.x - x, dz = candidate.z - z;
            long d = dx * dx + dz * dz;
            if (d < distance && allowed.test(candidate)) {
                distance = d;
                best = candidate;
            }
        }
        return best;
    }

    private static double fade(double low, double high, double value) {
        double t = Mth.clamp((value - low) / (high - low), 0, 1);
        return t * t * (3 - 2 * t);
    }

    // Long, branching crests. The river cuts a pass through the belt with steep shoulders;
    // away from it the summit is no longer capped by the original river valley function.
    double ranges(int x, int z, double u, double v, double ground, double channel, double fine) {
        double belt = fold.noise(u * 0.76, 3, v * 0.76);
        if (belt <= 0.02) return ground;
        double bend = warp.noise(u * 1.7, 2, v * 1.7);
        double spine = 1 - Math.min(1, Math.abs(fracture.noise(u * 1.65 + bend * 0.61, 8, v * 1.65)) * 1.8);
        double crag = 1 - Math.abs(fold.noise(x / 39.0, 25, z / 39.0)) * 1.6;
        double peak = SEA + 12 + uplift * (22 + 83 * spine * spine + 22 * crag + 8 * fine);
        double gain = fade(0.02, 0.41, belt) * fade(0.032, 0.23, channel);
        return ground + gain * Math.max(0, peak - ground);
    }

    Profile sculpt(Site site, int x, int z, double ground, double fine) {
        double dx = x - site.x, dz = z - site.z;
        double radius = Math.sqrt(dx * dx + dz * dz) / site.size;
        if (radius >= RADIUS) return new Profile(ground);
        double a = (dx * site.cos + dz * site.sin) / site.size;
        double b = (dz * site.cos - dx * site.sin) / site.size;
        double bend = warp.noise(x / 47.0, 1, z / 47.0);
        double cut = fracture.noise(x / 10.0, 15, z / 10.0);
        double weight = 1 - fade(77, RADIUS, radius);
        return switch (site.form) {
            case ARCH -> arch(a, b, ground, weight, site.lift, bend, fine, cut);
            case PEAK -> {
                // A saddle separates the main summit and its two asymmetric shoulders.
                double axis = b + 18 * bend + 5 * fine;
                double ridge = 1 - Math.hypot(a / 84, axis / 63);
                if (spacing != 448) {
                    double dome = fade(0, 1, ridge);
                    double peak = SEA + 14 + site.lift * (96 * dome + 5 * bend + 2 * fine);
                    yield new Profile(Mth.lerp(weight * fade(0, 0.4, ridge), ground, Math.max(ground, peak)));
                }
                double west = 0.78 - Math.hypot((a + 45) / 67, (axis - 14) / 52);
                double east = 0.68 - Math.hypot((a - 42) / 58, (axis + 19) / 46);
                ridge = Math.max(ridge, Math.max(west, east));
                double teeth = 1 - Math.abs(fold.noise(a / 27, 21, b / 32));
                double height = SEA + 8 + site.lift * (137 * ridge + 33 * (teeth - 0.6) + 10 * fine + 6 * cut);
                yield new Profile(Mth.lerp(weight, ground, Math.max(ground, height)));
            }
            case CRATER -> {
                double r = Math.hypot(a, b * 1.16) + 6 * bend + 2 * fine;
                double rim = 1 - fade(0, 1, Math.abs(r - 50) / (r < 50 ? 23 : 46));
                double floor = SEA - (dry ? 23 : 14) + 4 * fine + 6 * bend;
                double cone = 1 - fade(0, 17, r);
                double crest = SEA + 4 + site.lift * (volcanic ? 81 : 49) + 17 * bend + 7 * fine + 4 * cut;
                double bowl = Mth.lerp(fade(31, 73, r), floor + 17 * cone, ground);
                yield new Profile(Mth.lerp(weight, ground, Mth.lerp(rim, bowl, crest)));
            }
            case CANYON -> {
                double wall = Math.abs(a + 12 * Math.sin(b / 22) + 11 * bend + 2 * fine);
                double shelf = 0.38 * fade(8, 15, wall) + 0.32 * fade(17, 24, wall) + 0.30 * fade(28, 38, wall);
                double rim = SEA + 11 + site.lift * (65 + 18 * bend + 12 * fine + 5 * cut);
                double valley = Mth.lerp(shelf, SEA - 17 + 1.64 * wall + 3 * fine, rim);
                // Open both ends instead of sealing the canyon into a trench.
                double exit = fade(41, 86, Math.abs(b));
                double h = Mth.lerp(exit, valley, Math.min(ground, SEA + wall));
                yield new Profile(Mth.lerp(weight * (1 - fade(42, 78, wall)), ground, h));
            }
            case SPIRES -> {
                double tower = 0;
                for (int i = 0; i < SPOKE_X.length; i++) {
                    long h0 = mixStafford13(seed ^ ChunkPos.asLong(site.x, site.z) ^ (i * 0x71835f13L));
                    double orbit = 35 + ((h0 >>> 8) & 15);
                    double jitter = ((h0 & 255) - 127) * 0.085;
                    double da = a - SPOKE_X[i] * orbit + SPOKE_Z[i] * jitter;
                    double db = b - SPOKE_Z[i] * orbit - SPOKE_X[i] * jitter;
                    if (da * da + db * db > 38 * 38) continue;
                    double d = Math.sqrt(da * da + db * db) + 3 * fine + 1.6 * cut;
                    double width = 9 + ((h0 >>> 12) & 7);
                    double pillar = (1 - fade(width * 0.45, width, d)) * 0.65
                            + (1 - fade(0, 2 * width, d)) * 0.35;
                    tower = Math.max(tower, pillar * (i == 0 ? 110 : 45 + ((h0 >>> 19) & 63)));
                }
                double basin = SEA + (dry ? 14 : -4) + 10 * bend + 4 * fine;
                double h = Math.max(Mth.lerp(0.78, ground, basin), basin + site.lift * tower);
                yield new Profile(Mth.lerp(weight, ground, h));
            }
        };
    }

    private static Profile arch(double a, double b, double ground, double weight, double lift,
                                double bend, double fine, double cut) {
        double along = Math.abs(a + 3 * bend);
        double across = Math.abs(b + 9 * bend + 3 * fine);
        double toe = fade(22, 47, along) * (1 - fade(47, 83, along));
        double bed = SEA + 9 + 5 * bend + 2 * fine;
        double apron = (1 - fade(23, 61, along)) * (1 - fade(37, 77, across));
        double floor = Mth.lerp(apron, ground, bed);
        double core = 1 - fade(10 + toe * 5, 21 + toe * 26, across + 2 * cut);
        double span = 1 - fade(46, 83, along);
        double crest = bed + lift * (61 + toe * 30 + 11 * fine + 7 * bend + 4 * cut);
        double cap = floor + Math.max(0, crest - floor) * span * core;
        double side = (along + 1.2 * cut) / (28 + 4 * bend + 2 * fine);
        double opening = 1 - side * side;
        if (opening > 0 && weight == 1) {
            // Talus at the feet of the arch, with a mostly level central passage.
            floor += fade(0.55, 1, side) * (8 + 5 * bend + 3 * cut) * (1 - fade(12, 32, across));
            int roof = (int)(bed + 42 * lift * Math.sqrt(opening) + 4 * fine + 2 * cut);
            if (roof + 5 > cap) return new Profile(floor);
            if (roof > (int) floor) return new Profile(cap, (int) floor, roof);
        }
        return new Profile(Mth.lerp(weight, ground, cap));
    }
}
