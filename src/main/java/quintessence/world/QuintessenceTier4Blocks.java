package quintessence.world;

import mindustry.content.Items;
import mindustry.type.Category;
import mindustry.type.ItemStack;
import mindustry.type.LiquidStack;
import mindustry.world.Block;
import mindustry.world.blocks.production.Drill;
import mindustry.world.blocks.production.GenericCrafter;
import quintessence.Balance;
import quintessence.QuintessenceItems;
import quintessence.QuintessenceLiquids;
import quintessence.QuintessenceUnits;
import quintessence.world.blocks.logistics.CargoDroneDockBlock;
import quintessence.world.blocks.logistics.CargoDroneHangarBlock;
import quintessence.world.blocks.logistics.CargoStationBlock;
import quintessence.world.blocks.nuclear.HazmatUnitBayBlock;
import quintessence.world.blocks.nuclear.WasteCoolingPoolBlock;
import quintessence.world.blocks.payload.HeavyPayloadConveyor;
import quintessence.world.blocks.payload.HeavyPayloadRouter;
import quintessence.world.blocks.payload.MacromoduleBlock;
import quintessence.world.blocks.payload.ModuleSiloBlock;
import quintessence.world.blocks.power.FissionPlantBlock;
import quintessence.world.blocks.production.BioReactorCellBlock;
import quintessence.world.blocks.production.CoastalOilTerminalBlock;
import quintessence.world.blocks.production.FabricationBayBlock;
import quintessence.world.blocks.production.OffshoreBioFarmBlock;
import quintessence.world.blocks.production.OffshoreOilRigBlock;
import quintessence.world.blocks.production.TwoFactorAssemblerBlock;
import quintessence.world.production.BioReactorModel.BioSpecialization;
import quintessence.world.production.FabricationBayModel.BayType;

/**
 * Registrazione dei blocchi operativi T3 Offshore e Tier 4 (Milestone M4) su Athanor.
 * Separata da {@link QuintessenceBlocks} e {@link QuintessenceTier3Blocks} per chiarezza modulare.
 */
public final class QuintessenceTier4Blocks {
    private QuintessenceTier4Blocks() {
    }

    // Offshore T3 (Decisione 0007, §6.3, §8)
    public static Block offshoreBioFarm;
    public static Block offshoreOilRig;
    public static Block coastalOilTerminal;

    // Chimica, Metallurgia, Criogenia e Bio-Filtro T4
    public static Block acidSynthesisReactor;
    public static Block crackingUnit;
    public static Block bauxiteLeachingVat;
    public static Block slagNeutralizer;
    public static Block slagBioFilter;
    public static Block bioFilterCell;
    public static Block titaniumPurifier;
    public static Block carbideSinteringFurnace;
    public static Block cryoMixer;
    public static Block cryoChiller;

    // Trivelle Pesanti T4 (§9.2.E)
    public static Block impactDrill;
    public static Block blastDrill;

    // Nucleare & Hazmat T4
    public static Block uraniumCentrifuge;
    public static Block fissionPlant;
    public static Block wasteCoolingPool;
    public static Block wasteReprocessor;
    public static Block hazmatUnitBay;

    // Macromoduli 2x2 Non-Piazzabili (§4.3)
    public static Block heavyMechFrame;
    public static Block vectoredPropulsionModule;
    public static Block avionicsGuidanceModule;
    public static Block kineticTurretModule;
    public static Block saturationLauncherModule;

    // Logistica Pesante 2x2, Baie 4x4 e Assemblatori
    public static Block heavyPayloadConveyor;
    public static Block heavyPayloadRouter;
    public static Block moduleSilo;
    public static Block mechanicalWorkshop;
    public static Block cleanRoom;
    public static Block ordnanceYard;
    public static Block unitAssemblerT4;
    public static Block cargoDroneFactory;

