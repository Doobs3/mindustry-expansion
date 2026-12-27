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
        COPPER,
        BAUXITE,
        TITANIUM
    }

    public static WallOreType wallOreForNoise(float ironNoise, float copperNoise) {
        if(ironNoise > Balance.ATHANOR_WALL_ORE_IRON_THRESHOLD) return WallOreType.IRON;
        if(copperNoise > Balance.ATHANOR_WALL_ORE_COPPER_THRESHOLD) return WallOreType.COPPER;
        return WallOreType.NONE;
    }

    public static WallOreType wallOreForNoise(float ironNoise, float copperNoise, float bauxiteNoise) {
        WallOreType base = wallOreForNoise(ironNoise, copperNoise);
        if(base != WallOreType.NONE) return base;
        if(bauxiteNoise > Balance.ATHANOR_WALL_ORE_BAUXITE_THRESHOLD) return WallOreType.BAUXITE;
        return WallOreType.NONE;
    }

    public static WallOreType wallOreForNoise(float ironNoise, float copperNoise, float bauxiteNoise, float titaniumNoise) {
        WallOreType base = wallOreForNoise(ironNoise, copperNoise, bauxiteNoise);
        if(base != WallOreType.NONE) return base;
        if(titaniumNoise > Balance.ATHANOR_WALL_ORE_TITANIUM_THRESHOLD) return WallOreType.TITANIUM;
        return WallOreType.NONE;
    }

    public static boolean isTitaniumOreNoise(float titaniumNoise) {
        return titaniumNoise > Balance.ATHANOR_ORE_TITANIUM_THRESHOLD;
    }

    public static boolean isUraniumOreNoise(float uraniumNoise) {
        return uraniumNoise > Balance.ATHANOR_ORE_URANIUM_THRESHOLD;
    }

    public static boolean isScrapOreNoise(float scrapNoise) {
        return scrapNoise > Balance.ATHANOR_ORE_SCRAP_THRESHOLD;
    }

    public static boolean isBauxiteOreNoise(float bauxiteNoise) {
        return bauxiteNoise > Balance.ATHANOR_ORE_BAUXITE_THRESHOLD;
    }

    public static boolean isLeadOreNoise(float leadNoise) {
        return leadNoise > Balance.ATHANOR_ORE_LEAD_THRESHOLD;
    }

    public static boolean isSaltFlatOreNoise(float saltOreNoise) {
        return saltOreNoise > Balance.ATHANOR_SALT_FLAT_ORE_THRESHOLD;
    }

    public static boolean isCrudeOilPoolNoise(float oilNoise) {
        return oilNoise > Balance.ATHANOR_CRUDE_OIL_POOL_THRESHOLD;
    }

    public static boolean isOilShaleNoise(float shaleNoise) {
        return shaleNoise > Balance.ATHANOR_OIL_SHALE_THRESHOLD;
    }
}

