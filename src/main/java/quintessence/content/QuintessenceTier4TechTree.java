package quintessence.content;

import mindustry.ctype.UnlockableContent;
import mindustry.type.ItemStack;
import quintessence.Balance;
import quintessence.QuintessenceItems;
import quintessence.QuintessenceLiquids;
import quintessence.QuintessenceUnits;
import quintessence.world.QuintessenceTier4Blocks;

import static mindustry.content.TechTree.*;

/**
 * Configurazione del ramo T3 Offshore e Tier 4 dell'albero tecnologico di Athanor (Milestone M4).
 */
public final class QuintessenceTier4TechTree {
    private QuintessenceTier4TechTree() {
    }

    public static void attachNodes() {
        // Offshore T3
        node(QuintessenceTier4Blocks.offshoreBioFarm,
            ItemStack.with(QuintessenceItems.steel, Balance.TECH_COST_T4_LOGISTICS, QuintessenceItems.bioplastic, Balance.TECH_COST_T4_LOGISTICS),
            () -> {});
        node(QuintessenceTier4Blocks.offshoreOilRig,
            ItemStack.with(QuintessenceItems.hardenedSteel, Balance.TECH_COST_T4_BASE, QuintessenceItems.aluminium, Balance.TECH_COST_T4_LOGISTICS),
            () -> {
                node(QuintessenceTier4Blocks.coastalOilTerminal,
                    ItemStack.with(QuintessenceItems.hardenedSteel, Balance.TECH_COST_T4_LOGISTICS, QuintessenceItems.steel, Balance.TECH_COST_T4_BASE),
                    () -> {});
            });

        // Chimica, Metallurgia, Criogenia e Bio-Filtro T4
        node(QuintessenceTier4Blocks.acidSynthesisReactor,
            ItemStack.with(QuintessenceItems.hardenedSteel, Balance.TECH_COST_T4_BASE, QuintessenceItems.aluminium, Balance.TECH_COST_T4_LOGISTICS),
            () -> {
                node(QuintessenceTier4Blocks.bauxiteLeachingVat,
                    ItemStack.with(QuintessenceItems.titanium, Balance.TECH_COST_T4_LOGISTICS, QuintessenceItems.hardenedSteel, Balance.TECH_COST_T4_BASE),
                    () -> {
                        node(QuintessenceTier4Blocks.slagNeutralizer,
                            ItemStack.with(QuintessenceItems.hardenedSteel, Balance.TECH_COST_T4_LOGISTICS),
                            () -> {});
                        node(QuintessenceTier4Blocks.slagBioFilter,
                            ItemStack.with(QuintessenceItems.bioplastic, Balance.TECH_COST_T4_LOGISTICS),
                            () -> {});
                    });
                node(QuintessenceTier4Blocks.bioFilterCell,
                    ItemStack.with(QuintessenceItems.titanium, Balance.TECH_COST_T4_LOGISTICS, QuintessenceItems.bioplastic, Balance.TECH_COST_T4_LOGISTICS),
                    () -> {});
                node(QuintessenceTier4Blocks.titaniumPurifier,
                    ItemStack.with(QuintessenceItems.hardenedSteel, Balance.TECH_COST_T4_BASE, QuintessenceItems.aluminium, Balance.TECH_COST_T4_BASE),
                    () -> {
                        node(QuintessenceTier4Blocks.carbideSinteringFurnace,
                            ItemStack.with(QuintessenceItems.titanium, Balance.TECH_COST_T4_ADVANCED),
                            () -> {});
                        node(QuintessenceTier4Blocks.crackingUnit,
                            ItemStack.with(QuintessenceItems.titanium, Balance.TECH_COST_T4_BASE),
                            () -> {});
                        node(QuintessenceTier4Blocks.cryoMixer,
                            ItemStack.with(QuintessenceItems.titanium, Balance.TECH_COST_T4_BASE),
                            () -> {
                                node(QuintessenceTier4Blocks.cryoChiller,
                                    ItemStack.with(QuintessenceItems.titanium, Balance.TECH_COST_T4_LOGISTICS),
                                    () -> {});
                            });
                    });
            });

        // Trivelle Pesanti T4
        node(QuintessenceTier4Blocks.impactDrill,
            ItemStack.with(QuintessenceItems.titanium, Balance.TECH_COST_T4_BASE, QuintessenceItems.hardenedSteel, Balance.TECH_COST_T4_BASE),
            () -> {
                node(QuintessenceTier4Blocks.blastDrill,
                    ItemStack.with(QuintessenceItems.carbide, Balance.TECH_COST_T4_ADVANCED, QuintessenceItems.titanium, Balance.TECH_COST_T4_ADVANCED),
                    () -> {});
            });

        // Nucleare & Hazmat T4
        node(QuintessenceTier4Blocks.uraniumCentrifuge,
            ItemStack.with(QuintessenceItems.titanium, Balance.TECH_COST_T4_ADVANCED, QuintessenceItems.hardenedSteel, Balance.TECH_COST_T4_ADVANCED),
            () -> {
                node(QuintessenceTier4Blocks.fissionPlant,
                    ItemStack.with(QuintessenceItems.titanium, Balance.TECH_COST_T4_NUCLEAR, QuintessenceItems.carbide, Balance.TECH_COST_T4_BASE),
                    () -> {
                        node(QuintessenceTier4Blocks.wasteCoolingPool,
                            ItemStack.with(QuintessenceItems.titanium, Balance.TECH_COST_T4_BASE),
                            () -> {});
                        node(QuintessenceTier4Blocks.wasteReprocessor,
                            ItemStack.with(QuintessenceItems.titanium, Balance.TECH_COST_T4_ADVANCED, QuintessenceItems.carbide, Balance.TECH_COST_T4_LOGISTICS),
                            () -> {});
                        node(QuintessenceTier4Blocks.hazmatUnitBay,
                            ItemStack.with(QuintessenceItems.titanium, Balance.TECH_COST_T4_BASE, QuintessenceItems.bioplastic, Balance.TECH_COST_T4_LOGISTICS),
                            () -> {});
                    });
            });

        // Logistica Pesante 2x2 e Baie 4x4
        node(QuintessenceTier4Blocks.heavyPayloadConveyor,
            ItemStack.with(QuintessenceItems.titanium, Balance.TECH_COST_T4_LOGISTICS, QuintessenceItems.hardenedSteel, Balance.TECH_COST_T4_LOGISTICS),
            () -> {
                node(QuintessenceTier4Blocks.heavyPayloadRouter,
                    ItemStack.with(QuintessenceItems.titanium, Balance.TECH_COST_T4_LOGISTICS),
                    () -> {});
                node(QuintessenceTier4Blocks.moduleSilo,
                    ItemStack.with(QuintessenceItems.titanium, Balance.TECH_COST_T4_BASE, QuintessenceItems.carbide, Balance.TECH_COST_T4_LOGISTICS),
                    () -> {});
                node(QuintessenceTier4Blocks.mechanicalWorkshop,
                    ItemStack.with(QuintessenceItems.titanium, Balance.TECH_COST_T4_BAY, QuintessenceItems.carbide, Balance.TECH_COST_T4_BASE),
                    () -> {
                        node(QuintessenceTier4Blocks.unitAssemblerT4,
                            ItemStack.with(QuintessenceItems.titanium, Balance.TECH_COST_T4_BAY, QuintessenceItems.carbide, Balance.TECH_COST_T4_BASE),
                            () -> {});
                    });
                node(QuintessenceTier4Blocks.cleanRoom,
                    ItemStack.with(QuintessenceItems.titanium, Balance.TECH_COST_T4_BAY, QuintessenceItems.bioplastic, Balance.TECH_COST_T4_BASE),
                    () -> {
                        node(QuintessenceTier4Blocks.cargoDroneFactory,
                            ItemStack.with(QuintessenceItems.titanium, Balance.TECH_COST_T4_BAY, QuintessenceItems.aluminium, Balance.TECH_COST_T4_ADVANCED),
                            () -> {
                                node(QuintessenceTier4Blocks.cargoDroneHangar,
                                    ItemStack.with(QuintessenceItems.titanium, Balance.TECH_COST_T4_BASE),
                                    () -> {
                                        node(QuintessenceTier4Blocks.cargoDroneDock,
                                            ItemStack.with(QuintessenceItems.titanium, Balance.TECH_COST_T4_LOGISTICS),
                                            () -> {});
                                        node(QuintessenceTier4Blocks.cargoLoadStation,
                                            ItemStack.with(QuintessenceItems.titanium, Balance.TECH_COST_T4_LOGISTICS),
                                            () -> {});
                                        node(QuintessenceTier4Blocks.cargoUnloadStation,
                                            ItemStack.with(QuintessenceItems.titanium, Balance.TECH_COST_T4_LOGISTICS),
                                            () -> {});
                                    });
                            });
                    });
                node(QuintessenceTier4Blocks.ordnanceYard,
                    ItemStack.with(QuintessenceItems.titanium, Balance.TECH_COST_T4_BAY, QuintessenceItems.aluminium, Balance.TECH_COST_T4_ADVANCED),
                    () -> {});
            });

        // Risorse T3 Offshore & T4
        nodeProduce(QuintessenceItems.algalBiomass, () -> {});
        nodeProduce(QuintessenceItems.titaniumOre, () -> {
            nodeProduce(QuintessenceItems.titanium, () -> {
                nodeProduce(QuintessenceItems.carbide, () -> {});
            });
        });
        nodeProduce(QuintessenceItems.uraniumOre, () -> {
            nodeProduce(QuintessenceItems.fissileFuelRods, () -> {
                nodeProduce(QuintessenceItems.radioactiveWaste, () -> {
                    nodeProduce(QuintessenceItems.depletedUranium, () -> {});
                });
            });
        });
        nodeProduce(QuintessenceItems.siliconWafer, () -> {});
        nodeProduce(QuintessenceItems.chemicalSlag, () -> {});
        nodeProduce(QuintessenceLiquids.acid, () -> {
            nodeProduce(QuintessenceLiquids.acidWaste, () -> {});
        });
        nodeProduce(QuintessenceLiquids.cryofluid, () -> {
            nodeProduce(QuintessenceLiquids.hotCryofluid, () -> {});
        });
    }