    // Rete Droni Cargo T4 (§4.4)
    public static Block cargoDroneHangar;
    public static Block cargoDroneDock;
    public static Block cargoLoadStation;
    public static Block cargoUnloadStation;

    public static void load() {
        loadMacromodules();
        loadOffshore();
        loadChemistryAndCryo();
        loadDrills();
        loadNuclear();
        loadPayloadAndBays();
        loadCargoDrones();
    }

    private static void loadMacromodules() {
        heavyMechFrame = new MacromoduleBlock("heavy-mech-frame");
        vectoredPropulsionModule = new MacromoduleBlock("vectored-propulsion-module");
        avionicsGuidanceModule = new MacromoduleBlock("avionics-guidance-module");
        kineticTurretModule = new MacromoduleBlock("kinetic-turret-module");
        saturationLauncherModule = new MacromoduleBlock("saturation-launcher-module");
    }

    private static void loadOffshore() {
        offshoreBioFarm = new OffshoreBioFarmBlock("offshore-bio-farm") {{
            requirements(Category.crafting, ItemStack.with(
                QuintessenceItems.steel, 40, QuintessenceItems.bioplastic, 25, Items.metaglass, 30, Items.copper, 30));
            health = Balance.OFFSHORE_BIO_HEALTH;
            consumePower(Balance.kWToPower(Balance.OFFSHORE_BIO_POWER_KW));
        }};

        offshoreOilRig = new OffshoreOilRigBlock("offshore-oil-rig") {{
            requirements(Category.liquid, ItemStack.with(
                QuintessenceItems.hardenedSteel, 80, QuintessenceItems.aluminium, 60, Items.metaglass, 50, Items.silicon, 40));
            health = Balance.OFFSHORE_OIL_RIG_HEALTH;
            consumePower(Balance.kWToPower(Balance.OFFSHORE_OIL_RIG_POWER_KW));
        }};

        coastalOilTerminal = new CoastalOilTerminalBlock("coastal-oil-terminal") {{
            requirements(Category.liquid, ItemStack.with(
                QuintessenceItems.hardenedSteel, 60, QuintessenceItems.steel, 60, Items.metaglass, 40, Items.copper, 40));
            health = Balance.COASTAL_TERMINAL_HEALTH;
            consumePower(Balance.kWToPower(Balance.COASTAL_TERMINAL_POWER_KW));
        }};
    }

