package quintessence;

import arc.graphics.Color;
import mindustry.type.Item;

public final class QuintessenceItems {
    private QuintessenceItems() {
    }

    public static Item ironOre, copperOre, iron, mineralSalt, steel, bauxite, hardenedSteel, aluminium, bioplastic;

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
    }
}