    public static void setupShownPlanets() {
        UnlockableContent[] t4Content = {
            QuintessenceItems.algalBiomass,
            QuintessenceItems.titaniumOre,
            QuintessenceItems.uraniumOre,
            QuintessenceItems.titanium,
            QuintessenceItems.carbide,
            QuintessenceItems.siliconWafer,
            QuintessenceItems.fissileFuelRods,
            QuintessenceItems.radioactiveWaste,
            QuintessenceItems.depletedUranium,
            QuintessenceItems.chemicalSlag,
            QuintessenceLiquids.acid,
            QuintessenceLiquids.acidWaste,
            QuintessenceLiquids.cryofluid,
            QuintessenceLiquids.hotCryofluid,
            QuintessenceUnits.cargoDroneT4,
            QuintessenceUnits.tankerBarge,
            QuintessenceUnits.hazmatUnit,
            QuintessenceUnits.ballisticTankT4,
            QuintessenceTier4Blocks.offshoreBioFarm,
            QuintessenceTier4Blocks.offshoreOilRig,
            QuintessenceTier4Blocks.coastalOilTerminal,
            QuintessenceTier4Blocks.acidSynthesisReactor,
            QuintessenceTier4Blocks.crackingUnit,
            QuintessenceTier4Blocks.bauxiteLeachingVat,
            QuintessenceTier4Blocks.slagNeutralizer,
            QuintessenceTier4Blocks.slagBioFilter,
            QuintessenceTier4Blocks.bioFilterCell,
            QuintessenceTier4Blocks.titaniumPurifier,
            QuintessenceTier4Blocks.carbideSinteringFurnace,
            QuintessenceTier4Blocks.cryoMixer,
            QuintessenceTier4Blocks.cryoChiller,
            QuintessenceTier4Blocks.impactDrill,
            QuintessenceTier4Blocks.blastDrill,
            QuintessenceTier4Blocks.uraniumCentrifuge,
            QuintessenceTier4Blocks.fissionPlant,
            QuintessenceTier4Blocks.wasteCoolingPool,
            QuintessenceTier4Blocks.wasteReprocessor,
            QuintessenceTier4Blocks.hazmatUnitBay,
            QuintessenceTier4Blocks.heavyMechFrame,
            QuintessenceTier4Blocks.vectoredPropulsionModule,
            QuintessenceTier4Blocks.avionicsGuidanceModule,
            QuintessenceTier4Blocks.kineticTurretModule,
            QuintessenceTier4Blocks.saturationLauncherModule,
            QuintessenceTier4Blocks.heavyPayloadConveyor,
            QuintessenceTier4Blocks.heavyPayloadRouter,
            QuintessenceTier4Blocks.moduleSilo,
            QuintessenceTier4Blocks.mechanicalWorkshop,
            QuintessenceTier4Blocks.cleanRoom,
            QuintessenceTier4Blocks.ordnanceYard,
            QuintessenceTier4Blocks.unitAssemblerT4,
            QuintessenceTier4Blocks.cargoDroneFactory,
            QuintessenceTier4Blocks.cargoDroneHangar,
            QuintessenceTier4Blocks.cargoDroneDock,
            QuintessenceTier4Blocks.cargoLoadStation,
            QuintessenceTier4Blocks.cargoUnloadStation
        };

        for (UnlockableContent c : t4Content) {
            if (c != null && c.shownPlanets != null) {
                c.shownPlanets.add(QuintessencePlanets.athanor);
            }
        }
    }
}
