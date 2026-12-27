package quintessence.world.blocks.production;

import arc.math.Angles;
import arc.math.Mathf;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.game.Team;
import mindustry.gen.Building;
import mindustry.gen.Unit;
import mindustry.graphics.Pal;
import mindustry.ui.Bar;
import mindustry.world.Block;
import mindustry.world.Tile;
import mindustry.world.meta.BlockGroup;
import quintessence.Balance;
import quintessence.QuintessenceLiquids;
import quintessence.QuintessenceUnits;
import quintessence.world.production.OffshoreOilModel;
import quintessence.world.production.OffshoreOilModel.BargeState;
import quintessence.world.production.OffshoreOilModel.TransferResult;

/**
 * Terminale Portuale Costiero (3x3, T3, Decisione 0007, §8).
 * Gestisce 1 Chiatta Cisterna (1:1, 800 L) in spola automatica verso la piattaforma offshore più vicina.
 */
public class CoastalOilTerminalBlock extends Block {
    public CoastalOilTerminalBlock(String name) {
        super(name);
        size = 3;
        update = true;
        solid = true;
        hasPower = true;
        hasLiquids = true;
        outputsLiquid = true;
        liquidCapacity = Balance.COASTAL_TERMINAL_BUFFER;
        group = BlockGroup.liquids;
        buildType = CoastalOilTerminalBuild::new;
    }

    @Override
    public boolean canPlaceOn(Tile tile, Team team, int rotation) {
        if (tile == null) {
            return false;
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                Tile nearby = tile.nearby(dx, dy);
                if (nearby != null && nearby.floor().isLiquid) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void setBars() {
        super.setBars();
        addBar("quintessence-barge-state", (CoastalOilTerminalBuild entity) ->
            new Bar(
                () -> entity.bargeState.name() + " (" + Math.round(entity.bargeCargo) + " L)",
                () -> Pal.accent,
                () -> entity.bargeCargo / Balance.TANKER_BARGE_CAPACITY
            )
        );
    }

    public class CoastalOilTerminalBuild extends Building {
        public Unit barge;
        public BargeState bargeState = BargeState.DOCKED_AT_TERMINAL;
        public float bargeCargo = 0.0f;
        private OffshoreOilRigBlock.OffshoreOilRigBuild targetRig;

        private OffshoreOilRigBlock.OffshoreOilRigBuild findNearestRig() {
            OffshoreOilRigBlock.OffshoreOilRigBuild best = null;
            float bestDst = Float.MAX_VALUE;
            for (int i = 0; i < OffshoreOilRigBlock.ACTIVE_RIGS.size; i++) {
                OffshoreOilRigBlock.OffshoreOilRigBuild rig = OffshoreOilRigBlock.ACTIVE_RIGS.get(i);
                if (!rig.isAdded() || rig.team != team) {
                    continue;
                }
                float dst = Mathf.dst2(x, y, rig.x, rig.y);
                if (dst < bestDst) {
                    bestDst = dst;
                    best = rig;
                }
            }
            return best;
        }

        @Override
        public void updateTile() {
            super.updateTile();
            if (barge == null || barge.dead) {
                if (efficiency > 0.2f && QuintessenceUnits.tankerBarge != null) {
                    barge = QuintessenceUnits.tankerBarge.spawn(team, x, y);
                } else {
                    return;
                }
            }

            if (targetRig == null || !targetRig.isAdded()) {
                targetRig = findNearestRig();
            }

            float rigOil = (targetRig != null && targetRig.liquids != null)
                ? targetRig.liquids.get(QuintessenceLiquids.crudeOil)
                : 0.0f;
            float terminalSpace = liquids != null ? liquidCapacity - liquids.get(QuintessenceLiquids.crudeOil) : 0.0f;
            boolean arrived = false;

            if (bargeState == BargeState.TO_RIG && targetRig != null) {
                arrived = moveBargeToward(targetRig.x, targetRig.y, 48.0f);
            } else if (bargeState == BargeState.TO_TERMINAL) {
                arrived = moveBargeToward(x, y, 48.0f);
            } else if (bargeState == BargeState.LOADING && targetRig != null && targetRig.liquids != null) {
                barge.vel.setZero();
                TransferResult r = OffshoreOilModel.transferFluid(
                    rigOil, bargeCargo, Balance.TANKER_BARGE_CAPACITY, Balance.TANKER_BARGE_TRANSFER_RATE * delta()
                );
                targetRig.liquids.remove(QuintessenceLiquids.crudeOil, r.transferred);
                bargeCargo = r.newTarget;
                rigOil = r.remainingSource;
            } else if (bargeState == BargeState.UNLOADING && liquids != null) {
                barge.vel.setZero();
                TransferResult r = OffshoreOilModel.transferFluid(
                    bargeCargo, liquids.get(QuintessenceLiquids.crudeOil), liquidCapacity, Balance.TANKER_BARGE_TRANSFER_RATE * delta()
                );
                bargeCargo = r.remainingSource;
                liquids.add(QuintessenceLiquids.crudeOil, r.transferred);
                terminalSpace = liquidCapacity - liquids.get(QuintessenceLiquids.crudeOil);
            } else {
                barge.vel.setZero();
            }

            bargeState = OffshoreOilModel.nextState(
                bargeState,
                targetRig != null && targetRig.isAdded(),
                arrived,
                bargeCargo,
                Balance.TANKER_BARGE_CAPACITY,
                rigOil,
                terminalSpace
            );

            if (liquids != null && liquids.get(QuintessenceLiquids.crudeOil) > 0.01f) {
                dumpLiquid(QuintessenceLiquids.crudeOil);
            }
        }

        private boolean moveBargeToward(float tx, float ty, float arriveDist) {
            float dst = Mathf.dst(barge.x, barge.y, tx, ty);
            if (dst <= arriveDist) {
                barge.vel.setZero();
                return true;
            }
            float angle = Angles.angle(barge.x, barge.y, tx, ty);
            barge.rotation = Angles.moveToward(barge.rotation, angle, 3.0f * delta());
            barge.vel.trns(angle, Balance.TANKER_BARGE_SPEED);
            return false;
        }

        @Override
        public void write(Writes write) {
            super.write(write);
            write.b(bargeState.ordinal());
            write.f(bargeCargo);
        }

        @Override
        public void read(Reads read, byte revision) {
            super.read(read, revision);
            int ord = read.b();
            BargeState[] vals = BargeState.values();
            if (ord >= 0 && ord < vals.length) {
                bargeState = vals[ord];
            }
            bargeCargo = read.f();
        }
    }
}
