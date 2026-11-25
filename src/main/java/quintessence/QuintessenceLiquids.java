package quintessence;

import arc.graphics.Color;
import mindustry.type.Liquid;

public final class QuintessenceLiquids {
    private QuintessenceLiquids() {
    }

    public static Liquid brine, purifiedWater, steam, exhaustSteam;

    public static void load() {
        brine = new Liquid("brine", Color.valueOf("597194")) {{
            viscosity = Balance.BRINE_VISCOSITY;
            temperature = Balance.BRINE_TEMPERATURE;
            coolant = false;
        }};

        purifiedWater = new Liquid("purified-water", Color.valueOf("4da6ff")) {{
            viscosity = Balance.PURIFIED_WATER_VISCOSITY;
            temperature = Balance.PURIFIED_WATER_TEMPERATURE;
            heatCapacity = Balance.PURIFIED_WATER_HEAT_CAPACITY;
            coolant = true;
        }};

        steam = new Liquid("steam", Color.valueOf("e6eff7")) {{
            gas = true;
            temperature = Balance.STEAM_TEMPERATURE;
            heatCapacity = Balance.STEAM_HEAT_CAPACITY;
            coolant = false;
        }};

        exhaustSteam = new Liquid("exhaust-steam", Color.valueOf("b6c4d1")) {{
            gas = true;
            temperature = Balance.EXHAUST_STEAM_TEMPERATURE;
            heatCapacity = Balance.EXHAUST_STEAM_HEAT_CAPACITY;
            coolant = false;
        }};
    }
}

