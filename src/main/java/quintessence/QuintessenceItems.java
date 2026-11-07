package quintessence;

import arc.graphics.Color;
import mindustry.type.Item;

public final class QuintessenceItems {
    private QuintessenceItems() {
    }

    public static Item ironOre, copperOre, iron;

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
    }
}

