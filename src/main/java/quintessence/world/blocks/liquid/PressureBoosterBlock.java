package quintessence.world.blocks.liquid;

import mindustry.gen.Building;
import mindustry.type.Liquid;
import mindustry.world.blocks.liquid.LiquidRouter;
import quintessence.Balance;
import quintessence.world.liquid.HydraulicPressureModel;

/**
 * Pompa di Rilancio Idraulica (solo liquidi) o Compressore Gas (solo gas) (§8, §9.2.B).
 * Quando alimentata, ripristina i hop di pressione delle condotte pressurizzate a valle.
 */
public class PressureBoosterBlock extends LiquidRouter {
    public boolean gasOnly = false;
    public int resetHops = Balance.HYDRAULIC_BOOSTER_RESET_HOPS;

    public PressureBoosterBlock(String name) {
        super(name);
        hasPower = true;
        update = true;
        noUpdateDisabled = false;
        buildType = PressureBoosterBuild::new;
    }

    public class PressureBoosterBuild extends LiquidRouterBuild {
        @Override
        public boolean acceptLiquid(Building source, Liquid liquid) {
            return liquid != null
                && HydraulicPressureModel.acceptsFluid(gasOnly, liquid.gas)
                && super.acceptLiquid(source, liquid);
        }

        @Override
        public void updateTile() {
            if (efficiency > 0f && liquids != null && liquids.currentAmount() > 0.001f) {
                dumpLiquid(liquids.current());
            }
        }
    }
}
