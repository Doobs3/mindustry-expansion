package quintessence.world.blocks.liquid;

import mindustry.gen.Building;
import mindustry.type.Liquid;
import mindustry.world.blocks.liquid.LiquidBlock;
import quintessence.Balance;

/**
 * Torcia / Valvola di Sfiato (1x1, T3, §3.3, §8).
 * Evacua continuamente gas e fluidi in eccesso per prevenire il blocco delle uscite bifase.
 */
public class FlareVentBlock extends LiquidBlock {
    public float ventRate = Balance.FLARE_VENT_RATE;

    public FlareVentBlock(String name) {
        super(name);
        update = true;
        solid = true;
        hasLiquids = true;
        liquidCapacity = 30.0f;
        buildType = FlareVentBuild::new;
    }

    public class FlareVentBuild extends LiquidBuild {
        @Override
        public boolean acceptLiquid(Building source, Liquid liquid) {
            return liquids != null && liquids.get(liquid) < liquidCapacity;
        }

        @Override
        public void updateTile() {
            if (liquids == null) {
                return;
            }
            Liquid current = liquids.current();
            float amt = liquids.get(current);
            if (amt > 0.0001f) {
                liquids.remove(current, Math.min(amt, ventRate * delta()));
            }
        }
    }
}
