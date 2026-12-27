package quintessence.world.blocks.nuclear;

import arc.math.Angles;
import arc.math.Mathf;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.gen.Building;
import mindustry.gen.Unit;
import mindustry.graphics.Pal;
import mindustry.type.Liquid;
import mindustry.ui.Bar;
import mindustry.world.Block;
import mindustry.world.Tile;
import mindustry.world.meta.BlockGroup;
import quintessence.Balance;
import quintessence.QuintessenceLiquids;
import quintessence.QuintessenceUnits;
import quintessence.world.QuintessenceEnvironment;
import quintessence.world.power.NuclearSafetyModel;

/**
 * Baia Unità Hazmat (2x2, T4, Decisione 0004, §8).
 * Mantiene 1 unità schermata rifornita con Acqua Purificata (1x) o Soda Caustica (3.5x)
 * che decontamina progressivamente i tile di {@code athanor-irradiated-ground}.
 */
public class HazmatUnitBayBlock extends Block {
    public int searchRadius = 48;

    public HazmatUnitBayBlock(String name) {
        super(name);
        size = 2;
        update = true;
        solid = true;
        hasPower = true;
        hasLiquids = true;
        liquidCapacity = 80.0f;
        group = BlockGroup.units;
        buildType = HazmatUnitBayBuild::new;
    }

    @Override
    public void setBars() {
        super.setBars();
        addBar("quintessence-hazmat-progress", (HazmatUnitBayBuild entity) ->
            new Bar(
                () -> entity.targetTile != null
                    ? "Decon " + Math.round(entity.deconProgress * 100f) + "%"
                    : "Hazmat Ready",
                () -> Pal.heal,
                () -> entity.targetTile != null ? entity.deconProgress : 1.0f
            )
        );
    }

    public class HazmatUnitBayBuild extends Building {
        public Unit activeUnit;
        public Tile targetTile;
        public float deconProgress = 0.0f;
        private float searchTimer = 0.0f;

        @Override
        public boolean acceptLiquid(Building source, Liquid liquid) {
            return (liquid == QuintessenceLiquids.purifiedWater || liquid == QuintessenceLiquids.causticSoda)
                && liquids != null && liquids.get(liquid) < liquidCapacity;
        }

        @Override
        public void updateTile() {
            super.updateTile();
            if (activeUnit == null || activeUnit.dead) {
                if (efficiency > 0.5f && QuintessenceUnits.hazmatUnit != null) {
                    activeUnit = QuintessenceUnits.hazmatUnit.spawn(team, x, y);
                } else {
                    return;
                }
            }

            if (targetTile == null || targetTile.floor() != QuintessenceEnvironment.athanorIrradiatedGround) {
                deconProgress = 0.0f;
                targetTile = null;
                searchTimer -= delta() / 60.0f;
                if (searchTimer <= 0.0f) {
                    searchTimer = 1.5f;
                    targetTile = FalloutApplier.findNearestIrradiatedTile(tileX(), tileY(), searchRadius);
                }
            }

            boolean useSoda = liquids != null && liquids.get(QuintessenceLiquids.causticSoda) >= 0.2f;
            boolean useWater = !useSoda && liquids != null && liquids.get(QuintessenceLiquids.purifiedWater) >= 0.2f;

            if (targetTile == null || (!useSoda && !useWater)) {
                moveUnitTowards(activeUnit, x, y, Balance.HAZMAT_UNIT_SPEED);
                return;
            }

            float tx = targetTile.worldx();
            float ty = targetTile.worldy();
            if (!activeUnit.within(tx, ty, 24.0f)) {
                moveUnitTowards(activeUnit, tx, ty, Balance.HAZMAT_UNIT_SPEED);
                return;
            }

            activeUnit.vel.setZero();
            float dtSeconds = delta() / 60.0f;
            deconProgress = NuclearSafetyModel.advanceDecontamination(deconProgress, useSoda, useWater, dtSeconds);
            float fluidCost = Balance.HAZMAT_FLUID_PER_TILE * NuclearSafetyModel.decontaminateRate(useSoda, useWater) * dtSeconds;
            if (useSoda) {
                liquids.remove(QuintessenceLiquids.causticSoda, Math.min(liquids.get(QuintessenceLiquids.causticSoda), fluidCost));
            } else {
                liquids.remove(QuintessenceLiquids.purifiedWater, Math.min(liquids.get(QuintessenceLiquids.purifiedWater), fluidCost));
            }

            if (deconProgress >= 1.0f) {
                targetTile.setFloor(QuintessenceEnvironment.athanorRock.asFloor());
                targetTile = null;
                deconProgress = 0.0f;
            }
        }

        private void moveUnitTowards(Unit u, float tx, float ty, float speed) {
            float dst = Mathf.dst(u.x, u.y, tx, ty);
            if (dst <= 4.0f) {
                u.vel.setZero();
                return;
            }
            float angle = Angles.angle(u.x, u.y, tx, ty);
            u.rotation = Angles.moveToward(u.rotation, angle, 6.0f * delta());
            u.vel.trns(angle, speed);
        }

        @Override
        public void write(Writes write) {
            super.write(write);
            write.f(deconProgress);
        }

        @Override
        public void read(Reads read, byte revision) {
            super.read(read, revision);
            deconProgress = read.f();
        }
    }
}
