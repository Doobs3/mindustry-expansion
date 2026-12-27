package quintessence.world.blocks.logistics;

import arc.math.Angles;
import arc.math.Mathf;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.gen.Building;
import mindustry.gen.Unit;
import mindustry.graphics.Pal;
import mindustry.type.Item;
import mindustry.type.Liquid;
import mindustry.ui.Bar;
import mindustry.world.Block;
import mindustry.world.meta.BlockGroup;
import quintessence.Balance;
import quintessence.QuintessenceLiquids;
import quintessence.QuintessenceUnits;
import quintessence.world.logistics.CargoDroneModel;
import quintessence.world.logistics.CargoDroneModel.DroneState;
import quintessence.world.logistics.CargoDroneModel.PowerMode;

/**
 * Base di Ricarica / Stallo Droni Cargo (Dock 2x2, vincolo 1:1, T4, §4.4).
 * Modalità elettrica (~400 kW, turnaround 7s) o chimica (~80 kW + H2/GPL, turnaround 2.5s, velocità +40%).
 */
public class CargoDroneDockBlock extends Block {
    private boolean powerRegistered;

    public CargoDroneDockBlock(String name) {
        super(name);
        size = 2;
        update = true;
        solid = true;
        hasPower = true;
        hasLiquids = true;
        liquidCapacity = 40.0f;
        group = BlockGroup.transportation;
        buildType = CargoDroneDockBuild::new;
    }

    @Override
    public void init() {
        if (!powerRegistered) {
            consumePowerDynamic(Balance.kWToPower(Balance.CARGO_DOCK_ELECTRIC_KW),
                (CargoDroneDockBuild b) -> Balance.kWToPower(CargoDroneModel.dockPowerKw(b.currentMode())));
            powerRegistered = true;
        }
        super.init();
    }

    @Override
    public void setBars() {
        super.setBars();
        addBar("quintessence-dock-state", (CargoDroneDockBuild entity) ->
            new Bar(
                () -> entity.droneState.name() + " (" + entity.currentMode().name() + ")",
                () -> entity.currentMode() == PowerMode.CHEMICAL ? Pal.lancerLaser : Pal.accent,
                () -> entity.hasDrone ? 1.0f : 0.0f
            )
        );
    }

    public class CargoDroneDockBuild extends Building {
        public boolean hasDrone = false;
        public Unit droneUnit;
        public DroneState droneState = DroneState.IDLE_AT_DOCK;
        public float chargeTimer = 0.0f;
        public Item carryingItem;
        public int carryingAmount = 0;
        private CargoStationBlock.CargoStationBuild targetLoad;
        private CargoStationBlock.CargoStationBuild targetUnload;

        public PowerMode currentMode() {
            if (liquids != null
                && (liquids.get(QuintessenceLiquids.hydrogen) >= 0.2f || liquids.get(QuintessenceLiquids.lpg) >= 0.2f)) {
                return PowerMode.CHEMICAL;
            }
            return PowerMode.ELECTRIC;
        }

        @Override
        public boolean acceptLiquid(Building source, Liquid liquid) {
            return (liquid == QuintessenceLiquids.hydrogen || liquid == QuintessenceLiquids.lpg)
                && liquids != null && liquids.get(liquid) < liquidCapacity;
        }

        @Override
        public void remove() {
            releaseReservations();
            super.remove();
        }

        private void releaseReservations() {
            if (targetLoad != null) {
                targetLoad.reserved = false;
                targetLoad = null;
            }
            if (targetUnload != null) {
                targetUnload.reserved = false;
                targetUnload = null;
            }
        }

        private boolean tryDispatch() {
            for (int i = 0; i < CargoStationBlock.LOAD_STATIONS.size; i++) {
                CargoStationBlock.CargoStationBuild load = CargoStationBlock.LOAD_STATIONS.get(i);
                if (!load.isAdded() || load.team != team || !load.hasReadyBatch() || load.reserved) {
                    continue;
                }
                for (int j = 0; j < CargoStationBlock.UNLOAD_STATIONS.size; j++) {
                    CargoStationBlock.CargoStationBuild unload = CargoStationBlock.UNLOAD_STATIONS.get(j);
                    if (!unload.isAdded() || unload.team != team || !unload.hasSpaceForBatch() || unload.reserved) {
                        continue;
                    }
                    String lf = load.filterItem != null ? load.filterItem.name : null;
                    String uf = unload.filterItem != null ? unload.filterItem.name : null;
                    if (CargoDroneModel.canDispatch(droneState, hasDrone, true, load.reserved, true, unload.reserved, lf, uf, false)) {
                        targetLoad = load;
                        targetUnload = unload;
                        targetLoad.reserved = true;
                        targetUnload.reserved = true;
                        droneState = DroneState.TO_LOAD;
                        return true;
                    }
                }
            }
            return false;
        }

