package quintessence.world.power;

import quintessence.Balance;

/**
 * Modello puro per sicurezza nucleare T4: surriscaldamento fissione, ebollizione vasca scorie,
 * cratere statico da fallout e velocità di bonifica Hazmat (§5.2, §8, Decisione 0004).
 */
public final class NuclearSafetyModel {
    private NuclearSafetyModel() {
    }

    public static float stepCoreHeat(
        float currentHeat,
        boolean activeFuel,
        boolean hasCryoCooling,
        boolean wasteFull,
        float dtSeconds
    ) {
        float base = Float.isFinite(currentHeat) ? Math.max(0.0f, Math.min(1.0f, currentHeat)) : 0.0f;
        float dt = Float.isFinite(dtSeconds) && dtSeconds > 0.0f ? dtSeconds : 0.0f;

        if (!activeFuel) {
            return Math.max(0.0f, base - Balance.FISSION_COOL_RATE_PER_SECOND * dt);
        }
        if (!hasCryoCooling || wasteFull) {
            return Math.min(1.0f, base + Balance.FISSION_HEAT_RISE_PER_SECOND * dt);
        }
        return Math.max(0.0f, base - Balance.FISSION_COOL_RATE_PER_SECOND * dt);
    }

    public static boolean isMeltdownTriggered(float heat) {
        return Float.isFinite(heat) && heat >= 1.0f;
    }

    public static float stepPoolBoilTimer(
        float currentDrySeconds,
        boolean hasWaste,
        boolean hasPurifiedWater,
        float dtSeconds
    ) {
        float base = Float.isFinite(currentDrySeconds) ? Math.max(0.0f, currentDrySeconds) : 0.0f;
        float dt = Float.isFinite(dtSeconds) && dtSeconds > 0.0f ? dtSeconds : 0.0f;

        if (!hasWaste) {
            return Math.max(0.0f, base - dt * 2.0f);
        }
        if (hasPurifiedWater) {
            return Math.max(0.0f, base - dt * 2.0f);
        }
        return Math.min(Balance.WASTE_POOL_BOIL_SECONDS, base + dt);
    }

    public static boolean isPoolBoiloutTriggered(float drySeconds) {
        return Float.isFinite(drySeconds) && drySeconds >= Balance.WASTE_POOL_BOIL_SECONDS;
    }

    public static int clampFalloutRadius(int radius) {
        if (radius < Balance.FALLOUT_CRATER_RADIUS_MIN) {
            return Balance.FALLOUT_CRATER_RADIUS_MIN;
        }
        if (radius > Balance.FALLOUT_CRATER_RADIUS_MAX) {
            return Balance.FALLOUT_CRATER_RADIUS_MAX;
        }
        return radius;
    }

    public static boolean isWithinCrater(int dx, int dy, int radius) {
        if (radius <= 0) {
            return false;
        }
        return dx * dx + dy * dy <= radius * radius;
    }

    public static float decontaminateRate(boolean usesCausticSoda, boolean usesPurifiedWater) {
        if (usesCausticSoda) {
            return Balance.HAZMAT_WATER_DECONTAM_RATE * Balance.HAZMAT_SODA_DECONTAM_MULTIPLIER;
        }
        if (usesPurifiedWater) {
            return Balance.HAZMAT_WATER_DECONTAM_RATE;
        }
        return 0.0f;
    }

    public static float advanceDecontamination(float progress, boolean usesCausticSoda, boolean usesPurifiedWater, float dtSeconds) {
        float base = Float.isFinite(progress) ? Math.max(0.0f, Math.min(1.0f, progress)) : 0.0f;
        float dt = Float.isFinite(dtSeconds) && dtSeconds > 0.0f ? dtSeconds : 0.0f;
        float rate = decontaminateRate(usesCausticSoda, usesPurifiedWater);
        return Math.min(1.0f, base + rate * dt);
    }
}
