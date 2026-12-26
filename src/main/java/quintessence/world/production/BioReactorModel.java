package quintessence.world.production;

import quintessence.Balance;

/**
 * Modello puro per celle modulari biologiche aggregate e coltura viva (§6.1, §6.2).
 */
public final class BioReactorModel {
    private BioReactorModel() {
    }

    public enum BioSpecialization {
        NONE,
        BIOPLASTIC,
        BIOGAS,
        BIOFILTER
    }

    public enum CultureState {
        NOMINAL,
        STASIS,
        DRYING,
        DORMANT,
        SHOCK_RESTART
    }

    public static final class CultureSnapshot {
        public final CultureState state;
        public final float drySeconds;
        public final float shockSeconds;
        public final float yieldFactor;
        public final float nutrientFactor;
        public final float powerMultiplier;

        public CultureSnapshot(
            CultureState state,
            float drySeconds,
            float shockSeconds,
            float yieldFactor,
            float nutrientFactor,
            float powerMultiplier
        ) {
            this.state = state;
            this.drySeconds = drySeconds;
            this.shockSeconds = shockSeconds;
            this.yieldFactor = yieldFactor;
            this.nutrientFactor = nutrientFactor;
            this.powerMultiplier = powerMultiplier;
        }

        public static CultureSnapshot initial() {
            return new CultureSnapshot(CultureState.NOMINAL, 0.0f, 0.0f, 1.0f, 1.0f, 1.0f);
        }
    }

    public static float clusterEfficiencyMultiplier(int clusterSize) {
        if (clusterSize <= 1) {
            return 1.0f;
        }
        float bonus = Math.min(
            Balance.BIO_CLUSTER_MAX_BONUS,
            (clusterSize - 1) * Balance.BIO_CLUSTER_BONUS_PER_CELL
        );
        return 1.0f + bonus;
    }

    public static boolean canMerge(BioSpecialization a, BioSpecialization b) {
        return a != null && b != null && a != BioSpecialization.NONE && a == b;
    }

    public static BioSpecialization resolveSpecializationOnPlace(
        BioSpecialization current,
        BioSpecialization... neighbors
    ) {
        if (current != null && current != BioSpecialization.NONE) {
            return current;
        }
        if (neighbors == null || neighbors.length == 0) {
            return BioSpecialization.NONE;
        }
        BioSpecialization found = BioSpecialization.NONE;
        for (BioSpecialization neighbor : neighbors) {
            if (neighbor == null || neighbor == BioSpecialization.NONE) {
                continue;
            }
            if (found == BioSpecialization.NONE) {
                found = neighbor;
            } else if (found != neighbor) {
                return BioSpecialization.NONE;
            }
        }
        return found;
    }

    public static CultureSnapshot stepCulture(
        CultureSnapshot current,
        boolean hasNutrients,
        boolean outputFull,
        float dtSeconds
    ) {
        CultureSnapshot base = current != null ? current : CultureSnapshot.initial();
        float dt = Float.isFinite(dtSeconds) && dtSeconds > 0.0f ? dtSeconds : 0.0f;

        if (!hasNutrients) {
            if (base.state == CultureState.DORMANT) {
                return new CultureSnapshot(
                    CultureState.DORMANT,
                    Balance.BIO_DRY_COLLAPSE_SECONDS,
                    0.0f,
                    0.0f,
                    0.0f,
                    0.0f
                );
            }
            float nextDry = Math.min(Balance.BIO_DRY_COLLAPSE_SECONDS, base.drySeconds + dt);
            if (nextDry >= Balance.BIO_DRY_COLLAPSE_SECONDS) {
                return new CultureSnapshot(
                    CultureState.DORMANT,
                    Balance.BIO_DRY_COLLAPSE_SECONDS,
                    0.0f,
                    0.0f,
                    0.0f,
                    0.0f
                );
            }
            return new CultureSnapshot(CultureState.DRYING, nextDry, 0.0f, 0.0f, 0.0f, 1.0f);
        }

        if (base.state == CultureState.DORMANT) {
            float remaining = Math.max(0.0f, Balance.BIO_SHOCK_RESTART_SECONDS - dt);
            if (remaining <= 0.0f) {
                return outputFull
                    ? new CultureSnapshot(CultureState.STASIS, 0.0f, 0.0f, 0.0f, Balance.BIO_STASIS_NUTRIENT_FACTOR, 1.0f)
                    : CultureSnapshot.initial();
            }
            return new CultureSnapshot(
                CultureState.SHOCK_RESTART,
                0.0f,
                remaining,
                0.0f,
                1.0f,
                Balance.BIO_SHOCK_POWER_MULTIPLIER
            );
        }

        if (base.state == CultureState.SHOCK_RESTART) {
            float remaining = Math.max(0.0f, base.shockSeconds - dt);
            if (remaining <= 0.0f) {
                return outputFull
                    ? new CultureSnapshot(CultureState.STASIS, 0.0f, 0.0f, 0.0f, Balance.BIO_STASIS_NUTRIENT_FACTOR, 1.0f)
                    : CultureSnapshot.initial();
            }
            return new CultureSnapshot(
                CultureState.SHOCK_RESTART,
                0.0f,
                remaining,
                0.0f,
                1.0f,
                Balance.BIO_SHOCK_POWER_MULTIPLIER
            );
        }

        if (outputFull) {
            return new CultureSnapshot(
                CultureState.STASIS,
                0.0f,
                0.0f,
                0.0f,
                Balance.BIO_STASIS_NUTRIENT_FACTOR,
                1.0f
            );
        }
        return CultureSnapshot.initial();
    }
}