        @Override
        public void updateTile() {
            super.updateTile();
            if (!hasDrone) {
                if (CargoDroneHangarBlock.claimDroneForTeam(team)) {
                    hasDrone = true;
                    droneState = DroneState.IDLE_AT_DOCK;
                }
                return;
            }

            if (droneUnit == null || droneUnit.dead) {
                if (QuintessenceUnits.cargoDroneT4 != null) {
                    droneUnit = QuintessenceUnits.cargoDroneT4.spawn(team, x, y);
                } else {
                    return;
                }
            }

            PowerMode mode = currentMode();
            float speed = Balance.CARGO_DRONE_BASE_SPEED * CargoDroneModel.flightSpeedMultiplier(mode);
            float dtSeconds = delta() / 60.0f;

            switch (droneState) {
                case IDLE_AT_DOCK:
                    droneUnit.vel.setZero();
                    tryDispatch();
                    break;
                case TO_LOAD:
                    if (targetLoad == null || !targetLoad.isAdded()) {
                        releaseReservations();
                        droneState = DroneState.TO_DOCK;
                    } else if (moveDrone(targetLoad.x, targetLoad.y, speed, 20.0f)) {
                        droneState = CargoDroneModel.nextState(droneState, true, 0f);
                    }
                    break;
                case LOADING:
                    if (targetLoad != null && targetLoad.filterItem != null && targetLoad.items != null) {
                        int batch = Math.min(targetLoad.items.get(targetLoad.filterItem), Balance.CARGO_DRONE_DEFAULT_BATCH);
                        if (batch > 0) {
                            targetLoad.items.remove(targetLoad.filterItem, batch);
                            carryingItem = targetLoad.filterItem;
                            carryingAmount = batch;
                        }
                        targetLoad.reserved = false;
                        targetLoad = null;
                    }
                    droneState = CargoDroneModel.nextState(droneState, true, 0f);
                    break;
                case TO_UNLOAD:
                    if (targetUnload == null || !targetUnload.isAdded()) {
                        droneState = DroneState.TO_DOCK;
                    } else if (moveDrone(targetUnload.x, targetUnload.y, speed, 20.0f)) {
                        droneState = CargoDroneModel.nextState(droneState, true, 0f);
                    }
                    break;
                case UNLOADING:
                    if (targetUnload != null && targetUnload.items != null && carryingItem != null && carryingAmount > 0) {
                        int space = targetUnload.block.itemCapacity - targetUnload.items.get(carryingItem);
                        int deposited = Math.max(0, Math.min(space, carryingAmount));
                        if (deposited > 0) {
                            targetUnload.items.add(carryingItem, deposited);
                            carryingAmount -= deposited;
                        }
                        if (carryingAmount <= 0) {
                            carryingItem = null;
                        }
                        targetUnload.reserved = false;
                        targetUnload = null;
                    }
                    droneState = CargoDroneModel.nextState(droneState, true, 0f);
                    break;
                case TO_DOCK:
                    if (moveDrone(x, y, speed, 16.0f)) {
                        chargeTimer = CargoDroneModel.turnaroundSeconds(mode);
                        droneState = CargoDroneModel.nextState(droneState, true, chargeTimer);
                    }
                    break;
                case CHARGING:
                    droneUnit.vel.setZero();
                    if (mode == PowerMode.CHEMICAL && liquids != null) {
                        Liquid fuel = liquids.get(QuintessenceLiquids.hydrogen) >= 0.2f
                            ? QuintessenceLiquids.hydrogen
                            : QuintessenceLiquids.lpg;
                        liquids.remove(fuel, Math.min(liquids.get(fuel), Balance.CARGO_DOCK_CHEMICAL_FUEL_USAGE * delta()));
                    }
                    chargeTimer = Math.max(0.0f, chargeTimer - dtSeconds);
                    droneState = CargoDroneModel.nextState(droneState, true, chargeTimer);
                    break;
                default:
                    break;
            }
        }

        private boolean moveDrone(float tx, float ty, float speed, float arriveDist) {
            float dst = Mathf.dst(droneUnit.x, droneUnit.y, tx, ty);
            if (dst <= arriveDist) {
                droneUnit.vel.setZero();
                return true;
            }
            float angle = Angles.angle(droneUnit.x, droneUnit.y, tx, ty);
            droneUnit.rotation = Angles.moveToward(droneUnit.rotation, angle, 6.0f * delta());
            droneUnit.vel.trns(angle, speed);
            return false;
        }

        @Override
        public void write(Writes write) {
            super.write(write);
            write.bool(hasDrone);
            write.b(droneState.ordinal());
            write.f(chargeTimer);
        }

        @Override
        public void read(Reads read, byte revision) {
            super.read(read, revision);
            hasDrone = read.bool();
            int ord = read.b();
            DroneState[] vals = DroneState.values();
            if (ord >= 0 && ord < vals.length) {
                droneState = vals[ord];
            }
            chargeTimer = read.f();
        }
    }
}
