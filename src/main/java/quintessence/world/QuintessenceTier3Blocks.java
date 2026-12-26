package quintessence.world;

import mindustry.content.Items;
import mindustry.type.Category;
import mindustry.type.ItemStack;
import mindustry.type.LiquidStack;
import mindustry.world.Block;
import mindustry.world.blocks.production.BeamDrill;
import mindustry.world.blocks.production.Fracker;
import mindustry.world.blocks.production.GenericCrafter;
import mindustry.world.blocks.production.Pump;
import mindustry.world.consumers.ConsumeLiquidFilter;
import mindustry.world.meta.Attribute;
import quintessence.Balance;
import quintessence.QuintessenceItems;
import quintessence.QuintessenceLiquids;
import quintessence.world.blocks.liquid.FlareVentBlock;
import quintessence.world.blocks.liquid.PressureBoosterBlock;
import quintessence.world.blocks.liquid.PressurizedConduit;
import quintessence.world.blocks.liquid.VentedLiquidTank;
import quintessence.world.blocks.power.GasTurbineGenerator;
import quintessence.world.blocks.power.HydrocarbonGenerator;
import quintessence.world.blocks.power.SodiumBattery;
import quintessence.world.blocks.production.BioReactorCellBlock;
import quintessence.world.blocks.production.FluidScaledPurityDrill;
import quintessence.world.blocks.production.FractionalDistillationTower;
import quintessence.world.production.BioReactorModel.BioSpecialization;

/**
 * Registrazione dei 20 blocchi operativi T2/T3 della Milestone M3 su Athanor.
 * Separata da {@link QuintessenceBlocks} per mantenere entrambi i file compatti.
 */
public final class QuintessenceTier3Blocks {
    private QuintessenceTier3Blocks() {
    }

    // Estrazione e Pompe T3
    public static Block pneumaticDrill;
    public static Block largePlasmaBore;
    public static Block rotaryPump;
    public static Block oilExtractor;

    // Metallurgia e Accumulo T3
    public static Block hardenedSteelFurnace;
    public static Block bauxiteElectrolyzer;
    public static Block leadBattery;

    // Petrolio, Energia e Pressione T3
    public static Block distillationTower;
    public static Block gasTurbine;
    public static Block naphthaGenerator;
    public static Block pressurizedConduit;
    public static Block hydraulicBoosterPump;
    public static Block gasCompressor;
    public static Block flareVent;
    public static Block ventedLiquidTank;

    // Elettrolisi e Cloro-Soda T3
    public static Block electrolyzerCell;
    public static Block chlorAlkaliCell;

    // Biomeccanica T2/T3
    public static Block nutrientMixer;
    public static Block bioplasticCell;
    public static Block biogasCell;

    public static void load() {
        loadExtraction();
        loadMetallurgyAndStorage();
        loadPetroleumAndPressure();
        loadElectrochemistry();
        loadBioReactor();
    }

    private static void loadExtraction() {
        pneumaticDrill = new FluidScaledPurityDrill("pneumatic-drill") {{
            requirements(Category.production, ItemStack.with(
                QuintessenceItems.steel, 20, Items.copper, 15, Items.metaglass, 10));
            size = 2;
            tier = 3;
            drillTime = Balance.PNEUMATIC_DRILL_TIME;
            health = Balance.PNEUMATIC_DRILL_HEALTH;
            liquidCapacity = 30.0f;
            consumePower(Balance.kWToPower(Balance.PNEUMATIC_DRILL_POWER_KW));
            consume(new ConsumeLiquidFilter(
                l -> l == QuintessenceLiquids.brine || l == QuintessenceLiquids.purifiedWater,
                Balance.PNEUMATIC_DRILL_WATER_USAGE
            ));
        }};

        largePlasmaBore = new BeamDrill("large-plasma-bore") {{
            requirements(Category.production, ItemStack.with(
                QuintessenceItems.hardenedSteel, 30, QuintessenceItems.aluminium, 25, Items.silicon, 30));
            size = 2;
            tier = 3;
            range = Balance.LARGE_PLASMA_BORE_RANGE;
            drillTime = Balance.LARGE_PLASMA_BORE_TIME;
            health = Balance.LARGE_PLASMA_BORE_HEALTH;
            hasLiquids = true;
            liquidCapacity = 30.0f;
            consumePower(Balance.kWToPower(Balance.LARGE_PLASMA_BORE_POWER_KW));
            consume(new ConsumeLiquidFilter(
                l -> l == QuintessenceLiquids.purifiedWater || l == QuintessenceLiquids.hydrogen,
                Balance.LARGE_PLASMA_BORE_WATER_USAGE
            ));
        }};

        rotaryPump = new Pump("rotary-pump") {{
            requirements(Category.liquid, ItemStack.with(
                QuintessenceItems.steel, 25, Items.metaglass, 20, Items.copper, 20));
            size = 2;
            pumpAmount = Balance.ROTARY_PUMP_AMOUNT;
            health = Balance.ROTARY_PUMP_HEALTH;
            liquidCapacity = 40.0f;
            hasPower = true;
            consumePower(Balance.kWToPower(Balance.ROTARY_PUMP_POWER_KW));
        }};

        oilExtractor = new Fracker("oil-extractor") {{
            requirements(Category.production, ItemStack.with(
                QuintessenceItems.hardenedSteel, 40, QuintessenceItems.steel, 40, Items.silicon, 30, Items.metaglass, 30));
            size = 3;
            health = Balance.OIL_EXTRACTOR_HEALTH;
            result = QuintessenceLiquids.crudeOil;
            pumpAmount = Balance.OIL_EXTRACTOR_AMOUNT;
            attribute = Attribute.oil;
            baseEfficiency = 0.0f;
            liquidCapacity = 60.0f;
            hasItems = false;
            consumePower(Balance.kWToPower(Balance.OIL_EXTRACTOR_POWER_KW));
            consumeLiquid(QuintessenceLiquids.steam, Balance.OIL_EXTRACTOR_STEAM_USAGE);
        }};
    }

