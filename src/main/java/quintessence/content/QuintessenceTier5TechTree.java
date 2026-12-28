package quintessence.content;

import mindustry.ctype.UnlockableContent;
import mindustry.type.ItemStack;
import quintessence.Balance;
import quintessence.QuintessenceItems;
import quintessence.QuintessenceUnits;
import quintessence.world.QuintessenceTier5Blocks;

import static mindustry.content.TechTree.*;

/**
 * Configurazione del ramo Tier 5 Endgame dell'albero tecnologico di Athanor (Milestone M5).
 */
public final class QuintessenceTier5TechTree {
    private QuintessenceTier5TechTree() {
    }

    public static void attachNodes() {
        node(QuintessenceTier5Blocks.surgeSmelter,
            ItemStack.with(
                QuintessenceItems.titanium, Balance.TECH_COST_T5_BASE,
                QuintessenceItems.carbide, Balance.TECH_COST_T5_BASE
            ),
            () -> {
                node(QuintessenceTier5Blocks.fusionReactor,
                    ItemStack.with(
                        QuintessenceItems.surgeAlloy, Balance.TECH_COST_T5_ADVANCED,
                        QuintessenceItems.carbide, Balance.TECH_COST_T5_FUSION
                    ),
                    () -> {});
                node(QuintessenceTier5Blocks.unitAssemblerT5,
                    ItemStack.with(
                        QuintessenceItems.surgeAlloy, Balance.TECH_COST_T5_ADVANCED,
                        QuintessenceItems.carbide, Balance.TECH_COST_T5_ASSEMBLER
                    ),
                    () -> {});
            });

        nodeProduce(QuintessenceItems.surgeAlloy, () -> {});
    }

    public static void setupShownPlanets() {
        UnlockableContent[] t5Content = {
            QuintessenceItems.surgeAlloy,
            QuintessenceUnits.plasmaColossusT5,
            QuintessenceTier5Blocks.superconductingCoil,
            QuintessenceTier5Blocks.colossalChassis,
            QuintessenceTier5Blocks.directedBeamProjector,
            QuintessenceTier5Blocks.surgeSmelter,
            QuintessenceTier5Blocks.fusionReactor,
            QuintessenceTier5Blocks.unitAssemblerT5
        };

        for (UnlockableContent c : t5Content) {
            if (c != null && c.shownPlanets != null) {
                c.shownPlanets.add(QuintessencePlanets.athanor);
            }
        }
    }
}
