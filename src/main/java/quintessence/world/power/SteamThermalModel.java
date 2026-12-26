package quintessence.world.power;

/**
 * Modello matematico puro per centrale ad alta pressione, cogenerazione a vapore e condensatore (§5.1–§5.3, M2-4).
 * Privo di dipendenze statiche da Arc/Mindustry per consentire test unitari deterministici.
 */
public final class SteamThermalModel {
    private SteamThermalModel() {
    }

    public static final class CogenerationStep {
        public final float waterConsumed;
        public final float steamProduced;

        public CogenerationStep(float waterConsumed, float steamProduced) {
            this.waterConsumed = waterConsumed;
            this.steamProduced = steamProduced;
        }
    }

    public static float computeHighPressureEfficiency(boolean hasPurifiedWater, boolean hasBrine) {
        return (!hasBrine && hasPurifiedWater) ? 1.0f : 0.0f;
    }

    public static float computeCoalGeneratorEfficiency(boolean hasPurifiedWater, boolean hasBrine) {
        if (hasBrine) {
            return quintessence.Balance.COAL_GEN_BRINE_EFFICIENCY;
        }
        if (hasPurifiedWater) {
            return quintessence.Balance.COAL_GEN_PURIFIED_EFFICIENCY;
        }
        return quintessence.Balance.COAL_GEN_DRY_EFFICIENCY;
    }

    public static CogenerationStep computeCogenerationStep(
        float craftEfficiency,
        float availableWater,
        float freeSteamCapacity,
        float waterRatePerTick,
        float steamRatePerTick,
        float deltaTicks
    ) {
        if (!Float.isFinite(craftEfficiency)
            || !Float.isFinite(availableWater)
            || !Float.isFinite(freeSteamCapacity)
            || !Float.isFinite(waterRatePerTick)
            || !Float.isFinite(steamRatePerTick)
            || !Float.isFinite(deltaTicks)
            || craftEfficiency <= 0.0f
            || availableWater <= 0.0f
            || freeSteamCapacity <= 0.0f
            || waterRatePerTick <= 0.0f
            || steamRatePerTick <= 0.0f
            || deltaTicks <= 0.0f) {
            return new CogenerationStep(0.0f, 0.0f);
        }

        float maxWater = waterRatePerTick * craftEfficiency * deltaTicks;
        float maxSteam = steamRatePerTick * craftEfficiency * deltaTicks;
        float waterRatio = availableWater / maxWater;
        float steamRatio = freeSteamCapacity / maxSteam;
        float ratio = Math.min(1.0f, Math.min(waterRatio, steamRatio));
        if (ratio <= 0.0f || !Float.isFinite(ratio)) {
            return new CogenerationStep(0.0f, 0.0f);
        }

        return new CogenerationStep(maxWater * ratio, maxSteam * ratio);
    }

    public static float computeCogenerationRecoveryRatio(
        float furnacePowerKw,
        float furnaceSteamRate,
        float turbinePowerKw,
        float turbineSteamRate
    ) {
        if (!Float.isFinite(furnacePowerKw)
            || !Float.isFinite(furnaceSteamRate)
            || !Float.isFinite(turbinePowerKw)
            || !Float.isFinite(turbineSteamRate)
            || furnacePowerKw <= 0.0f
            || furnaceSteamRate <= 0.0f
            || turbinePowerKw <= 0.0f
            || turbineSteamRate <= 0.0f) {
            return 0.0f;
        }
        return ((furnaceSteamRate / turbineSteamRate) * turbinePowerKw) / furnacePowerKw;
    }

    public static float computeTurbineOutputKw(
        float steamAvailableRate,
        float turbineMaxSteamRate,
        float turbineNominalKw
    ) {
        if (!Float.isFinite(steamAvailableRate)
            || !Float.isFinite(turbineMaxSteamRate)
            || !Float.isFinite(turbineNominalKw)
            || steamAvailableRate <= 0.0f
            || turbineMaxSteamRate <= 0.0f
            || turbineNominalKw <= 0.0f) {
            return 0.0f;
        }
        float factor = Math.min(1.0f, steamAvailableRate / turbineMaxSteamRate);
        return factor * turbineNominalKw;
    }

    public static float computeCondenserWaterOutput(float exhaustSteamIn, float recoveryRatio) {
        if (!Float.isFinite(exhaustSteamIn)
            || !Float.isFinite(recoveryRatio)
            || exhaustSteamIn <= 0.0f
            || recoveryRatio <= 0.0f) {
            return 0.0f;
        }
        return exhaustSteamIn * Math.min(1.0f, recoveryRatio);
    }
}
