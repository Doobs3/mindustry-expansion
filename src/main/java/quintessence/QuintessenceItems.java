package quintessence;

import arc.graphics.Color;
import mindustry.type.Item;

public final class QuintessenceItems {
    private QuintessenceItems() {
    }

    public static Item ironOre, copperOre, iron, mineralSalt, steel, bauxite, hardenedSteel, aluminium, bioplastic;
    public static Item algalBiomass;
    public static Item titaniumOre, uraniumOre, titanium, carbide, siliconWafer;
    public static Item fissileFuelRods, radioactiveWaste, depletedUranium, chemicalSlag;
    public static Item surgeAlloy;

    public static void load() {
        ironOre = new Item("iron-ore", Color.valueOf("989aa4")) {{
            hardness = Balance.IRON_ORE_HARDNESS;
        }};

        copperOre = new Item("copper-ore", Color.valueOf("d37f5a")) {{
            hardness = Balance.COPPER_ORE_HARDNESS;
        }};

        iron = new Item("iron", Color.valueOf("c8cdd5")) {{
            cost = Balance.IRON_COST;
        }};

        mineralSalt = new Item("mineral-salt", Color.valueOf("f2e9e4")) {{
            cost = Balance.MINERAL_SALT_COST;
            hardness = Balance.MINERAL_SALT_HARDNESS;
        }};

        steel = new Item("steel", Color.valueOf("6f7886")) {{
            cost = Balance.STEEL_COST;
        }};

        bauxite = new Item("bauxite", Color.valueOf("a66b4e")) {{
            hardness = Balance.BAUXITE_HARDNESS;
        }};

        hardenedSteel = new Item("hardened-steel", Color.valueOf("4a5568")) {{
            cost = Balance.HARDENED_STEEL_COST;
        }};

        aluminium = new Item("aluminium", Color.valueOf("d9e2ec")) {{
            cost = Balance.ALUMINIUM_COST;
        }};

        bioplastic = new Item("bioplastic", Color.valueOf("7cb342")) {{
            cost = Balance.BIOPLASTIC_COST;
        }};

        algalBiomass = new Item("algal-biomass", Color.valueOf("2e7d32")) {{
            cost = Balance.ALGAL_BIOMASS_COST;
            flammability = 0.85f;
        }};

        titaniumOre = new Item("titanium-ore", Color.valueOf("6d8bd4")) {{
            hardness = Balance.TITANIUM_ORE_HARDNESS;
        }};

        uraniumOre = new Item("uranium-ore", Color.valueOf("5c8a3c")) {{
            hardness = Balance.URANIUM_ORE_HARDNESS;
            radioactivity = Balance.URANIUM_ORE_RADIOACTIVITY;
        }};

        titanium = new Item("titanium", Color.valueOf("8da1e3")) {{
            cost = Balance.TITANIUM_COST;
        }};

        carbide = new Item("carbide", Color.valueOf("7a768a")) {{
            cost = Balance.CARBIDE_COST;
        }};

        siliconWafer = new Item("silicon-wafer", Color.valueOf("3f5f8f")) {{
            cost = Balance.SILICON_WAFER_COST;
        }};

        fissileFuelRods = new Item("fissile-fuel-rods", Color.valueOf("9be564")) {{
            cost = Balance.FISSILE_FUEL_RODS_COST;
            radioactivity = Balance.FISSILE_FUEL_RODS_RADIOACTIVITY;
        }};

        radioactiveWaste = new Item("radioactive-waste", Color.valueOf("556b2f")) {{
            cost = Balance.RADIOACTIVE_WASTE_COST;
            radioactivity = Balance.RADIOACTIVE_WASTE_RADIOACTIVITY;
            buildable = false;
        }};

        depletedUranium = new Item("depleted-uranium", Color.valueOf("546e7a")) {{
            cost = Balance.DEPLETED_URANIUM_COST;
            radioactivity = Balance.DEPLETED_URANIUM_RADIOACTIVITY;
        }};

        chemicalSlag = new Item("chemical-slag", Color.valueOf("8d6e63")) {{
            cost = Balance.CHEMICAL_SLAG_COST;
            buildable = false;
        }};

        surgeAlloy = new Item("surge-alloy", Color.valueOf("f3e979")) {{
            cost = Balance.SURGE_ALLOY_COST;
            charge = Balance.SURGE_ALLOY_CHARGE;
        }};
    }
}

