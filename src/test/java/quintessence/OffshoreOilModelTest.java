package quintessence;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import quintessence.world.production.OffshoreOilModel;
import quintessence.world.production.OffshoreOilModel.BargeState;
import quintessence.world.production.OffshoreOilModel.TransferResult;

import static org.junit.jupiter.api.Assertions.*;

class OffshoreOilModelTest {

    @Test
    @DisplayName("Trasferimento fluidi rispetta limiti sorgente, spazio e maxTransfer")
    void testFluidTransferBounds() {
        TransferResult full = OffshoreOilModel.transferFluid(1500.0f, 0.0f, 800.0f, 1000.0f);
        assertEquals(800.0f, full.transferred, 1e-5f);
        assertEquals(700.0f, full.remainingSource, 1e-5f);
        assertEquals(800.0f, full.newTarget, 1e-5f);

        TransferResult capped = OffshoreOilModel.transferFluid(500.0f, 700.0f, 800.0f, 200.0f);
        assertEquals(100.0f, capped.transferred, 1e-5f);
        assertEquals(400.0f, capped.remainingSource, 1e-5f);
        assertEquals(800.0f, capped.newTarget, 1e-5f);

        TransferResult bad = OffshoreOilModel.transferFluid(Float.NaN, 10.0f, 800.0f, 50.0f);
        assertEquals(0.0f, bad.transferred, 1e-5f);
    }

    @Test
    @DisplayName("Resa offshore è 2.5x rispetto all'estrazione terrestre")
    void testOffshoreYieldMultiplier() {
        assertEquals(0.625f, OffshoreOilModel.computeOffshoreYieldRate(0.25f), 1e-6f);
        assertEquals(0.0f, OffshoreOilModel.computeOffshoreYieldRate(0.0f), 1e-6f);
        assertEquals(0.0f, OffshoreOilModel.computeOffshoreYieldRate(-0.5f), 1e-6f);
    }

    @Test
    @DisplayName("Macchina a stati spola chiatta cisterna rig -> terminale -> rig")
    void testBargeShuttleStateMachine() {
        assertEquals(BargeState.DOCKED_AT_TERMINAL,
            OffshoreOilModel.nextState(BargeState.DOCKED_AT_TERMINAL, false, false, 0f, 800f, 500f, 1200f));
        assertEquals(BargeState.TO_RIG,
            OffshoreOilModel.nextState(BargeState.DOCKED_AT_TERMINAL, true, false, 0f, 800f, 500f, 1200f));
        assertEquals(BargeState.LOADING,
            OffshoreOilModel.nextState(BargeState.TO_RIG, true, true, 0f, 800f, 500f, 1200f));
        assertEquals(BargeState.TO_TERMINAL,
            OffshoreOilModel.nextState(BargeState.LOADING, true, true, 800f, 800f, 500f, 1200f));
        assertEquals(BargeState.TO_TERMINAL,
            OffshoreOilModel.nextState(BargeState.LOADING, true, true, 300f, 800f, 0f, 1200f));
        assertEquals(BargeState.UNLOADING,
            OffshoreOilModel.nextState(BargeState.TO_TERMINAL, true, true, 800f, 800f, 0f, 1200f));
        assertEquals(BargeState.DOCKED_AT_TERMINAL,
            OffshoreOilModel.nextState(BargeState.UNLOADING, true, true, 0f, 800f, 0f, 1200f));
        assertEquals(BargeState.TO_TERMINAL,
            OffshoreOilModel.nextState(BargeState.TO_RIG, false, false, 100f, 800f, 0f, 1200f));
    }
}