    private static void loadChemistryAndCryo() {
        acidSynthesisReactor = new GenericCrafter("acid-synthesis-reactor") {{
            requirements(Category.crafting, ItemStack.with(
                QuintessenceItems.hardenedSteel, 55, QuintessenceItems.aluminium, 45, Items.metaglass, 40, Items.lead, 35));
            size = 3;
            health = Balance.ACID_SYNTHESIS_HEALTH;
            hasPower = true;
            hasLiquids = true;
            liquidCapacity = 60.0f;
            craftTime = Balance.ACID_SYNTHESIS_CRAFT_TIME;
            consumePower(Balance.kWToPower(Balance.ACID_SYNTHESIS_POWER_KW));
            consumeLiquids(
                new LiquidStack(QuintessenceLiquids.chlorine, Balance.ACID_SYNTHESIS_CL2_USAGE),
                new LiquidStack(QuintessenceLiquids.hydrogen, Balance.ACID_SYNTHESIS_H2_USAGE)
            );
            outputLiquid = new LiquidStack(QuintessenceLiquids.acid, Balance.ACID_SYNTHESIS_OUTPUT);
        }};

        crackingUnit = new GenericCrafter("cracking-unit") {{
            requirements(Category.crafting, ItemStack.with(
                QuintessenceItems.titanium, 45, QuintessenceItems.hardenedSteel, 60, Items.metaglass, 45, Items.silicon, 40));
            size = 3;
            health = Balance.CRACKING_UNIT_HEALTH;
            rotate = true;
            hasPower = true;
            hasLiquids = true;
            liquidCapacity = 60.0f;
            liquidOutputDirections = new int[]{1, 3};
            craftTime = Balance.CRACKING_UNIT_CRAFT_TIME;
            consumePower(Balance.kWToPower(Balance.CRACKING_UNIT_POWER_KW));
            consumeLiquid(QuintessenceLiquids.bitumen, Balance.CRACKING_BITUMEN_USAGE);
            outputLiquids = new LiquidStack[]{
                new LiquidStack(QuintessenceLiquids.naphtha, Balance.CRACKING_NAPHTHA_OUTPUT),
                new LiquidStack(QuintessenceLiquids.lpg, Balance.CRACKING_LPG_OUTPUT)
            };
        }};

        bauxiteLeachingVat = new GenericCrafter("bauxite-leaching-vat") {{
            requirements(Category.crafting, ItemStack.with(
                QuintessenceItems.titanium, 40, QuintessenceItems.hardenedSteel, 55, Items.metaglass, 45, Items.lead, 30));
            size = 3;
            health = Balance.BAUXITE_LEACH_HEALTH;
            hasPower = true;
            hasItems = true;
            hasLiquids = true;
            itemCapacity = 30;
            liquidCapacity = 60.0f;
            craftTime = Balance.BAUXITE_LEACH_CRAFT_TIME;
            consumePower(Balance.kWToPower(Balance.BAUXITE_LEACH_POWER_KW));
            consumeItem(QuintessenceItems.bauxite, Balance.BAUXITE_LEACH_INPUT_AMOUNT);
            consumeLiquid(QuintessenceLiquids.acid, Balance.BAUXITE_LEACH_ACID_USAGE);
            outputItems = ItemStack.with(
                QuintessenceItems.aluminium, Balance.BAUXITE_LEACH_OUTPUT_ALUMINIUM,
                QuintessenceItems.chemicalSlag, 1
            );
            outputLiquid = new LiquidStack(QuintessenceLiquids.acidWaste, Balance.BAUXITE_LEACH_ACID_WASTE_OUTPUT);
        }};

        slagNeutralizer = new GenericCrafter("slag-neutralizer") {{
            requirements(Category.crafting, ItemStack.with(
                QuintessenceItems.hardenedSteel, 40, Items.lead, 35, Items.metaglass, 35));
            size = 3;
            health = Balance.SLAG_NEUTRALIZER_HEALTH;
            hasPower = true;
            hasItems = true;
            hasLiquids = true;
            itemCapacity = 20;
            liquidCapacity = 50.0f;
            craftTime = Balance.SLAG_NEUTRALIZER_CRAFT_TIME;
            consumePower(Balance.kWToPower(Balance.SLAG_NEUTRALIZER_POWER_KW));
            consumeItem(QuintessenceItems.chemicalSlag, 1);
            consumeLiquid(QuintessenceLiquids.causticSoda, Balance.SLAG_NEUTRALIZER_SODA_USAGE);
        }};

        slagBioFilter = new GenericCrafter("slag-bio-filter") {{
            requirements(Category.crafting, ItemStack.with(
                QuintessenceItems.hardenedSteel, 35, QuintessenceItems.bioplastic, 35, Items.metaglass, 35));
            size = 3;
            health = Balance.SLAG_BIO_FILTER_HEALTH;
            hasPower = true;
            hasItems = true;
            itemCapacity = 20;
            craftTime = Balance.SLAG_BIO_FILTER_CRAFT_TIME;
            consumePower(Balance.kWToPower(Balance.SLAG_BIO_FILTER_POWER_KW));
            consumeItem(QuintessenceItems.chemicalSlag, 1);
        }};

        bioFilterCell = new BioReactorCellBlock("bio-filter-cell") {{
            requirements(Category.crafting, ItemStack.with(
                QuintessenceItems.titanium, 25, QuintessenceItems.bioplastic, 35, Items.metaglass, 35, QuintessenceItems.steel, 30));
            size = 2;
            health = Balance.BIO_FILTER_CELL_HEALTH;
            specialization = BioSpecialization.BIOFILTER;
            basePowerKw = Balance.BIO_FILTER_CELL_POWER_KW;
            nutrientUsage = Balance.BIO_FILTER_CELL_NUTRIENTS_USAGE;
            liquidCapacity = 50.0f;
            craftTime = Balance.BIO_FILTER_CELL_CRAFT_TIME;
            consumeLiquid(QuintessenceLiquids.acidWaste, Balance.BIO_FILTER_CELL_WASTE_USAGE);
            outputLiquid = new LiquidStack(QuintessenceLiquids.purifiedWater, Balance.BIO_FILTER_CELL_WATER_OUTPUT);
        }};

        titaniumPurifier = new GenericCrafter("titanium-purifier") {{
            requirements(Category.crafting, ItemStack.with(
                QuintessenceItems.hardenedSteel, 70, QuintessenceItems.aluminium, 50, Items.lead, 40, Items.metaglass, 45));
            size = 3;
            health = Balance.TITANIUM_PURIFIER_HEALTH;
            hasPower = true;
            hasItems = true;
            hasLiquids = true;
            itemCapacity = 30;
            liquidCapacity = 60.0f;
            craftTime = Balance.TITANIUM_PURIFIER_CRAFT_TIME;
            consumePower(Balance.kWToPower(Balance.TITANIUM_PURIFIER_POWER_KW));
            consumeItem(QuintessenceItems.titaniumOre, 1);
            consumeLiquids(
                new LiquidStack(QuintessenceLiquids.acid, Balance.TITANIUM_PURIFIER_ACID_USAGE),
                new LiquidStack(QuintessenceLiquids.hydrogen, Balance.TITANIUM_PURIFIER_H2_USAGE)
            );
            outputItem = new ItemStack(QuintessenceItems.titanium, 1);
            outputLiquid = new LiquidStack(QuintessenceLiquids.acidWaste, Balance.TITANIUM_PURIFIER_WASTE_OUTPUT);
        }};

        carbideSinteringFurnace = new GenericCrafter("carbide-sintering-furnace") {{
            requirements(Category.crafting, ItemStack.with(
                QuintessenceItems.titanium, 60, QuintessenceItems.hardenedSteel, 60, Items.graphite, 50, Items.silicon, 45));
            size = 3;
            health = Balance.CARBIDE_SINTERING_HEALTH;
            hasPower = true;
            hasItems = true;
            itemCapacity = 30;
            craftTime = Balance.CARBIDE_SINTERING_CRAFT_TIME;
            consumePower(Balance.kWToPower(Balance.CARBIDE_SINTERING_POWER_KW));
            consumeItems(new ItemStack(QuintessenceItems.titanium, 2), new ItemStack(Items.graphite, 1));
            outputItem = new ItemStack(QuintessenceItems.carbide, 1);
        }};

        cryoMixer = new GenericCrafter("cryo-mixer") {{
            requirements(Category.crafting, ItemStack.with(
                QuintessenceItems.titanium, 35, Items.metaglass, 40, QuintessenceItems.steel, 35, Items.silicon, 30));
            size = 2;
            health = Balance.CRYO_MIXER_HEALTH;
            hasPower = true;
            hasItems = true;
            hasLiquids = true;
            itemCapacity = 20;
            liquidCapacity = 60.0f;
            craftTime = Balance.CRYO_MIXER_CRAFT_TIME;
            consumePower(Balance.kWToPower(Balance.CRYO_MIXER_POWER_KW));
            consumeItem(QuintessenceItems.titanium, 1);
            consumeLiquid(QuintessenceLiquids.purifiedWater, Balance.CRYO_MIXER_WATER_USAGE);
            outputLiquid = new LiquidStack(QuintessenceLiquids.cryofluid, Balance.CRYO_MIXER_OUTPUT);
        }};

        cryoChiller = new GenericCrafter("cryo-chiller") {{
            requirements(Category.crafting, ItemStack.with(
                QuintessenceItems.titanium, 40, QuintessenceItems.aluminium, 45, Items.metaglass, 35, Items.silicon, 30));
            size = 2;
            health = Balance.CRYO_CHILLER_HEALTH;
            hasPower = true;
            hasLiquids = true;
            liquidCapacity = 60.0f;
            craftTime = Balance.CRYO_CHILLER_CRAFT_TIME;
            consumePower(Balance.kWToPower(Balance.CRYO_CHILLER_POWER_KW));
            consumeLiquid(QuintessenceLiquids.hotCryofluid, Balance.CRYO_CHILLER_HOT_USAGE);
            outputLiquid = new LiquidStack(QuintessenceLiquids.cryofluid, Balance.CRYO_CHILLER_COLD_OUTPUT);
        }};
    }

