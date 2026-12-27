package quintessence.world.production;

import quintessence.Balance;

/**
 * Modello puro per la Piattaforma di Bio-Coltura Marina Galleggiante (2x2, T3, §6.3).
 * Le lavorazioni pesanti a idrocarburi (bioplastica/biogas) sono categoricamente escluse in mare.
 */
public final class OffshoreBioModel {
    private OffshoreBioModel() {
    }

    public enum MarineSpecialization {
        ALGAL_PHOTOLYSIS,
        ALGAL_BIOMASS,
        BIO_FILTRATION
    }

    public static boolean isAllowedOffshore(BioReactorModel.BioSpecialization terrestrialSpec) {
        return terrestrialSpec == BioReactorModel.BioSpecialization.BIOFILTER;
    }

    public static boolean canUseAlgalBiomassAsCoalSubstitute(String targetProcess) {
        if (targetProcess == null) {
            return false;
        }
        return "thermal-generator".equals(targetProcess)
            || "nutrient-mixer".equals(targetProcess)
            || "bio-cell".equals(targetProcess);
    }

    public static float computeFilteredWaterOutput(float acidWasteInput) {
        if (!Float.isFinite(acidWasteInput) || acidWasteInput <= 0.0f) {
            return 0.0f;
        }
        return acidWasteInput * Balance.BIO_FILTER_RECOVERY_RATIO;
    }

    public static float marinePowerKw(MarineSpecialization spec) {
        return spec == null ? 0.0f : Balance.OFFSHORE_BIO_POWER_KW;
    }
}
