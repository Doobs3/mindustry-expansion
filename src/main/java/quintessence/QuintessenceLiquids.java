package quintessence;

import arc.graphics.Color;
import mindustry.type.Liquid;

public final class QuintessenceLiquids {
    private QuintessenceLiquids() {
    }

    public static Liquid brine, purifiedWater;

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
    }
}