    private static void loadDrills() {
        impactDrill = new Drill("impact-drill") {{
            requirements(Category.production, ItemStack.with(
                QuintessenceItems.hardenedSteel, 45, QuintessenceItems.titanium, 35, Items.silicon, 35, Items.metaglass, 25));
            size = 3;
            tier = 4;
            drillTime = Balance.IMPACT_DRILL_TIME;
            health = Balance.IMPACT_DRILL_HEALTH;
            hasLiquids = true;
            liquidCapacity = 40.0f;
            consumePower(Balance.kWToPower(Balance.IMPACT_DRILL_POWER_KW));
            consumeLiquid(QuintessenceLiquids.purifiedWater, Balance.IMPACT_DRILL_WATER_USAGE);
        }};

        blastDrill = new Drill("blast-drill") {{
            requirements(Category.production, ItemStack.with(
                QuintessenceItems.carbide, 45, QuintessenceItems.titanium, 60, Items.lead, 50, Items.silicon, 45));
            size = 4;
            tier = 5;
            drillTime = Balance.BLAST_DRILL_TIME;
            health = Balance.BLAST_DRILL_HEALTH;
            hasLiquids = true;
            liquidCapacity = 60.0f;
            consumePower(Balance.kWToPower(Balance.BLAST_DRILL_POWER_KW));
            consumeLiquid(QuintessenceLiquids.cryofluid, Balance.BLAST_DRILL_CRYO_USAGE);
        }};
    }

