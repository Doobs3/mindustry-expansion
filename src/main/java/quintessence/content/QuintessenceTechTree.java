package quintessence.content;

import mindustry.content.Items;
import mindustry.content.TechTree;
import mindustry.ctype.UnlockableContent;
import mindustry.type.ItemStack;
import quintessence.Balance;
import quintessence.QuintessenceItems;
import quintessence.QuintessenceLiquids;
import quintessence.world.QuintessenceBlocks;

import static mindustry.content.TechTree.*;

/**
 * Configurazione dell'albero tecnologico per il pianeta Athanor.
 * Riferimento: Piano M1-5, Decisioni 0005, 0006, 0008.
 */
public final class QuintessenceTechTree {
    private QuintessenceTechTree() {
    }

    public static void load() {
        setupShownPlanets();

        QuintessencePlanets.athanor.techTree = nodeRoot("athanor", QuintessenceBlocks.coreHearth, () -> {
            // Ramo Logistica Solidi
            node(QuintessenceBlocks.ironConveyor, ItemStack.with(QuintessenceItems.iron, Balance.TECH_COST_CONVEYOR_IRON), () -> {
                node(QuintessenceBlocks.ironRouter, () -> {
                    node(QuintessenceBlocks.ironDistributor);
                });
                node(QuintessenceBlocks.ironJunction);
                node(QuintessenceBlocks.ironSorter);
                node(QuintessenceBlocks.steelConveyor, ItemStack.with(QuintessenceItems.steel, Balance.TECH_COST_STEEL_CONVEYOR_STEEL, Items.metaglass, Balance.TECH_COST_STEEL_CONVEYOR_METAGLASS), () -> {});
            });

            // Ramo Logistica Fluidi
            node(QuintessenceBlocks.ironConduit, ItemStack.with(QuintessenceItems.iron, Balance.TECH_COST_CONVEYOR_IRON), () -> {
                node(QuintessenceBlocks.ironLiquidRouter);
                node(QuintessenceBlocks.ironLiquidJunction);
                node(QuintessenceBlocks.mechanicalPump);
                node(QuintessenceBlocks.desalinator, ItemStack.with(QuintessenceItems.iron, Balance.TECH_COST_DESALINATOR_IRON, Items.copper, Balance.TECH_COST_DESALINATOR_COPPER), () -> {});
                node(QuintessenceBlocks.steelConduit, ItemStack.with(QuintessenceItems.steel, Balance.TECH_COST_STEEL_CONDUIT_STEEL, Items.metaglass, Balance.TECH_COST_STEEL_CONDUIT_METAGLASS), () -> {});
            });

            // Ramo Energia
            node(QuintessenceBlocks.solarPanelBase, ItemStack.with(Items.copper, Balance.TECH_COST_POWER_NODE_COPPER), () -> {
                node(QuintessenceBlocks.copperPowerNode, ItemStack.with(Items.copper, Balance.TECH_COST_POWER_NODE_COPPER, QuintessenceItems.iron, Balance.TECH_COST_CONVEYOR_IRON), () -> {
                    node(QuintessenceBlocks.coalGenerator, ItemStack.with(QuintessenceItems.iron, Balance.TECH_COST_COAL_GEN_IRON, Items.copper, Balance.TECH_COST_POWER_NODE_COPPER), () -> {});
                    node(QuintessenceBlocks.sodiumBattery, ItemStack.with(QuintessenceItems.iron, Balance.TECH_COST_SODIUM_BATTERY_IRON, QuintessenceItems.mineralSalt, Balance.TECH_COST_SODIUM_BATTERY_SALT), () -> {
                        node(QuintessenceBlocks.flywheel, ItemStack.with(QuintessenceItems.steel, Balance.TECH_COST_FLYWHEEL_STEEL, Items.silicon, Balance.TECH_COST_FLYWHEEL_SILICON), () -> {});
                        node(QuintessenceBlocks.gridBreaker, ItemStack.with(QuintessenceItems.steel, Balance.TECH_COST_BREAKER_STEEL, Items.silicon, Balance.TECH_COST_BREAKER_SILICON), () -> {});
                        node(QuintessenceBlocks.dumpLoad, ItemStack.with(QuintessenceItems.steel, Balance.TECH_COST_DUMP_LOAD_STEEL, Items.graphite, Balance.TECH_COST_DUMP_LOAD_GRAPHITE), () -> {});
                    });
                });
            });

            // Ramo Estrazione Mineraria
            node(QuintessenceBlocks.mechanicalDrill, ItemStack.with(QuintessenceItems.iron, Balance.TECH_COST_DRILL_IRON), () -> {
                node(QuintessenceBlocks.plasmaBore, ItemStack.with(QuintessenceItems.iron, Balance.TECH_COST_DRILL_IRON, Items.copper, Balance.TECH_COST_POWER_NODE_COPPER), () -> {});
            });

            // Ramo Fabbriche e Trasformazione
            node(QuintessenceBlocks.ironSmelter, ItemStack.with(QuintessenceItems.iron, Balance.TECH_COST_SMELTER_IRON), () -> {
                node(QuintessenceBlocks.copperSmelter, ItemStack.with(QuintessenceItems.iron, Balance.TECH_COST_SMELTER_IRON, Items.copper, Balance.TECH_COST_POWER_NODE_COPPER), () -> {});
                node(QuintessenceBlocks.scrapSeparator, ItemStack.with(QuintessenceItems.iron, Balance.TECH_COST_SMELTER_IRON, Items.copper, Balance.TECH_COST_POWER_NODE_COPPER), () -> {});
                node(QuintessenceBlocks.siliconArcFurnace, ItemStack.with(QuintessenceItems.iron, Balance.TECH_COST_SILICON_FURNACE_IRON, Items.copper, Balance.TECH_COST_SILICON_FURNACE_COPPER), () -> {
                    node(QuintessenceBlocks.steelSmelter, ItemStack.with(QuintessenceItems.iron, Balance.TECH_COST_STEEL_SMELTER_IRON, Items.silicon, Balance.TECH_COST_STEEL_SMELTER_SILICON), () -> {});
                });
                node(QuintessenceBlocks.graphitePress, ItemStack.with(QuintessenceItems.iron, Balance.TECH_COST_GRAPHITE_PRESS_IRON, Items.copper, Balance.TECH_COST_GRAPHITE_PRESS_COPPER), () -> {});
                node(QuintessenceBlocks.glassKiln, ItemStack.with(QuintessenceItems.iron, Balance.TECH_COST_GLASS_KILN_IRON, QuintessenceItems.mineralSalt, Balance.TECH_COST_GLASS_KILN_SALT), () -> {});
            });

            // Nodi Produzione Risorse Base
            nodeProduce(QuintessenceItems.ironOre, () -> {
                nodeProduce(QuintessenceItems.iron, () -> {
                    nodeProduce(QuintessenceItems.steel, () -> {});
                });
            });
            nodeProduce(QuintessenceItems.copperOre, () -> {
                nodeProduce(Items.copper, () -> {});
            });
            nodeProduce(Items.coal, () -> {
                nodeProduce(Items.graphite, () -> {});
            });
            nodeProduce(QuintessenceLiquids.brine, () -> {});
            nodeProduce(QuintessenceLiquids.purifiedWater, () -> {});
            nodeProduce(QuintessenceItems.mineralSalt, () -> {
                nodeProduce(Items.metaglass, () -> {});
            });
            nodeProduce(Items.silicon, () -> {});
        });
    }