    private static void loadMetallurgyAndStorage() {
        hardenedSteelFurnace = new GenericCrafter("hardened-steel-furnace") {{
            requirements(Category.crafting, ItemStack.with(
                QuintessenceItems.steel, 60, Items.graphite, 40, Items.silicon, 35, Items.copper, 40));
            size = 3;
            health = Balance.HARDENED_STEEL_FURNACE_HEALTH;
            hasPower = true;
            hasItems = true;
            itemCapacity = 30;
            craftTime = Balance.HARDENED_STEEL_FURNACE_CRAFT_TIME;
            consumePower(Balance.kWToPower(Balance.HARDENED_STEEL_FURNACE_POWER_KW));
            consumeItems(new ItemStack(QuintessenceItems.steel, 2), new ItemStack(Items.graphite, 1));
            outputItem = new ItemStack(QuintessenceItems.hardenedSteel, 1);
        }};

        bauxiteElectrolyzer = new GenericCrafter("bauxite-electrolyzer") {{
            requirements(Category.crafting, ItemStack.with(
                QuintessenceItems.hardenedSteel, 50, Items.copper, 60, Items.silicon, 45, Items.graphite, 35));
            size = 3;
            health = Balance.BAUXITE_ELECTROLYZER_HEALTH;
            hasPower = true;
            hasItems = true;
            itemCapacity = 30;
            craftTime = Balance.BAUXITE_ELECTROLYZER_CRAFT_TIME;
            consumePower(Balance.kWToPower(Balance.BAUXITE_ELECTROLYZER_POWER_KW));
            consumeItem(QuintessenceItems.bauxite, 1);
            outputItem = new ItemStack(QuintessenceItems.aluminium, 1);
        }};

        leadBattery = new SodiumBattery("lead-battery") {{
            requirements(Category.power, ItemStack.with(
                Items.lead, 50, QuintessenceItems.steel, 35, QuintessenceItems.mineralSalt, 30, Items.copper, 25));
            size = 2;
            health = Balance.LEAD_BATTERY_HEALTH;
            baseExplosiveness = 2.0f;
            consumePowerBuffered(Balance.LEAD_BATTERY_CAPACITY);
        }};
    }

