package quintessence.world.production;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Modello puro per le tre baie produttive 4x4 e la tassonomia dei macromoduli 2x2 (§4.3, Dec. 0003).
 */
public final class FabricationBayModel {
    private FabricationBayModel() {
    }

    public enum BayType {
        MECHANICAL_WORKSHOP,
        CLEAN_ROOM,
        ORDNANCE_YARD
    }

    public enum BayRecipeId {
        HEAVY_MECH_FRAME(BayType.MECHANICAL_WORKSHOP, "heavy-mech-frame", true, null),
        VECTORED_PROPULSION(BayType.MECHANICAL_WORKSHOP, "vectored-propulsion-module", true, null),
        SILICON_WAFER(BayType.CLEAN_ROOM, "silicon-wafer", false, null),
        AVIONICS_GUIDANCE(BayType.CLEAN_ROOM, "avionics-guidance-module", true, null),
        KINETIC_TURRET(BayType.ORDNANCE_YARD, "kinetic-turret-module", true, null),
        SATURATION_LAUNCHER(BayType.ORDNANCE_YARD, "saturation-launcher-module", true, null),
        SUPERCONDUCTING_COIL(BayType.CLEAN_ROOM, "superconducting-coil", true, "avionics-guidance-module"),
        COLOSSAL_CHASSIS(BayType.MECHANICAL_WORKSHOP, "colossal-chassis", true, "heavy-mech-frame"),
        DIRECTED_BEAM_PROJECTOR(BayType.ORDNANCE_YARD, "directed-beam-projector", true, "superconducting-coil");

        public final BayType bayType;
        public final String outputId;
        public final boolean outputsMacromodule;
        public final String requiredPayloadInputId;

        BayRecipeId(BayType bayType, String outputId, boolean outputsMacromodule, String requiredPayloadInputId) {
            this.bayType = bayType;
            this.outputId = outputId;
            this.outputsMacromodule = outputsMacromodule;
            this.requiredPayloadInputId = requiredPayloadInputId;
        }
    }

    public static boolean isTier5Recipe(BayRecipeId recipe) {
        return recipe != null && recipe.requiredPayloadInputId != null;
    }

    public static List<BayRecipeId> recipesForBay(BayType bayType) {
        if (bayType == null) {
            return Collections.emptyList();
        }
        switch (bayType) {
            case MECHANICAL_WORKSHOP:
                return Arrays.asList(
                    BayRecipeId.HEAVY_MECH_FRAME,
                    BayRecipeId.VECTORED_PROPULSION,
                    BayRecipeId.COLOSSAL_CHASSIS
                );
            case CLEAN_ROOM:
                return Arrays.asList(
                    BayRecipeId.SILICON_WAFER,
                    BayRecipeId.AVIONICS_GUIDANCE,
                    BayRecipeId.SUPERCONDUCTING_COIL
                );
            case ORDNANCE_YARD:
                return Arrays.asList(
                    BayRecipeId.KINETIC_TURRET,
                    BayRecipeId.SATURATION_LAUNCHER,
                    BayRecipeId.DIRECTED_BEAM_PROJECTOR
                );
            default:
                return Collections.emptyList();
        }
    }

    public static boolean isValidSelection(BayType bayType, BayRecipeId recipe) {
        return bayType != null && recipe != null && recipe.bayType == bayType;
    }

    public static boolean isTwoFactorSatisfied(String expectedA, String expectedB, String presentA, String presentB) {
        if (expectedA == null || expectedB == null || presentA == null || presentB == null) {
            return false;
        }
        boolean direct = expectedA.equals(presentA) && expectedB.equals(presentB);
        boolean swapped = expectedA.equals(presentB) && expectedB.equals(presentA);
        return direct || swapped;
    }

    public static boolean canAcceptPayloadIntoSilo(int currentCount, int maxCapacity) {
        return maxCapacity > 0 && currentCount >= 0 && currentCount < maxCapacity;
    }
}
