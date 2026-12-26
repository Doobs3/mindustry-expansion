package quintessence.content;

import mindustry.content.Items;
import mindustry.ctype.UnlockableContent;
import mindustry.type.ItemStack;
import quintessence.Balance;
import quintessence.QuintessenceItems;
import quintessence.QuintessenceLiquids;
import quintessence.world.QuintessenceTier3Blocks;

import static mindustry.content.TechTree.*;

/**
 * Configurazione del ramo Tier 3 dell'albero tecnologico di Athanor (Milestone M3).
 */
public final class QuintessenceTier3TechTree {
    private QuintessenceTier3TechTree() {
    }

    public static void attachNodes() {
        // Estrazione e Pompe T3
        node(QuintessenceTier3Blocks.pneumaticDrill,
            ItemStack.with(QuintessenceItems.steel, Balance.TECH_COST_PNEUMATIC_DRILL_STEEL, Items.copper, Balance.TECH_COST_PNEUMATIC_DRILL_COPPER),
            () -> {
                node(QuintessenceTier3Blocks.largePlasmaBore,
                    ItemStack.with(QuintessenceItems.hardenedSteel, Balance.TECH_COST_LARGE_PLASMA_BORE_HARDENED, QuintessenceItems.aluminium, Balance.TECH_COST_LARGE_PLASMA_BORE_ALUMINIUM, Items.silicon, Balance.TECH_COST_LARGE_PLASMA_BORE_SILICON),
                    () -> {});
                node(QuintessenceTier3Blocks.oilExtractor,
                    ItemStack.with(QuintessenceItems.hardenedSteel, Balance.TECH_COST_OIL_EXTRACTOR_HARDENED, QuintessenceItems.steel, Balance.TECH_COST_OIL_EXTRACTOR_STEEL, Items.silicon, Balance.TECH_COST_OIL_EXTRACTOR_SILICON),
                    () -> {});
            });

        // Metallurgia e Chimica T3
        node(QuintessenceTier3Blocks.hardenedSteelFurnace,
            ItemStack.with(QuintessenceItems.steel, Balance.TECH_COST_HARDENED_FURNACE_STEEL, Items.graphite, Balance.TECH_COST_HARDENED_FURNACE_GRAPHITE, Items.silicon, Balance.TECH_COST_HARDENED_FURNACE_SILICON),
            () -> {
                node(QuintessenceTier3Blocks.bauxiteElectrolyzer,
                    ItemStack.with(QuintessenceItems.hardenedSteel, Balance.TECH_COST_BAUXITE_ELECTROLYZER_HARDENED, Items.copper, Balance.TECH_COST_BAUXITE_ELECTROLYZER_COPPER, Items.silicon, Balance.TECH_COST_BAUXITE_ELECTROLYZER_SILICON),
                    () -> {});
                node(QuintessenceTier3Blocks.distillationTower,
                    ItemStack.with(QuintessenceItems.hardenedSteel, Balance.TECH_COST_DISTILLATION_HARDENED, Items.metaglass, Balance.TECH_COST_DISTILLATION_METAGLASS, QuintessenceItems.steel, Balance.TECH_COST_DISTILLATION_STEEL),
                    () -> {
                        node(QuintessenceTier3Blocks.gasTurbine,
                            ItemStack.with(QuintessenceItems.aluminium, Balance.TECH_COST_GAS_TURBINE_ALUMINIUM, QuintessenceItems.hardenedSteel, Balance.TECH_COST_GAS_TURBINE_HARDENED, Items.silicon, Balance.TECH_COST_GAS_TURBINE_SILICON),
                            () -> {});
                        node(QuintessenceTier3Blocks.naphthaGenerator,
                            ItemStack.with(QuintessenceItems.hardenedSteel, Balance.TECH_COST_NAPHTHA_GEN_HARDENED, QuintessenceItems.steel, Balance.TECH_COST_NAPHTHA_GEN_STEEL, Items.metaglass, Balance.TECH_COST_NAPHTHA_GEN_METAGLASS),
                            () -> {});
                    });
                node(QuintessenceTier3Blocks.electrolyzerCell,
                    ItemStack.with(QuintessenceItems.aluminium, Balance.TECH_COST_ELECTROLYZER_ALUMINIUM, QuintessenceItems.hardenedSteel, Balance.TECH_COST_ELECTROLYZER_HARDENED, Items.silicon, Balance.TECH_COST_ELECTROLYZER_SILICON),
                    () -> {});
                node(QuintessenceTier3Blocks.chlorAlkaliCell,
                    ItemStack.with(QuintessenceItems.steel, Balance.TECH_COST_CHLOR_ALKALI_STEEL, Items.graphite, Balance.TECH_COST_CHLOR_ALKALI_GRAPHITE, Items.lead, Balance.TECH_COST_CHLOR_ALKALI_LEAD),
                    () -> {});
            });

        // Accumulo T3
        node(QuintessenceTier3Blocks.leadBattery,
            ItemStack.with(Items.lead, Balance.TECH_COST_LEAD_BATTERY_LEAD, QuintessenceItems.steel, Balance.TECH_COST_LEAD_BATTERY_STEEL, QuintessenceItems.mineralSalt, Balance.TECH_COST_LEAD_BATTERY_SALT),
            () -> {});

        // Logistica Fluidi Pressurizzata T3
        node(QuintessenceTier3Blocks.rotaryPump,
            ItemStack.with(QuintessenceItems.steel, Balance.TECH_COST_ROTARY_PUMP_STEEL, Items.metaglass, Balance.TECH_COST_ROTARY_PUMP_METAGLASS),
            () -> {
                node(QuintessenceTier3Blocks.pressurizedConduit,
                    ItemStack.with(QuintessenceItems.hardenedSteel, Balance.TECH_COST_PRESSURIZED_CONDUIT_HARDENED, Items.metaglass, Balance.TECH_COST_PRESSURIZED_CONDUIT_METAGLASS),
                    () -> {
                        node(QuintessenceTier3Blocks.hydraulicBoosterPump,
                            ItemStack.with(QuintessenceItems.steel, Balance.TECH_COST_HYDRAULIC_BOOSTER_STEEL, QuintessenceItems.aluminium, Balance.TECH_COST_HYDRAULIC_BOOSTER_ALUMINIUM, Items.metaglass, Balance.TECH_COST_HYDRAULIC_BOOSTER_METAGLASS),
                            () -> {});
                        node(QuintessenceTier3Blocks.gasCompressor,
                            ItemStack.with(QuintessenceItems.hardenedSteel, Balance.TECH_COST_GAS_COMPRESSOR_HARDENED, QuintessenceItems.aluminium, Balance.TECH_COST_GAS_COMPRESSOR_ALUMINIUM, Items.silicon, Balance.TECH_COST_GAS_COMPRESSOR_SILICON),
                            () -> {});
                    });
                node(QuintessenceTier3Blocks.flareVent,
                    ItemStack.with(QuintessenceItems.steel, Balance.TECH_COST_FLARE_VENT_STEEL, QuintessenceItems.iron, Balance.TECH_COST_FLARE_VENT_IRON),
                    () -> {});
                node(QuintessenceTier3Blocks.ventedLiquidTank,
                    ItemStack.with(QuintessenceItems.hardenedSteel, Balance.TECH_COST_VENTED_TANK_HARDENED, Items.metaglass, Balance.TECH_COST_VENTED_TANK_METAGLASS),
                    () -> {});
            });

        // Biomeccanica T2/T3
        node(QuintessenceTier3Blocks.nutrientMixer,
            ItemStack.with(QuintessenceItems.iron, Balance.TECH_COST_NUTRIENT_MIXER_IRON, QuintessenceItems.mineralSalt, Balance.TECH_COST_NUTRIENT_MIXER_SALT, Items.copper, Balance.TECH_COST_NUTRIENT_MIXER_COPPER),
            () -> {
                node(QuintessenceTier3Blocks.bioplasticCell,
                    ItemStack.with(QuintessenceItems.hardenedSteel, Balance.TECH_COST_BIOPLASTIC_CELL_HARDENED, Items.metaglass, Balance.TECH_COST_BIOPLASTIC_CELL_METAGLASS, QuintessenceItems.steel, Balance.TECH_COST_BIOPLASTIC_CELL_STEEL),
                    () -> {});
                node(QuintessenceTier3Blocks.biogasCell,
                    ItemStack.with(QuintessenceItems.hardenedSteel, Balance.TECH_COST_BIOGAS_CELL_HARDENED, Items.metaglass, Balance.TECH_COST_BIOGAS_CELL_METAGLASS, QuintessenceItems.steel, Balance.TECH_COST_BIOGAS_CELL_STEEL),
                    () -> {});
            });

        // Nodi Produzione Risorse T2/T3
        nodeProduce(QuintessenceLiquids.bioNutrients, () -> {
            nodeProduce(QuintessenceItems.bioplastic, () -> {});
        });
        nodeProduce(QuintessenceItems.bauxite, () -> {
            nodeProduce(QuintessenceItems.aluminium, () -> {});
        });
        nodeProduce(Items.lead, () -> {});
        nodeProduce(QuintessenceItems.hardenedSteel, () -> {});
        nodeProduce(QuintessenceLiquids.crudeOil, () -> {
            nodeProduce(QuintessenceLiquids.lpg, () -> {});
            nodeProduce(QuintessenceLiquids.naphtha, () -> {});
            nodeProduce(QuintessenceLiquids.bitumen, () -> {});
        });
        nodeProduce(QuintessenceLiquids.hydrogen, () -> {});
        nodeProduce(QuintessenceLiquids.ozone, () -> {});
        nodeProduce(QuintessenceLiquids.chlorine, () -> {});
        nodeProduce(QuintessenceLiquids.causticSoda, () -> {});
    }