    private static void loadPetroleumAndPressure() {
        distillationTower = new FractionalDistillationTower("distillation-tower") {{
            requirements(Category.crafting, ItemStack.with(
                QuintessenceItems.hardenedSteel, 50, QuintessenceItems.steel, 60, Items.metaglass, 45, Items.copper, 40));
            size = 3;
            health = Balance.DISTILLATION_TOWER_HEALTH;
            hasPower = true;
            hasLiquids = true;
            liquidCapacity = 60.0f;
            craftTime = Balance.DISTILLATION_TOWER_CRAFT_TIME;
            consumePower(Balance.kWToPower(Balance.DISTILLATION_TOWER_POWER_KW));
            consumeLiquid(QuintessenceLiquids.crudeOil, Balance.DISTILLATION_CRUDE_USAGE);
            outputLiquids = FractionalDistillationTower.nominalOutputs();
        }};

        gasTurbine = new GasTurbineGenerator("gas-turbine") {{
            requirements(Category.power, ItemStack.with(
                QuintessenceItems.aluminium, 45, QuintessenceItems.hardenedSteel, 40, Items.silicon, 35, Items.copper, 40));
            size = 2;
            health = Balance.GAS_TURBINE_HEALTH;
            powerProduction = Balance.kWToPower(Balance.GAS_TURBINE_KW);
            hasItems = false;
            hasLiquids = true;
            liquidCapacity = 40.0f;
            consumeLiquid(QuintessenceLiquids.lpg, Balance.GAS_TURBINE_LPG_USAGE);
            consumeLiquid(QuintessenceLiquids.ozone, Balance.GAS_TURBINE_OZONE_USAGE).optional(true, true);
        }};

        naphthaGenerator = new HydrocarbonGenerator("naphtha-generator") {{
            requirements(Category.power, ItemStack.with(
                QuintessenceItems.hardenedSteel, 55, QuintessenceItems.steel, 50, Items.metaglass, 35, Items.copper, 45));
            size = 3;
            health = Balance.NAPHTHA_GENERATOR_HEALTH;
            powerProduction = Balance.kWToPower(Balance.NAPHTHA_GENERATOR_KW);
            hasItems = false;
            hasLiquids = true;
            liquidCapacity = 60.0f;
            consumeLiquid(QuintessenceLiquids.naphtha, Balance.NAPHTHA_GENERATOR_USAGE);
        }};

        pressurizedConduit = new PressurizedConduit("pressurized-conduit") {{
            requirements(Category.liquid, ItemStack.with(
                QuintessenceItems.hardenedSteel, 1, Items.metaglass, 1));
            health = Balance.PRESSURIZED_CONDUIT_HEALTH;
            liquidCapacity = Balance.PRESSURIZED_CONDUIT_CAPACITY;
            liquidPressure = Balance.PRESSURIZED_CONDUIT_PRESSURE;
            maxHops = Balance.PRESSURIZED_CONDUIT_MAX_HOPS;
        }};

        hydraulicBoosterPump = new PressureBoosterBlock("hydraulic-booster-pump") {{
            requirements(Category.liquid, ItemStack.with(
                QuintessenceItems.steel, 20, QuintessenceItems.aluminium, 15, Items.metaglass, 15));
            size = 1;
            health = Balance.HYDRAULIC_BOOSTER_HEALTH;
            gasOnly = false;
            resetHops = Balance.HYDRAULIC_BOOSTER_RESET_HOPS;
            liquidCapacity = 30.0f;
            consumePower(Balance.kWToPower(Balance.HYDRAULIC_BOOSTER_POWER_KW));
        }};

        gasCompressor = new PressureBoosterBlock("gas-compressor") {{
            requirements(Category.liquid, ItemStack.with(
                QuintessenceItems.hardenedSteel, 30, QuintessenceItems.aluminium, 25, Items.silicon, 25, Items.metaglass, 20));
            size = 2;
            health = Balance.GAS_COMPRESSOR_HEALTH;
            gasOnly = true;
            resetHops = Balance.GAS_COMPRESSOR_RESET_HOPS;
            liquidCapacity = 50.0f;
            consumePower(Balance.kWToPower(Balance.GAS_COMPRESSOR_POWER_KW));
        }};

        flareVent = new FlareVentBlock("flare-vent") {{
            requirements(Category.liquid, ItemStack.with(
                QuintessenceItems.steel, 15, QuintessenceItems.iron, 20));
            size = 1;
            health = Balance.FLARE_VENT_HEALTH;
            ventRate = Balance.FLARE_VENT_RATE;
        }};

        ventedLiquidTank = new VentedLiquidTank("vented-liquid-tank") {{
            requirements(Category.liquid, ItemStack.with(
                QuintessenceItems.hardenedSteel, 35, Items.metaglass, 45, QuintessenceItems.steel, 30));
            size = 3;
            health = Balance.VENTED_TANK_HEALTH;
            liquidCapacity = Balance.VENTED_TANK_CAPACITY;
            overflowRatio = Balance.VENTED_TANK_OVERFLOW_RATIO;
            maxVentRate = Balance.VENTED_TANK_VENT_RATE;
        }};
    }

