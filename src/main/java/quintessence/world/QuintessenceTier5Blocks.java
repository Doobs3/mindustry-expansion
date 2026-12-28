package quintessence.world;

import mindustry.content.Items;
import mindustry.type.Category;
import mindustry.type.ItemStack;
import mindustry.world.Block;
import mindustry.world.blocks.production.GenericCrafter;
import quintessence.Balance;
import quintessence.QuintessenceItems;
import quintessence.QuintessenceUnits;
import quintessence.world.blocks.payload.MacromoduleBlock;
import quintessence.world.blocks.power.FusionReactorBlock;
import quintessence.world.blocks.production.TwoFactorAssemblerBlock;

/**
 * Registrazione dei blocchi e macromoduli 2x2 di Tier 5 Endgame (Milestone M5) su Athanor.
 */
public final class QuintessenceTier5Blocks {
    private QuintessenceTier5Blocks() {
    }

    // Macromoduli 2x2 Endgame Non-Piazzabili (§4.3, §7)
    public static Block superconductingCoil;
    public static Block colossalChassis;
    public static Block directedBeamProjector;

    // Impianti Operativi T5
    public static Block surgeSmelter;
    public static Block fusionReactor;
    public static Block unitAssemblerT5;

    public static void load() {
        superconductingCoil = new MacromoduleBlock("superconducting-coil");
        colossalChassis = new MacromoduleBlock("colossal-chassis");
        directedBeamProjector = new MacromoduleBlock("directed-beam-projector");

        surgeSmelter = new GenericCrafter("surge-smelter") {{
            requirements(Category.crafting, ItemStack.with(
                QuintessenceItems.titanium, 90,
                QuintessenceItems.carbide, 60,
                Items.silicon, 80,
                Items.lead, 80,
                Items.copper, 100
            ));
            size = 3;
            health = Balance.SURGE_SMELTER_HEALTH;
            hasPower = true;
            hasItems = true;
            itemCapacity = 40;
            craftTime = Balance.SURGE_SMELTER_CRAFT_TIME;
            consumePower(Balance.kWToPower(Balance.SURGE_SMELTER_POWER_KW));
            consumeItems(
                new ItemStack(Items.copper, Balance.SURGE_SMELTER_COPPER_INPUT),
                new ItemStack(Items.silicon, Balance.SURGE_SMELTER_SILICON_INPUT),
                new ItemStack(Items.lead, Balance.SURGE_SMELTER_LEAD_INPUT),
                new ItemStack(QuintessenceItems.titanium, Balance.SURGE_SMELTER_TITANIUM_INPUT)
            );
            outputItem = new ItemStack(QuintessenceItems.surgeAlloy, 1);
        }};

        fusionReactor = new FusionReactorBlock("fusion-reactor") {{
            requirements(Category.power, ItemStack.with(
                QuintessenceItems.surgeAlloy, 120,
                QuintessenceItems.carbide, 140,
                QuintessenceItems.titanium, 180,
                Items.lead, 200,
                Items.metaglass, 120
            ));
            health = Balance.FUSION_REACTOR_HEALTH;
            powerProduction = Balance.kWToPower(Balance.FUSION_REACTOR_KW);
        }};

        unitAssemblerT5 = new TwoFactorAssemblerBlock("unit-assembler-t5") {{
            requirements(Category.units, ItemStack.with(
                QuintessenceItems.surgeAlloy, 100,
                QuintessenceItems.carbide, 120,
                QuintessenceItems.titanium, 160,
                Items.silicon, 120
            ));
            size = 5;
            health = Balance.UNIT_ASSEMBLER_T5_HEALTH;
            factorA = colossalChassis;
            factorB = directedBeamProjector;
            outputUnit = QuintessenceUnits.plasmaColossusT5;
            craftTime = Balance.UNIT_ASSEMBLER_T5_CRAFT_TIME;
            consumePower(Balance.kWToPower(Balance.UNIT_ASSEMBLER_T5_POWER_KW));
        }};
    }
}
