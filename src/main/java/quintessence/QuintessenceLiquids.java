package quintessence;

import arc.graphics.Color;
import mindustry.type.Liquid;

public final class QuintessenceLiquids {
    private QuintessenceLiquids() {
    }

    public static Liquid brine, purifiedWater, steam, exhaustSteam;
    public static Liquid bioNutrients, crudeOil, lpg, naphtha, bitumen;
    public static Liquid hydrogen, ozone, chlorine, causticSoda;
    public static Liquid acid, acidWaste, cryofluid, hotCryofluid;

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

        bioNutrients = new Liquid("bio-nutrients", Color.valueOf("66bb6a")) {{
            viscosity = Balance.BIO_NUTRIENTS_VISCOSITY;
            coolant = false;
        }};

        crudeOil = new Liquid("crude-oil", Color.valueOf("2d2926")) {{
            viscosity = Balance.CRUDE_OIL_VISCOSITY;
            flammability = Balance.CRUDE_OIL_FLAMMABILITY;
            explosiveness = Balance.CRUDE_OIL_EXPLOSIVENESS;
            coolant = false;
        }};

        lpg = new Liquid("lpg", Color.valueOf("ffb74d")) {{
            gas = true;
            flammability = Balance.LPG_FLAMMABILITY;
            explosiveness = Balance.LPG_EXPLOSIVENESS;
            coolant = false;
        }};

        naphtha = new Liquid("naphtha", Color.valueOf("d4a017")) {{
            viscosity = Balance.NAPHTHA_VISCOSITY;
            flammability = Balance.NAPHTHA_FLAMMABILITY;
            explosiveness = Balance.NAPHTHA_EXPLOSIVENESS;
            coolant = false;
        }};

        bitumen = new Liquid("bitumen", Color.valueOf("3e3636")) {{
            viscosity = Balance.BITUMEN_VISCOSITY;
            flammability = Balance.BITUMEN_FLAMMABILITY;
            explosiveness = Balance.BITUMEN_EXPLOSIVENESS;
            coolant = false;
        }};

        hydrogen = new Liquid("hydrogen", Color.valueOf("9effff")) {{
            gas = true;
            flammability = Balance.HYDROGEN_FLAMMABILITY;
            explosiveness = Balance.HYDROGEN_EXPLOSIVENESS;
            coolant = false;
        }};

        ozone = new Liquid("ozone", Color.valueOf("fc8181")) {{
            gas = true;
            flammability = Balance.OZONE_FLAMMABILITY;
            explosiveness = Balance.OZONE_EXPLOSIVENESS;
            coolant = false;
        }};

        chlorine = new Liquid("chlorine", Color.valueOf("c0ca33")) {{
            gas = true;
            explosiveness = Balance.CHLORINE_EXPLOSIVENESS;
            coolant = false;
        }};

        causticSoda = new Liquid("caustic-soda", Color.valueOf("e1f5fe")) {{
            viscosity = Balance.CAUSTIC_SODA_VISCOSITY;
            coolant = false;
        }};

        acid = new Liquid("acid", Color.valueOf("d4e157")) {{
            viscosity = Balance.ACID_VISCOSITY;
            temperature = Balance.ACID_TEMPERATURE;
            coolant = false;
        }};

        acidWaste = new Liquid("acid-waste", Color.valueOf("827717")) {{
            viscosity = Balance.ACID_WASTE_VISCOSITY;
            temperature = Balance.ACID_WASTE_TEMPERATURE;
            coolant = false;
        }};

        cryofluid = new Liquid("cryofluid", Color.valueOf("6ecdec")) {{
            viscosity = Balance.CRYOFLUID_VISCOSITY;
            temperature = Balance.CRYOFLUID_TEMPERATURE;
            heatCapacity = Balance.CRYOFLUID_HEAT_CAPACITY;
            coolant = true;
        }};

        hotCryofluid = new Liquid("hot-cryofluid", Color.valueOf("ff8a65")) {{
            viscosity = Balance.HOT_CRYOFLUID_VISCOSITY;
            temperature = Balance.HOT_CRYOFLUID_TEMPERATURE;
            heatCapacity = Balance.HOT_CRYOFLUID_HEAT_CAPACITY;
            coolant = false;
        }};
    }
}

