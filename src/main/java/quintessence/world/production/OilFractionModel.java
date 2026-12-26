package quintessence.world.production;

import quintessence.Balance;

/**
 * Modello puro per il calcolo delle frazioni di distillazione del petrolio grezzo (§3.2).
 */
public final class OilFractionModel {
    private OilFractionModel() {
    }

    public static final class FractionRates {
        public final float lpg;
        public final float naphtha;
        public final float bitumen;

        public FractionRates(float lpg, float naphtha, float bitumen) {
            this.lpg = lpg;
            this.naphtha = naphtha;
            this.bitumen = bitumen;
        }
    }

    public static FractionRates computeFractions(float totalOutput, float heaviness) {
        if (!Float.isFinite(totalOutput) || totalOutput <= 0.0f) {
            return new FractionRates(0.0f, 0.0f, 0.0f);
        }
        float h = Float.isFinite(heaviness) ? Math.max(0.0f, Math.min(1.0f, heaviness)) : 0.5f;
        float lpgShare = Balance.OIL_LIGHT_LPG_SHARE
            + (Balance.OIL_HEAVY_LPG_SHARE - Balance.OIL_LIGHT_LPG_SHARE) * h;
        float naphthaShare = Balance.OIL_NAPHTHA_SHARE;
        float bitumenShare = Balance.OIL_LIGHT_BITUMEN_SHARE
            + (Balance.OIL_HEAVY_BITUMEN_SHARE - Balance.OIL_LIGHT_BITUMEN_SHARE) * h;
        return new FractionRates(
            totalOutput * lpgShare,
            totalOutput * naphthaShare,
            totalOutput * bitumenShare
        );
    }

    public static float sectorHeaviness(int sectorId) {
        if (sectorId < 0) {
            return 0.5f;
        }
        int mixed = sectorId * 1103515245 + 12345;
        int bucket = (mixed >>> 16) & 0xFF;
        return bucket / 255.0f;
    }
}