    private static void loadNuclear() {
        uraniumCentrifuge = new GenericCrafter("uranium-centrifuge") {{
            requirements(Category.crafting, ItemStack.with(
                QuintessenceItems.titanium, 65, Items.lead, 80, QuintessenceItems.hardenedSteel, 70, Items.silicon, 55));
            size = 3;
            health = Balance.URANIUM_CENTRIFUGE_HEALTH;
            hasPower = true;
            hasItems = true;
            hasLiquids = true;
            itemCapacity = 25;
            liquidCapacity = 60.0f;
            craftTime = Balance.URANIUM_CENTRIFUGE_CRAFT_TIME;
            consumePower(Balance.kWToPower(Balance.URANIUM_CENTRIFUGE_POWER_KW));
            consumeItem(QuintessenceItems.uraniumOre, 2);
            consumeLiquid(QuintessenceLiquids.acid, Balance.URANIUM_CENTRIFUGE_ACID_USAGE);
            outputItem = new ItemStack(QuintessenceItems.fissileFuelRods, 1);
        }};

        fissionPlant = new FissionPlantBlock("fission-plant") {{
            requirements(Category.power, ItemStack.with(
                QuintessenceItems.titanium, 120, Items.lead, 150, QuintessenceItems.carbide, 60, Items.metaglass, 80, Items.silicon, 80));
            health = Balance.FISSION_PLANT_HEALTH;
            powerProduction = Balance.kWToPower(Balance.FISSION_PLANT_KW);
        }};

        wasteCoolingPool = new WasteCoolingPoolBlock("waste-cooling-pool") {{
            requirements(Category.effect, ItemStack.with(
                QuintessenceItems.titanium, 60, Items.lead, 100, Items.metaglass, 70, QuintessenceItems.hardenedSteel, 60));
            health = Balance.WASTE_POOL_HEALTH;
            craftTime = Balance.WASTE_POOL_CRAFT_TIME;
            consumePower(Balance.kWToPower(Balance.WASTE_POOL_POWER_KW));
            consumeItem(QuintessenceItems.radioactiveWaste, 1);
            consumeLiquid(QuintessenceLiquids.purifiedWater, Balance.WASTE_POOL_WATER_USAGE);
        }};

        wasteReprocessor = new GenericCrafter("waste-reprocessor") {{
            requirements(Category.crafting, ItemStack.with(
                QuintessenceItems.titanium, 70, Items.lead, 90, QuintessenceItems.carbide, 45, Items.silicon, 55));
            size = 3;
            health = Balance.WASTE_REPROCESSOR_HEALTH;
            hasPower = true;
            hasItems = true;
            hasLiquids = true;
            itemCapacity = 30;
            liquidCapacity = 60.0f;
            craftTime = Balance.WASTE_REPROCESSOR_CRAFT_TIME;
            consumePower(Balance.kWToPower(Balance.WASTE_REPROCESSOR_POWER_KW));
            consumeItem(QuintessenceItems.radioactiveWaste, 2);
            consumeLiquid(QuintessenceLiquids.acid, Balance.WASTE_REPROCESSOR_ACID_USAGE);
            outputItems = ItemStack.with(
                QuintessenceItems.fissileFuelRods, 1,
                QuintessenceItems.depletedUranium, 1
            );
        }};

        hazmatUnitBay = new HazmatUnitBayBlock("hazmat-unit-bay") {{
            requirements(Category.units, ItemStack.with(
                QuintessenceItems.titanium, 40, Items.lead, 50, QuintessenceItems.bioplastic, 35, Items.silicon, 35));
            health = Balance.HAZMAT_BAY_HEALTH;
            consumePower(Balance.kWToPower(Balance.HAZMAT_BAY_POWER_KW));
        }};
    }

