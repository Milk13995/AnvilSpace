package com.milk.anvilplus;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;

import static net.minecraft.world.level.levelgen.RandomSupport.mixStafford13;

/** A frozen snapshot of terrain advected by alternating east-west jets. */
final class GasGiantTerrain {
    private final long seed;
    private final ImprovedNoise warp, folds, detail;
    private final double phase, wave, speed, lift;

    GasGiantTerrain(long seed, PlanetAtmosphere sky, double width, double relief) {
        this.seed = seed;
        var random = new XoroshiroRandomSource(seed ^ 0x51EADFE1526DL);
        warp = new ImprovedNoise(random);
        folds = new ImprovedNoise(random);
        detail = new ImprovedNoise(random);
        phase = 2 * Math.PI * sky.phase();
        wave = Math.PI / (52 + 0.18 * width);
        speed = 0.78 + 0.26 * sky.wind();
        lift = (0.74 + relief / 180) * (0.92 + 0.55 * (sky.density() - 1.32));
    }

    double height(int x, int z) {
        // One elliptical vortex per cell. The largest radius plus jitter stays below
        // half a cell, so both displacement and slope vanish before the next cell.
        int cx = Math.floorDiv(x + 256, 512), cz = Math.floorDiv(z + 256, 512);
        long h = mixStafford13(seed ^ mixStafford13(ChunkPos.asLong(cx, cz)));
        double dx = x - cx * 512 - (cx == 0 && cz == 0 ? 96 : (h & 127) - 64);
        double dz = (z - cz * 512 - ((h >>> 8 & 127) - 64)) * 1.38;
        double radius = 124 + (h >>> 16 & 31);
        double r = Math.sqrt(dx * dx + dz * dz) / radius;
        double u = x, v = z, storm = 0;
        if (r < 1) {
            double envelope = (1 - r * r) * (1 - r * r);
            double angle = (h < 0 ? -1 : 1) * 3.6 * speed * envelope;
            double c = Math.cos(angle), s = Math.sin(angle);
            u += dx * (c - 1) - dz * s;
            v += (dx * s + dz * (c - 1)) / 1.38;
            double wall = (r - 0.29) * 9;
            storm = 39 * Math.exp(-wall * wall) - 34 * Math.exp(-50 * r * r)
                    + 21 * envelope * (2 * dx * dz * Math.cos(2 * angle)
                    + (dx * dx - dz * dz) * Math.sin(2 * angle)) / (dx * dx + dz * dz + 100);
        }

        v += 24 * warp.noise(u / 182, 0, v / 135) + 5 * warp.noise(u / 53, 7, v / 41);
        // Backtrace a steady velocity field with split shear steps. The transverse
        // perturbation rolls up at velocity reversals, where |du/dz| is largest.
        double step = 12 * speed;
        for (int i = 0; i < 5; i++) {
            u -= step * Math.sin(wave * v + phase);
            v -= step * 0.24 * Math.sin(0.047 * u - phase);
        }
        double band = wave * v + phase;
        double turbulence = folds.noise(u / 94, 8, v / 31)
                + 0.36 * folds.noise(u / 38, 19, v / 15);
        double crest = Math.cos(2 * band + 0.8 * turbulence);
        double relief = 17 * Math.sin(band) + 12 * crest + 24 * turbulence + storm;
        return 79 + lift * relief + 4 * detail.noise(x / 16.0, 4, z / 13.0);
    }
}
