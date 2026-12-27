package quintessence.world;

import mindustry.content.Items;
import mindustry.content.UnitTypes;
import mindustry.type.Category;
import mindustry.type.ItemStack;
import mindustry.type.LiquidStack;
import mindustry.world.Block;
import mindustry.world.blocks.distribution.ArmoredConveyor;
import mindustry.world.blocks.distribution.Conveyor;
import mindustry.world.blocks.distribution.Junction;
import mindustry.world.blocks.distribution.Router;
import mindustry.world.blocks.distribution.Sorter;
import mindustry.world.blocks.liquid.ArmoredConduit;
import mindustry.world.blocks.liquid.Conduit;
import mindustry.world.blocks.liquid.LiquidJunction;
import mindustry.world.blocks.liquid.LiquidRouter;
import mindustry.world.blocks.power.PowerNode;
import mindustry.world.blocks.power.SolarGenerator;
import mindustry.world.blocks.production.BeamDrill;
import mindustry.world.blocks.production.GenericCrafter;
import mindustry.world.blocks.production.Pump;
import mindustry.world.blocks.production.Separator;
import mindustry.world.blocks.storage.CoreBlock;
import mindustry.world.consumers.ConsumeItemFilter;
import mindustry.world.consumers.ConsumeLiquidFilter;
import quintessence.Balance;
import quintessence.QuintessenceItems;
import quintessence.QuintessenceLiquids;
import quintessence.world.blocks.power.AthanorBeamNode;
import quintessence.world.blocks.power.DumpLoadBlock;
import quintessence.world.blocks.power.FlexibleThermalGenerator;
import quintessence.world.blocks.power.FlywheelBlock;
import quintessence.world.blocks.power.GridBreakerBlock;
import quintessence.world.blocks.power.HighPressureGenerator;
import quintessence.world.blocks.power.SodiumBattery;
import quintessence.world.blocks.power.SteamCogenerationTurbine;
import quintessence.world.blocks.production.CogenerationCrafter;
import quintessence.world.blocks.production.PurityDrill;
import quintessence.world.blocks.storage.AthanorCoreBlock;

/**
 * Registrazione di tutti i blocchi funzionali e operativi di Tier 1 per Athanor.
 * Riferimento: Piano M1-4, Decisioni 0005, 0006, 0008.
 */
public final class QuintessenceBlocks {
    private QuintessenceBlocks() {
    }

    // Logistica Solidi 1x1
    public static Block ironConveyor;
    public static Block steelConveyor;
    public static Block ironRouter;
    public static Block ironJunction;
    public static Block ironDistributor;
    public static Block ironSorter;

    // Logistica Fluidi
    public static Block ironConduit;
    public static Block steelConduit;
    public static Block ironLiquidRouter;
    public static Block ironLiquidJunction;

    // Energia
    public static Block copperPowerNode;
    public static Block steelBeamNode;
    public static Block steelBeamTower;
    public static Block solarPanelBase;
    public static Block coalGenerator;
    public static Block highPressurePlant;
    public static Block steamCogenerationTurbine;
    public static Block coolingTower;
    public static Block sodiumBattery;
    public static Block flywheel;
    public static Block gridBreaker;
    public static Block dumpLoad;

    // Estrazione Mineraria e Pompe
    public static Block mechanicalDrill;
    public static Block plasmaBore;
    public static Block mechanicalPump;

    // Fabbriche e Trasformazione
    public static Block ironSmelter;
    public static Block copperSmelter;
    public static Block scrapSeparator;
    public static Block desalinator;
    public static Block siliconArcFurnace;
    public static Block steelSmelter;
    public static Block graphitePress;
    public static Block glassKiln;

    // Core Iniziale
    public static Block coreHearth;

