package quintessence.world;

import mindustry.content.Items;
import mindustry.content.StatusEffects;
import mindustry.world.Block;
import mindustry.world.blocks.environment.Floor;
import mindustry.world.blocks.environment.OreBlock;
import mindustry.world.blocks.environment.StaticWall;
import mindustry.world.meta.Attribute;
import quintessence.Balance;
import quintessence.QuintessenceItems;
import quintessence.QuintessenceLiquids;
import quintessence.world.blocks.environment.PurityOreBlock;

public final class QuintessenceEnvironment {
    private QuintessenceEnvironment() {
    }

    public static Block athanorRock, saltFlat, shallowBrine, deepBrine, athanorCliff;
    public static Block athanorCrudeOil, athanorOilShale;
    public static Block oreIronPoor, oreIron, oreIronRich;
    public static Block oreCopperPoor, oreCopper, oreCopperRich;
    public static Block oreCoalPoor, oreCoal, oreCoalRich;
    public static Block oreBauxitePoor, oreBauxite, oreBauxiteRich;
    public static Block oreLeadPoor, oreLead, oreLeadRich;
    public static Block oreMineralSalt;
    public static Block wallOreIron, wallOreCopper, wallOreBauxite;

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

        athanorCrudeOil = new Floor("athanor-crude-oil") {{
            isLiquid = true;
            shallow = true;
            liquidDrop = QuintessenceLiquids.crudeOil;
            speedMultiplier = Balance.CRUDE_OIL_SPEED_MULT;
            status = StatusEffects.tarred;
            statusDuration = 120.0f;
        }};

        athanorOilShale = new Floor("athanor-oil-shale") {{
            attributes.set(Attribute.oil, Balance.OIL_SHALE_ATTRIBUTE);
        }};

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

        // Filoni minerari Bauxite e Piombo T3
        oreBauxitePoor = new PurityOreBlock("ore-bauxite-poor", QuintessenceItems.bauxite, Purity.POOR);
        oreBauxite = new PurityOreBlock("ore-bauxite", QuintessenceItems.bauxite, Purity.NORMAL);
        oreBauxiteRich = new PurityOreBlock("ore-bauxite-rich", QuintessenceItems.bauxite, Purity.RICH);

        oreLeadPoor = new PurityOreBlock("ore-lead-poor", Items.lead, Purity.POOR);
        oreLead = new PurityOreBlock("ore-lead", Items.lead, Purity.NORMAL);
        oreLeadRich = new PurityOreBlock("ore-lead-rich", Items.lead, Purity.RICH);

        // Giacimento raro di Sale Minerale su saline (salt-flat)
        oreMineralSalt = new PurityOreBlock("ore-mineral-salt", QuintessenceItems.mineralSalt, Purity.NORMAL);

        // Filoni a parete per Plasma Bore / Large Plasma Bore (§9.1, §9.2.E)
        wallOreIron = new OreBlock("ore-wall-iron", QuintessenceItems.ironOre) {{
            wallOre = true;
        }};
        wallOreCopper = new OreBlock("ore-wall-copper", QuintessenceItems.copperOre) {{
            wallOre = true;
        }};
        wallOreBauxite = new OreBlock("ore-wall-bauxite", QuintessenceItems.bauxite) {{
            wallOre = true;
        }};
    }
}