    private static void setupShownPlanets() {
        UnlockableContent[] athanorContent = {
            QuintessenceItems.ironOre,
            QuintessenceItems.copperOre,
            QuintessenceItems.iron,
            QuintessenceLiquids.brine,
            QuintessenceBlocks.coreHearth,
            QuintessenceBlocks.ironConveyor,
            QuintessenceBlocks.ironRouter,
            QuintessenceBlocks.ironJunction,
            QuintessenceBlocks.ironDistributor,
            QuintessenceBlocks.ironSorter,
            QuintessenceBlocks.ironConduit,
            QuintessenceBlocks.ironLiquidRouter,
            QuintessenceBlocks.ironLiquidJunction,
            QuintessenceBlocks.copperPowerNode,
            QuintessenceBlocks.solarPanelBase,
            QuintessenceBlocks.coalGenerator,
            QuintessenceBlocks.mechanicalDrill,
            QuintessenceBlocks.plasmaBore,
            QuintessenceBlocks.mechanicalPump,
            QuintessenceBlocks.ironSmelter,
            QuintessenceBlocks.copperSmelter,
            QuintessenceBlocks.scrapSeparator,
            QuintessenceBlocks.desalinator,
            QuintessenceBlocks.siliconArcFurnace,
            QuintessenceBlocks.steelSmelter,
            QuintessenceBlocks.graphitePress,
            QuintessenceBlocks.glassKiln,
            QuintessenceBlocks.steelConveyor,
            QuintessenceBlocks.steelConduit,
            QuintessenceBlocks.sodiumBattery,
            QuintessenceBlocks.flywheel,
            QuintessenceBlocks.gridBreaker,
            QuintessenceBlocks.dumpLoad,
            QuintessenceItems.mineralSalt,
            QuintessenceItems.steel,
            QuintessenceLiquids.purifiedWater
        };

        for (UnlockableContent c : athanorContent) {
            if (c != null && c.shownPlanets != null) {
                c.shownPlanets.add(QuintessencePlanets.athanor);
            }
        }
        Items.silicon.shownPlanets.add(QuintessencePlanets.athanor);
        Items.graphite.shownPlanets.add(QuintessencePlanets.athanor);
        Items.metaglass.shownPlanets.add(QuintessencePlanets.athanor);
    }
}