    public static void load() {
        // --- LOGISTICA SOLIDI ---
        ironConveyor = new Conveyor("iron-conveyor") {{
            requirements(Category.distribution, ItemStack.with(QuintessenceItems.iron, 1));
            health = 45;
            speed = 0.03f;
            displayedSpeed = 4.2f;
        }};

        steelConveyor = new ArmoredConveyor("steel-conveyor") {{
            requirements(Category.distribution, ItemStack.with(QuintessenceItems.steel, 1, Items.metaglass, 1));
            health = Balance.STEEL_CONVEYOR_HEALTH;
            speed = Balance.STEEL_CONVEYOR_SPEED;
            displayedSpeed = Balance.STEEL_CONVEYOR_DISPLAYED_SPEED;
        }};

        ironRouter = new Router("iron-router") {{
            requirements(Category.distribution, ItemStack.with(QuintessenceItems.iron, 3));
            health = 40;
            buildCostMultiplier = 4.0f;
        }};

        ironJunction = new Junction("iron-junction") {{
            requirements(Category.distribution, ItemStack.with(QuintessenceItems.iron, 2));
            health = 30;
            speed = 26;
            capacity = 6;
        }};

        ironDistributor = new Router("iron-distributor") {{
            requirements(Category.distribution, ItemStack.with(QuintessenceItems.iron, 4, Items.copper, 4));
            size = 2;
            health = 130;
            buildCostMultiplier = 3.0f;
        }};

        ironSorter = new Sorter("iron-sorter") {{
            requirements(Category.distribution, ItemStack.with(QuintessenceItems.iron, 2, Items.copper, 2));
            health = 40;
            buildCostMultiplier = 3.0f;
        }};

        // --- LOGISTICA FLUIDI ---
        ironConduit = new Conduit("iron-conduit") {{
            requirements(Category.liquid, ItemStack.with(QuintessenceItems.iron, 1));
            health = 45;
            liquidCapacity = 10.0f;
        }};

        steelConduit = new ArmoredConduit("steel-conduit") {{
            requirements(Category.liquid, ItemStack.with(QuintessenceItems.steel, 1, Items.metaglass, 1));
            health = Balance.STEEL_CONDUIT_HEALTH;
            liquidCapacity = Balance.STEEL_CONDUIT_CAPACITY;
            liquidPressure = Balance.STEEL_CONDUIT_PRESSURE;
            leaks = false;
        }};

        ironLiquidRouter = new LiquidRouter("iron-liquid-router") {{
            requirements(Category.liquid, ItemStack.with(QuintessenceItems.iron, 4));
            health = 45;
            liquidCapacity = 20.0f;
        }};

        ironLiquidJunction = new LiquidJunction("iron-liquid-junction") {{
            requirements(Category.liquid, ItemStack.with(QuintessenceItems.iron, 4));
            health = 45;
        }};

        // --- ENERGIA ---
        copperPowerNode = new PowerNode("copper-power-node") {{
            requirements(Category.power, ItemStack.with(Items.copper, 1, QuintessenceItems.iron, 2));
            health = 50;
            maxNodes = 10;
            laserRange = 6.0f;
        }};

        solarPanelBase = new SolarGenerator("solar-panel-base") {{
            requirements(Category.power, ItemStack.with(Items.copper, 10, QuintessenceItems.iron, 15));
            size = 1;
            health = 60;
            powerProduction = Balance.kWToPower(Balance.SOLAR_PANEL_KW);
        }};

        coalGenerator = new FlexibleThermalGenerator("coal-generator") {{
            requirements(Category.power, ItemStack.with(Items.copper, 25, QuintessenceItems.iron, 35));
            size = 2;
            health = 280;
            powerProduction = Balance.kWToPower(Balance.COAL_GENERATOR_KW);
            itemDuration = 90.0f;
            hasLiquids = true;
            liquidCapacity = 30.0f;
            consume(new ConsumeItemFilter(i -> i == Items.coal || i == QuintessenceItems.algalBiomass));
            consume(new ConsumeLiquidFilter(
                l -> l == QuintessenceLiquids.brine || l == QuintessenceLiquids.purifiedWater,
                Balance.COAL_GEN_WATER_USAGE
            ));
        }};

        sodiumBattery = new SodiumBattery("sodium-battery") {{
            requirements(Category.power, ItemStack.with(QuintessenceItems.iron, 15, QuintessenceItems.mineralSalt, 15, Items.copper, 10));
            size = 1;
            health = Balance.SODIUM_BATTERY_HEALTH;
            baseExplosiveness = 1.0f;
            consumePowerBuffered(Balance.SODIUM_BATTERY_CAPACITY);
        }};

        flywheel = new FlywheelBlock("flywheel") {{
            requirements(Category.power, ItemStack.with(QuintessenceItems.steel, 20, QuintessenceItems.iron, 25, Items.silicon, 15));
            size = 2;
            health = Balance.FLYWHEEL_HEALTH;
            inertiaSeconds = Balance.FLYWHEEL_INERTIA_SECONDS;
            consumePowerBuffered(Balance.FLYWHEEL_KINETIC_CAPACITY);
        }};

        gridBreaker = new GridBreakerBlock("grid-breaker") {{
            requirements(Category.power, ItemStack.with(QuintessenceItems.steel, 10, Items.copper, 15, Items.silicon, 10));
            size = 1;
            health = Balance.BREAKER_HEALTH;
        }};

        dumpLoad = new DumpLoadBlock("dump-load") {{
            requirements(Category.power, ItemStack.with(QuintessenceItems.steel, 20, Items.graphite, 15, Items.copper, 20));
            size = 2;
            health = Balance.DUMP_LOAD_HEALTH;
            maxDumpKw = Balance.DUMP_LOAD_MAX_KW;
        }};

        highPressurePlant = new HighPressureGenerator("high-pressure-plant") {{
            requirements(Category.power, ItemStack.with(QuintessenceItems.steel, 60, Items.metaglass, 40, Items.silicon, 30, Items.copper, 50));
            size = 3;
            health = Balance.HIGH_PRESSURE_PLANT_HEALTH;
            powerProduction = Balance.kWToPower(Balance.HIGH_PRESSURE_PLANT_KW);
            itemDuration = Balance.HIGH_PRESSURE_PLANT_ITEM_DURATION;
            hasLiquids = true;
            liquidCapacity = 40.0f;
            consumeItem(Items.coal);
            consumeLiquid(QuintessenceLiquids.purifiedWater, Balance.HIGH_PRESSURE_PLANT_WATER_USAGE);
        }};

        steamCogenerationTurbine = new SteamCogenerationTurbine("steam-cogeneration-turbine") {{
            requirements(Category.power, ItemStack.with(QuintessenceItems.steel, 35, Items.copper, 40, Items.metaglass, 20));
            size = 2;
            health = Balance.STEAM_TURBINE_HEALTH;
            powerProduction = Balance.kWToPower(Balance.STEAM_TURBINE_KW);
            hasItems = false;
            hasLiquids = true;
            liquidCapacity = 40.0f;
            consumeLiquid(QuintessenceLiquids.steam, Balance.STEAM_TURBINE_STEAM_USAGE);
            outputLiquid = new LiquidStack(QuintessenceLiquids.exhaustSteam, Balance.STEAM_TURBINE_EXHAUST_OUTPUT);
        }};

        coolingTower = new GenericCrafter("cooling-tower") {{
            requirements(Category.power, ItemStack.with(QuintessenceItems.steel, 25, Items.metaglass, 25, Items.copper, 20));
            size = 2;
            health = Balance.COOLING_TOWER_HEALTH;
            hasPower = true;
            hasLiquids = true;
            liquidCapacity = 40.0f;
            craftTime = Balance.COOLING_TOWER_CRAFT_TIME;
            consumePower(Balance.kWToPower(Balance.COOLING_TOWER_POWER_KW));
            consumeLiquid(QuintessenceLiquids.exhaustSteam, Balance.COOLING_TOWER_EXHAUST_USAGE);
            outputLiquid = new LiquidStack(QuintessenceLiquids.purifiedWater, Balance.COOLING_TOWER_WATER_OUTPUT);
        }};

        steelBeamNode = new AthanorBeamNode("steel-beam-node") {{
            requirements(Category.power, ItemStack.with(QuintessenceItems.steel, 6, Items.copper, 6, Items.silicon, 4));
            size = 1;
            health = Balance.STEEL_BEAM_NODE_HEALTH;
            range = Balance.STEEL_BEAM_NODE_RANGE;
        }};

        steelBeamTower = new AthanorBeamNode("steel-beam-tower") {{
            requirements(Category.power, ItemStack.with(QuintessenceItems.steel, 30, Items.graphite, 20, Items.silicon, 15, Items.copper, 25));
            size = 3;
            health = Balance.STEEL_BEAM_TOWER_HEALTH;
            range = Balance.STEEL_BEAM_TOWER_RANGE;
        }};

        // --- ESTRAZIONE MINERARIA E POMPE ---
        mechanicalDrill = new PurityDrill("mechanical-drill") {{
            requirements(Category.production, ItemStack.with(QuintessenceItems.iron, 12));
            size = 2;
            tier = 2;
            drillTime = 360.0f;
            health = 160;
            consumePower(Balance.kWToPower(Balance.DRILL_POWER_KW));
            consumeLiquid(QuintessenceLiquids.brine, 0.05f).boost();
        }};

        plasmaBore = new BeamDrill("plasma-bore") {{
            requirements(Category.production, ItemStack.with(QuintessenceItems.iron, 20, Items.copper, 15));
            size = 1;
            tier = 2;
            range = 4;
            drillTime = 280.0f;
            health = 120;
            consumePower(Balance.kWToPower(Balance.PLASMA_BORE_POWER_KW));
        }};

        mechanicalPump = new Pump("mechanical-pump") {{
            requirements(Category.production, ItemStack.with(QuintessenceItems.iron, 15, Items.copper, 10));
            size = 1;
            pumpAmount = 0.11f;
            health = 60;
        }};

        // --- FABBRICHE E TRASFORMAZIONE ---
        ironSmelter = new GenericCrafter("iron-smelter") {{
            requirements(Category.crafting, ItemStack.with(QuintessenceItems.iron, 30, Items.copper, 20));
            size = 2;
            health = 240;
            hasItems = true;
            craftTime = Balance.SMELTER_SMOKE_TIME;
            consumeItems(new ItemStack(QuintessenceItems.ironOre, 1), new ItemStack(Items.coal, 1));
            outputItem = new ItemStack(QuintessenceItems.iron, 1);
        }};

        copperSmelter = new GenericCrafter("copper-smelter") {{
            requirements(Category.crafting, ItemStack.with(QuintessenceItems.iron, 25, Items.copper, 15));
            size = 2;
            health = 220;
            hasItems = true;
            craftTime = Balance.SMELTER_SMOKE_TIME;
            consumeItems(new ItemStack(QuintessenceItems.copperOre, 1), new ItemStack(Items.coal, 1));
            outputItem = new ItemStack(Items.copper, 1);
        }};

        scrapSeparator = new Separator("scrap-separator") {{
            requirements(Category.crafting, ItemStack.with(QuintessenceItems.iron, 30, Items.copper, 25));
            size = 2;
            health = 260;
            hasItems = true;
            craftTime = 35.0f;
            consumeItem(Items.scrap, 1);
            consumePower(Balance.kWToPower(Balance.DRILL_POWER_KW));
            results = ItemStack.with(QuintessenceItems.iron, 3, Items.copper, 2, Items.sand, 2);
        }};

        desalinator = new GenericCrafter("desalinator") {{
            requirements(Category.crafting, ItemStack.with(QuintessenceItems.iron, 40, Items.copper, 30));
            size = 2;
            health = 260;
            hasPower = true;
            hasLiquids = true;
            hasItems = true;
            liquidCapacity = 40.0f;
            itemCapacity = 20;
            craftTime = Balance.DESALINATOR_CRAFT_TIME;
            consumePower(Balance.kWToPower(Balance.DESALINATOR_POWER_KW));
            consumeLiquid(QuintessenceLiquids.brine, Balance.DESALINATOR_BRINE_USAGE);
            outputLiquid = new LiquidStack(QuintessenceLiquids.purifiedWater, Balance.DESALINATOR_PURIFIED_WATER_OUTPUT);
            outputItem = new ItemStack(QuintessenceItems.mineralSalt, 1);
        }};

        siliconArcFurnace = new CogenerationCrafter("silicon-arc-furnace") {{
            requirements(Category.crafting, ItemStack.with(QuintessenceItems.iron, 45, Items.copper, 35));
            size = 2;
            health = 280;
            hasPower = true;
            hasItems = true;
            itemCapacity = 30;
            liquidCapacity = 30.0f;
            craftTime = Balance.SILICON_ARC_FURNACE_CRAFT_TIME;
            consumePower(Balance.kWToPower(Balance.SILICON_ARC_FURNACE_POWER_KW));
            consumeItems(new ItemStack(Items.sand, 2), new ItemStack(Items.coal, 1));
            outputItem = new ItemStack(Items.silicon, 1);
            coolingLiquid = QuintessenceLiquids.purifiedWater;
            coolingLiquidUsage = Balance.SILICON_FURNACE_COOLING_WATER;
            cogenerationLiquid = QuintessenceLiquids.steam;
            cogenerationOutput = Balance.SILICON_FURNACE_STEAM_OUTPUT;
        }};

        steelSmelter = new CogenerationCrafter("steel-smelter") {{
            requirements(Category.crafting, ItemStack.with(QuintessenceItems.iron, 50, Items.copper, 30, Items.silicon, 20));
            size = 2;
            health = 300;
            hasPower = true;
            hasItems = true;
            itemCapacity = 30;
            liquidCapacity = 30.0f;
            craftTime = Balance.STEEL_SMELTER_CRAFT_TIME;
            consumePower(Balance.kWToPower(Balance.STEEL_SMELTER_POWER_KW));
            consumeItems(new ItemStack(QuintessenceItems.iron, 2), new ItemStack(Items.coal, 1));
            outputItem = new ItemStack(QuintessenceItems.steel, 1);
            coolingLiquid = QuintessenceLiquids.purifiedWater;
            coolingLiquidUsage = Balance.STEEL_SMELTER_COOLING_WATER;
            cogenerationLiquid = QuintessenceLiquids.steam;
            cogenerationOutput = Balance.STEEL_SMELTER_STEAM_OUTPUT;
        }};

        graphitePress = new GenericCrafter("graphite-press") {{
            requirements(Category.crafting, ItemStack.with(QuintessenceItems.iron, 45, Items.copper, 30));
            size = 2;
            health = 240;
            hasPower = true;
            hasItems = true;
            itemCapacity = 20;
            craftTime = Balance.GRAPHITE_PRESS_CRAFT_TIME;
            consumePower(Balance.kWToPower(Balance.GRAPHITE_PRESS_POWER_KW));
            consumeItem(Items.coal, 2);
            outputItem = new ItemStack(Items.graphite, 1);
        }};

        glassKiln = new GenericCrafter("glass-kiln") {{
            requirements(Category.crafting, ItemStack.with(QuintessenceItems.iron, 40, Items.copper, 30, Items.graphite, 20));
            size = 2;
            health = 260;
            hasPower = true;
            hasItems = true;
            itemCapacity = 20;
            craftTime = Balance.GLASS_KILN_CRAFT_TIME;
            consumePower(Balance.kWToPower(Balance.GLASS_KILN_POWER_KW));
            consumeItems(new ItemStack(Items.sand, 2), new ItemStack(QuintessenceItems.mineralSalt, 1));
            outputItem = new ItemStack(Items.metaglass, 1);
        }};

        // --- CORE INIZIALE ---
        coreHearth = new AthanorCoreBlock("core-hearth") {{
            requirements(Category.effect, ItemStack.with(QuintessenceItems.iron, 1000, Items.copper, 800));
            size = 3;
            health = 1400;
            unitType = UnitTypes.alpha;
            itemCapacity = 2000;
            alwaysUnlocked = true;
            isFirstTier = true;
        }};

        QuintessenceTier3Blocks.load();
        QuintessenceTier4Blocks.load();
    }
}