    private static void loadPayloadAndBays() {
        heavyPayloadConveyor = new HeavyPayloadConveyor("heavy-payload-conveyor") {{
            requirements(Category.distribution, ItemStack.with(
                QuintessenceItems.hardenedSteel, 8, QuintessenceItems.titanium, 6));
        }};

        heavyPayloadRouter = new HeavyPayloadRouter("heavy-payload-router") {{
            requirements(Category.distribution, ItemStack.with(
                QuintessenceItems.hardenedSteel, 12, QuintessenceItems.titanium, 8, Items.silicon, 6));
        }};

        moduleSilo = new ModuleSiloBlock("module-silo") {{
            requirements(Category.effect, ItemStack.with(
                QuintessenceItems.titanium, 80, QuintessenceItems.hardenedSteel, 100, QuintessenceItems.carbide, 40));
            health = Balance.MODULE_SILO_HEALTH;
        }};

        mechanicalWorkshop = new FabricationBayBlock(
            "mechanical-workshop",
            BayType.MECHANICAL_WORKSHOP,
            Balance.MECH_WORKSHOP_POWER_KW,
            Balance.MECH_WORKSHOP_T5_POWER_KW
        ) {{
            requirements(Category.crafting, ItemStack.with(
                QuintessenceItems.hardenedSteel, 120, QuintessenceItems.titanium, 90, QuintessenceItems.carbide, 45, Items.silicon, 70));
            health = Balance.BAY_T4_HEALTH;
        }};

        cleanRoom = new FabricationBayBlock(
            "clean-room",
            BayType.CLEAN_ROOM,
            Balance.CLEAN_ROOM_POWER_KW,
            Balance.CLEAN_ROOM_T5_POWER_KW
        ) {{
            requirements(Category.crafting, ItemStack.with(
                QuintessenceItems.titanium, 100, QuintessenceItems.bioplastic, 90, Items.metaglass, 100, Items.silicon, 100));
            health = Balance.BAY_T4_HEALTH;
        }};

        ordnanceYard = new FabricationBayBlock(
            "ordnance-yard",
            BayType.ORDNANCE_YARD,
            Balance.ORDNANCE_YARD_POWER_KW,
            Balance.ORDNANCE_YARD_T5_POWER_KW
        ) {{
            requirements(Category.crafting, ItemStack.with(
                QuintessenceItems.hardenedSteel, 120, QuintessenceItems.titanium, 90, QuintessenceItems.aluminium, 80, Items.lead, 80));
            health = Balance.BAY_T4_HEALTH;
        }};

        unitAssemblerT4 = new TwoFactorAssemblerBlock("unit-assembler-t4") {{
            requirements(Category.units, ItemStack.with(
                QuintessenceItems.titanium, 120, QuintessenceItems.carbide, 60, QuintessenceItems.hardenedSteel, 120, Items.silicon, 90));
            health = Balance.BAY_T4_HEALTH;
            factorA = heavyMechFrame;
            factorB = kineticTurretModule;
            outputUnit = QuintessenceUnits.ballisticTankT4;
            consumePower(Balance.kWToPower(Balance.UNIT_ASSEMBLER_T4_POWER_KW));
        }};

        cargoDroneFactory = new TwoFactorAssemblerBlock("cargo-drone-factory") {{
            requirements(Category.units, ItemStack.with(
                QuintessenceItems.titanium, 110, QuintessenceItems.aluminium, 100, QuintessenceItems.bioplastic, 80, Items.silicon, 100));
            health = Balance.BAY_T4_HEALTH;
            factorA = avionicsGuidanceModule;
            factorB = vectoredPropulsionModule;
            deliverToHangar = true;
            consumePower(Balance.kWToPower(Balance.CARGO_DRONE_FACTORY_POWER_KW));
        }};
    }