    private static void loadElectrochemistry() {
        electrolyzerCell = new GenericCrafter("electrolyzer-cell") {{
            requirements(Category.crafting, ItemStack.with(
                QuintessenceItems.aluminium, 45, QuintessenceItems.hardenedSteel, 40, Items.silicon, 40, Items.metaglass, 35));
            size = 3;
            health = Balance.ELECTROLYZER_HEALTH;
            rotate = true;
            hasPower = true;
            hasLiquids = true;
            liquidCapacity = 60.0f;
            liquidOutputDirections = new int[]{1, 3};
            craftTime = Balance.ELECTROLYZER_CRAFT_TIME;
            consumePower(Balance.kWToPower(Balance.ELECTROLYZER_POWER_KW));
            consumeLiquid(QuintessenceLiquids.purifiedWater, Balance.ELECTROLYZER_WATER_USAGE);
            outputLiquids = new LiquidStack[]{
                new LiquidStack(QuintessenceLiquids.hydrogen, Balance.ELECTROLYZER_H2_OUTPUT),
                new LiquidStack(QuintessenceLiquids.ozone, Balance.ELECTROLYZER_O3_OUTPUT)
            };
        }};

        chlorAlkaliCell = new GenericCrafter("chlor-alkali-cell") {{
            requirements(Category.crafting, ItemStack.with(
                QuintessenceItems.steel, 50, Items.graphite, 40, Items.lead, 30, Items.metaglass, 30));
            size = 3;
            health = Balance.CHLOR_ALKALI_HEALTH;
            rotate = true;
            hasPower = true;
            hasItems = true;
            hasLiquids = true;
            itemCapacity = 20;
            liquidCapacity = 60.0f;
            liquidOutputDirections = new int[]{1, 3};
            craftTime = Balance.CHLOR_ALKALI_CRAFT_TIME;
            consumePower(Balance.kWToPower(Balance.CHLOR_ALKALI_POWER_KW));
            consumeItem(QuintessenceItems.mineralSalt, 1);
            consumeLiquid(QuintessenceLiquids.purifiedWater, Balance.CHLOR_ALKALI_WATER_USAGE);
            outputLiquids = new LiquidStack[]{
                new LiquidStack(QuintessenceLiquids.chlorine, Balance.CHLOR_ALKALI_CL2_OUTPUT),
                new LiquidStack(QuintessenceLiquids.causticSoda, Balance.CHLOR_ALKALI_NAOH_OUTPUT)
            };
        }};
    }

    private static void loadBioReactor() {
        nutrientMixer = new GenericCrafter("nutrient-mixer") {{
            requirements(Category.crafting, ItemStack.with(
                QuintessenceItems.iron, 45, QuintessenceItems.mineralSalt, 25, Items.copper, 35, Items.metaglass, 20));
            size = 2;
            health = Balance.NUTRIENT_MIXER_HEALTH;
            hasPower = true;
            hasItems = true;
            hasLiquids = true;
            itemCapacity = 20;
            liquidCapacity = 40.0f;
            craftTime = Balance.NUTRIENT_MIXER_CRAFT_TIME;
            consumePower(Balance.kWToPower(Balance.NUTRIENT_MIXER_POWER_KW));
            consumeItems(new ItemStack(Items.coal, 1), new ItemStack(QuintessenceItems.mineralSalt, 1));
            consumeLiquid(QuintessenceLiquids.purifiedWater, Balance.NUTRIENT_MIXER_WATER_USAGE);
            outputLiquid = new LiquidStack(QuintessenceLiquids.bioNutrients, Balance.NUTRIENT_MIXER_OUTPUT);
        }};

        bioplasticCell = new BioReactorCellBlock("bioplastic-cell") {{
            requirements(Category.crafting, ItemStack.with(
                QuintessenceItems.hardenedSteel, 30, Items.metaglass, 35, QuintessenceItems.steel, 30, Items.silicon, 20));
            size = 2;
            health = Balance.BIOPLASTIC_CELL_HEALTH;
            specialization = BioSpecialization.BIOPLASTIC;
            basePowerKw = Balance.BIOPLASTIC_CELL_POWER_KW;
            nutrientUsage = Balance.BIOPLASTIC_CELL_NUTRIENTS_USAGE;
            hasItems = true;
            itemCapacity = 20;
            liquidCapacity = 40.0f;
            craftTime = Balance.BIOPLASTIC_CELL_CRAFT_TIME;
            consumeLiquid(QuintessenceLiquids.naphtha, Balance.BIOPLASTIC_CELL_NAPHTHA_USAGE);
            outputItem = new ItemStack(QuintessenceItems.bioplastic, 1);
        }};

        biogasCell = new BioReactorCellBlock("biogas-cell") {{
            requirements(Category.crafting, ItemStack.with(
                QuintessenceItems.hardenedSteel, 30, Items.metaglass, 30, QuintessenceItems.steel, 30, Items.copper, 25));
            size = 2;
            health = Balance.BIOGAS_CELL_HEALTH;
            specialization = BioSpecialization.BIOGAS;
            basePowerKw = Balance.BIOGAS_CELL_POWER_KW;
            nutrientUsage = Balance.BIOGAS_CELL_NUTRIENTS_USAGE;
            rotate = true;
            liquidCapacity = 40.0f;
            liquidOutputDirections = new int[]{1, 3};
            craftTime = Balance.BIOGAS_CELL_CRAFT_TIME;
            consumeLiquid(QuintessenceLiquids.bitumen, Balance.BIOGAS_CELL_BITUMEN_USAGE);
            outputLiquids = new LiquidStack[]{
                new LiquidStack(QuintessenceLiquids.lpg, Balance.BIOGAS_CELL_LPG_OUTPUT),
                new LiquidStack(QuintessenceLiquids.brine, Balance.BIOGAS_CELL_BRINE_OUTPUT)
            };
        }};
    }
}
