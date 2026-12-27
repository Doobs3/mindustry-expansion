package quintessence;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import quintessence.world.logistics.CargoDroneModel;
import quintessence.world.logistics.CargoDroneModel.DroneState;
import quintessence.world.logistics.CargoDroneModel.PowerMode;

import static org.junit.jupiter.api.Assertions.*;

class CargoDroneModelTest {

    @Test
    @DisplayName("Lotti cargo sono limitati a 40-60 e vietano macromoduli 2x2 (§4.4)")
    void testBatchAndCargoConstraints() {
        assertEquals(40, CargoDroneModel.clampBatchSize(10));
        assertEquals(50, CargoDroneModel.clampBatchSize(50));
        assertEquals(60, CargoDroneModel.clampBatchSize(100));

        assertFalse(CargoDroneModel.isBatchReady(39, 40));
        assertTrue(CargoDroneModel.isBatchReady(40, 40));
        assertTrue(CargoDroneModel.isCargoAllowed(false));
        assertFalse(CargoDroneModel.isCargoAllowed(true));
    }

    @Test
    @DisplayName("Doppia modalità elettrica vs chimica rispetta i parametri di specifica (§4.4)")
    void testDualPowerMode() {
        assertEquals(400.0f, CargoDroneModel.dockPowerKw(PowerMode.ELECTRIC), 1e-5f);
        assertEquals(80.0f, CargoDroneModel.dockPowerKw(PowerMode.CHEMICAL), 1e-5f);
        assertEquals(7.0f, CargoDroneModel.turnaroundSeconds(PowerMode.ELECTRIC), 1e-5f);
        assertEquals(2.5f, CargoDroneModel.turnaroundSeconds(PowerMode.CHEMICAL), 1e-5f);
        assertEquals(1.0f, CargoDroneModel.flightSpeedMultiplier(PowerMode.ELECTRIC), 1e-5f);
        assertEquals(1.4f, CargoDroneModel.flightSpeedMultiplier(PowerMode.CHEMICAL), 1e-5f);
    }

    @Test
    @DisplayName("Dispatch atomico blocca prenotazioni duplicate, filtri diversi e macromoduli")
    void testAtomicDispatchRules() {
        assertTrue(CargoDroneModel.canDispatch(
            DroneState.IDLE_AT_DOCK, true, true, false, true, false, "iron", "iron", false));
        assertFalse(CargoDroneModel.canDispatch(
            DroneState.TO_LOAD, true, true, false, true, false, "iron", "iron", false));
        assertFalse(CargoDroneModel.canDispatch(
            DroneState.IDLE_AT_DOCK, false, true, false, true, false, "iron", "iron", false));
        assertFalse(CargoDroneModel.canDispatch(
            DroneState.IDLE_AT_DOCK, true, true, true, true, false, "iron", "iron", false));
        assertFalse(CargoDroneModel.canDispatch(
            DroneState.IDLE_AT_DOCK, true, true, false, true, true, "iron", "iron", false));
        assertFalse(CargoDroneModel.canDispatch(
            DroneState.IDLE_AT_DOCK, true, true, false, true, false, "iron", "steel", false));
        assertFalse(CargoDroneModel.canDispatch(
            DroneState.IDLE_AT_DOCK, true, true, false, true, false, "heavy-mech-frame", "heavy-mech-frame", true));
    }

    @Test
    @DisplayName("Ciclo completo drone Dock -> Load -> Unload -> Dock -> Charging -> Idle")
    void testDroneStateTransitions() {
        assertEquals(DroneState.TO_LOAD, CargoDroneModel.nextState(DroneState.TO_LOAD, false, 0f));
        assertEquals(DroneState.LOADING, CargoDroneModel.nextState(DroneState.TO_LOAD, true, 0f));
        assertEquals(DroneState.TO_UNLOAD, CargoDroneModel.nextState(DroneState.LOADING, true, 0f));
        assertEquals(DroneState.UNLOADING, CargoDroneModel.nextState(DroneState.TO_UNLOAD, true, 0f));
        assertEquals(DroneState.TO_DOCK, CargoDroneModel.nextState(DroneState.UNLOADING, true, 0f));
        assertEquals(DroneState.CHARGING, CargoDroneModel.nextState(DroneState.TO_DOCK, true, 3f));
        assertEquals(DroneState.CHARGING, CargoDroneModel.nextState(DroneState.CHARGING, true, 1f));
        assertEquals(DroneState.IDLE_AT_DOCK, CargoDroneModel.nextState(DroneState.CHARGING, true, 0f));
    }
}