    private static void loadCargoDrones() {
        cargoDroneHangar = new CargoDroneHangarBlock("cargo-drone-hangar") {{
            requirements(Category.units, ItemStack.with(
                QuintessenceItems.titanium, 90, QuintessenceItems.aluminium, 80, QuintessenceItems.hardenedSteel, 80, Items.silicon, 60));
            health = Balance.CARGO_HANGAR_HEALTH;
            consumePower(Balance.kWToPower(Balance.CARGO_HANGAR_POWER_KW));
        }};

        cargoDroneDock = new CargoDroneDockBlock("cargo-drone-dock") {{
            requirements(Category.distribution, ItemStack.with(
                QuintessenceItems.titanium, 40, QuintessenceItems.aluminium, 35, QuintessenceItems.bioplastic, 30, Items.silicon, 30));
            health = Balance.CARGO_DOCK_HEALTH;
        }};

        cargoLoadStation = new CargoStationBlock("cargo-load-station", true) {{
            requirements(Category.distribution, ItemStack.with(
                QuintessenceItems.titanium, 35, QuintessenceItems.hardenedSteel, 40, Items.silicon, 25));
            health = Balance.CARGO_STATION_HEALTH;
            consumePower(Balance.kWToPower(Balance.CARGO_STATION_POWER_KW));
        }};

        cargoUnloadStation = new CargoStationBlock("cargo-unload-station", false) {{
            requirements(Category.distribution, ItemStack.with(
                QuintessenceItems.titanium, 35, QuintessenceItems.hardenedSteel, 40, Items.silicon, 25));
            health = Balance.CARGO_STATION_HEALTH;
            consumePower(Balance.kWToPower(Balance.CARGO_STATION_POWER_KW));
        }};
    }
}
