package com.milk.anvilplus;

import dev.dubhe.anvilcraft.block.entity.celestial.*;

enum PlanetKind {
    STANDARD(0), FLESH(1), HOLLOW(2), INTELLIGENCE(3), ERROR(4), LIVING(5), CIVILIZED(6), LEGACY_OVERWORLD(7), RESOURCE(0);

    final int sky;
    PlanetKind(int sky) { this.sky = sky; }

    static PlanetKind special(CelestialBodyData body) {
        if (!(body instanceof SpecialCelestialBodyData s)) return STANDARD;
        if (ResourcePlanet.matches(s)) return RESOURCE;
        if (s.isLandable()) return STANDARD;
        return switch (s.recipeId()) {
            case "anvilcraft:special_celestial_body/flesh_planet" -> FLESH;
            case "anvilcraft:special_celestial_body/hollow_planet" -> HOLLOW;
            case "anvilcraft:special_celestial_body/intelligent_planet" -> INTELLIGENCE;
            case "anvilcraft:special_celestial_body/error_planet" -> ERROR;
            default -> STANDARD;
        };
    }

    static PlanetKind of(CelestialBodyData body, PlanetaryResourceSet resources) {
        PlanetKind fixed = special(body);
        if (fixed != STANDARD || resources == null) return fixed;
        if (resources.hasCivilization() || !resources.getOfferings().isEmpty()) return CIVILIZED;
        return !resources.getBiologicalItems().isEmpty() || !resources.getBiologicalFluids().isEmpty()
                ? LIVING : STANDARD;
    }

    boolean fertile() { return this == LIVING || this == CIVILIZED; }
}