    public static void setupShownPlanets() {
        UnlockableContent[] t3Content = {
            QuintessenceItems.bauxite,
            QuintessenceItems.hardenedSteel,
            QuintessenceItems.aluminium,
            QuintessenceItems.bioplastic,
            QuintessenceLiquids.bioNutrients,
            QuintessenceLiquids.crudeOil,
            QuintessenceLiquids.lpg,
            QuintessenceLiquids.naphtha,
            QuintessenceLiquids.bitumen,
            QuintessenceLiquids.hydrogen,
            QuintessenceLiquids.ozone,
            QuintessenceLiquids.chlorine,
            QuintessenceLiquids.causticSoda,
            QuintessenceTier3Blocks.pneumaticDrill,
            QuintessenceTier3Blocks.largePlasmaBore,
            QuintessenceTier3Blocks.rotaryPump,
            QuintessenceTier3Blocks.oilExtractor,
            QuintessenceTier3Blocks.hardenedSteelFurnace,
            QuintessenceTier3Blocks.bauxiteElectrolyzer,
            QuintessenceTier3Blocks.leadBattery,
            QuintessenceTier3Blocks.distillationTower,
            QuintessenceTier3Blocks.gasTurbine,
            QuintessenceTier3Blocks.naphthaGenerator,
            QuintessenceTier3Blocks.pressurizedConduit,
            QuintessenceTier3Blocks.hydraulicBoosterPump,
            QuintessenceTier3Blocks.gasCompressor,
            QuintessenceTier3Blocks.flareVent,
            QuintessenceTier3Blocks.ventedLiquidTank,
            QuintessenceTier3Blocks.electrolyzerCell,
            QuintessenceTier3Blocks.chlorAlkaliCell,
            QuintessenceTier3Blocks.nutrientMixer,
            QuintessenceTier3Blocks.bioplasticCell,
            QuintessenceTier3Blocks.biogasCell
        };

        for (UnlockableContent c : t3Content) {
            if (c != null && c.shownPlanets != null) {
                c.shownPlanets.add(QuintessencePlanets.athanor);
            }
        }
        Items.lead.shownPlanets.add(QuintessencePlanets.athanor);
    }
}
