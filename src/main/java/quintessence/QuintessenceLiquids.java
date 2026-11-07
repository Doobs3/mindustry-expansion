package quintessence;

import arc.graphics.Color;
import mindustry.type.Liquid;

public final class QuintessenceLiquids {
    private QuintessenceLiquids() {
    }

    public static Liquid brine;

    public static void load() {
        brine = new Liquid("brine", Color.valueOf("597194")) {{
            viscosity = Balance.BRINE_VISCOSITY;
            temperature = Balance.BRINE_TEMPERATURE;
            coolant = false;
        }};
    }
}

