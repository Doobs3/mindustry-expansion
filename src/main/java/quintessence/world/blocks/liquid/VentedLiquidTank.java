package quintessence.world.blocks.liquid;

import mindustry.type.Liquid;
import mindustry.world.blocks.liquid.LiquidRouter;
import quintessence.Balance;
import quintessence.world.liquid.HydraulicPressureModel;

/**
 * Serbatoio Fluidi con Valvola di Sfogo Automatica anti-clogging (3x3, T3, §8, §9.2.B).
 */
public class VentedLiquidTank extends LiquidRouter {
    public float overflowRatio = Balance.VENTED_TANK_OVERFLOW_RATIO;
    public float maxVentRate = Balance.VENTED_TANK_VENT_RATE;

    public VentedLiquidTank(String name) {
        super(name);
        update = true;
        liquidCapacity = Balance.VENTED_TANK_CAPACITY;
        buildType = VentedLiquidTankBuild::new;
    }

    public class VentedLiquidTankBuild extends LiquidRouterBuild {
        @Override
        public void updateTile() {
            if (liquids == null) {
                return;
            }
            Liquid current = liquids.current();
            float amount = liquids.get(current);
            float vented = HydraulicPressureModel.computeTankOverflowVent(
                amount,
                liquidCapacity,
                overflowRatio,
                maxVentRate,
                delta()
            );
            if (vented > 0.0f) {
                liquids.remove(current, vented);
            }
            dumpLiquid(current);
        }
    }
}
