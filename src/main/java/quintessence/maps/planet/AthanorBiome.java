package quintessence.maps.planet;

import quintessence.Balance;
import quintessence.world.Purity;

public enum AthanorBiome {
    DEEP_BRINE,
    SHALLOW_BRINE,
    SALT_FLAT,
    ROCK,
    CLIFF;

    public static AthanorBiome forHeight(float h) {
        if(h < Balance.BIOME_DEEP_BRINE_MAX) return DEEP_BRINE;
        if(h < Balance.BIOME_SHALLOW_BRINE_MAX) return SHALLOW_BRINE;
        if(h < Balance.BIOME_SALT_FLAT_MAX) return SALT_FLAT;
        if(h < Balance.BIOME_ROCK_MAX) return ROCK;
        return CLIFF;
    }

    public static int purityForNoise(float noise) {
        if(noise < 0.25f) return Purity.POOR;
        if(noise >= 0.85f) return Purity.RICH;
        return Purity.NORMAL;
    }

    public enum WallOreType {
        NONE,
        IRON,
        COPPER
    }

    public static WallOreType wallOreForNoise(float ironNoise, float copperNoise) {
        if(ironNoise > Balance.ATHANOR_WALL_ORE_IRON_THRESHOLD) return WallOreType.IRON;
        if(copperNoise > Balance.ATHANOR_WALL_ORE_COPPER_THRESHOLD) return WallOreType.COPPER;
        return WallOreType.NONE;
    }

    public static boolean isScrapOreNoise(float scrapNoise) {
        return scrapNoise > Balance.ATHANOR_ORE_SCRAP_THRESHOLD;
    }
}

