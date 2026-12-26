package quintessence.world;

import mindustry.content.Items;
import mindustry.content.StatusEffects;
import mindustry.world.Block;
import mindustry.world.blocks.environment.Floor;
import mindustry.world.blocks.environment.OreBlock;
import mindustry.world.blocks.environment.StaticWall;
import quintessence.Balance;
import quintessence.QuintessenceItems;
import quintessence.QuintessenceLiquids;
import quintessence.world.blocks.environment.PurityOreBlock;

public final class QuintessenceEnvironment {
    private QuintessenceEnvironment() {
    }

    public static Block athanorRock, saltFlat, shallowBrine, deepBrine, athanorCliff;
    public static Block oreIronPoor, oreIron, oreIronRich;
    public static Block oreCopperPoor, oreCopper, oreCopperRich;
    public static Block oreCoalPoor, oreCoal, oreCoalRich;
    public static Block wallOreIron, wallOreCopper;

    public static void load() {
        athanorRock = new Floor("athanor-rock");

        saltFlat = new Floor("salt-flat");

        shallowBrine = new Floor("shallow-brine") {{
            isLiquid = true;
            shallow = true;
            liquidDrop = QuintessenceLiquids.brine;
            speedMultiplier = Balance.BRINE_SHALLOW_SPEED_MULT;
            status = StatusEffects.wet;
            statusDuration = 60.0f;
        }};

        deepBrine = new Floor("deep-brine") {{
            isLiquid = true;
            liquidDrop = QuintessenceLiquids.brine;
            drownTime = Balance.BRINE_DEEP_DROWN_TIME;
            status = StatusEffects.wet;
            statusDuration = 120.0f;
        }};

        athanorCliff = new StaticWall("athanor-cliff");

        // Filoni minerari Ferro T1
        oreIronPoor = new PurityOreBlock("ore-iron-poor", QuintessenceItems.ironOre, Purity.POOR);
        oreIron = new PurityOreBlock("ore-iron", QuintessenceItems.ironOre, Purity.NORMAL);
        oreIronRich = new PurityOreBlock("ore-iron-rich", QuintessenceItems.ironOre, Purity.RICH);

        // Filoni minerari Rame T1
        oreCopperPoor = new PurityOreBlock("ore-copper-poor", QuintessenceItems.copperOre, Purity.POOR);
        oreCopper = new PurityOreBlock("ore-copper", QuintessenceItems.copperOre, Purity.NORMAL);
        oreCopperRich = new PurityOreBlock("ore-copper-rich", QuintessenceItems.copperOre, Purity.RICH);

        // Filoni minerari Carbone T1
        oreCoalPoor = new PurityOreBlock("ore-coal-poor", Items.coal, Purity.POOR);
        oreCoal = new PurityOreBlock("ore-coal", Items.coal, Purity.NORMAL);
        oreCoalRich = new PurityOreBlock("ore-coal-rich", Items.coal, Purity.RICH);

        // Filoni a parete per Plasma Bore (§9.1, §9.2.E)
        wallOreIron = new OreBlock("ore-wall-iron", QuintessenceItems.ironOre) {{
            wallOre = true;
        }};
        wallOreCopper = new OreBlock("ore-wall-copper", QuintessenceItems.copperOre) {{
            wallOre = true;
        }};
    }
}

