package quintessence.world.blocks.production;

import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.gen.Building;
import mindustry.graphics.Pal;
import mindustry.type.UnitType;
import mindustry.ui.Bar;
import mindustry.world.Block;
import mindustry.world.blocks.payloads.BuildPayload;
import mindustry.world.blocks.payloads.Payload;
import mindustry.world.blocks.payloads.PayloadBlock;
import quintessence.Balance;
import quintessence.world.blocks.logistics.CargoDroneHangarBlock;

/**
 * Assemblatore a due fattori (4x4, §4.3, Decisione 0003).
 * Richiede esattamente 2 macromoduli 2x2 distinti su nastro pesante (es. Telaio + Torretta oppure
 * Avionica + Propulsione) per produrre l'unità T4 o consegnare il drone cargo all'Hangar.
 */
public class TwoFactorAssemblerBlock extends PayloadBlock {
    public Block factorA;
    public Block factorB;
    public UnitType outputUnit;
    public boolean deliverToHangar = false;
    public float craftTime = Balance.BAY_T4_CRAFT_TIME;

    public TwoFactorAssemblerBlock(String name) {
        super(name);
        size = 4;
        solid = true;
        hasPower = true;
        acceptsPayload = true;
        outputsPayload = false;
        acceptsUnitPayloads = false;
        buildType = TwoFactorAssemblerBuild::new;
    }

    @Override
    public void setBars() {
        super.setBars();
        addBar("quintessence-two-factor", (TwoFactorAssemblerBuild entity) ->
            new Bar(
                () -> "A:" + (entity.hasFactorA ? 1 : 0) + " B:" + (entity.hasFactorB ? 1 : 0),
                () -> Pal.accent,
                () -> entity.progress
            )
        );
    }

    public class TwoFactorAssemblerBuild extends PayloadBlockBuild<Payload> {
        public boolean hasFactorA = false;
        public boolean hasFactorB = false;
        public float progress = 0.0f;

        @Override
        public boolean acceptPayload(Building source, Payload p) {
            if (!(p instanceof BuildPayload bp)) {
                return false;
            }
            Block b = bp.block();
            if (b == factorA && !hasFactorA) {
                return true;
            }
            return b == factorB && !hasFactorB;
        }

        @Override
        public void handlePayload(Building source, Payload p) {
            if (p instanceof BuildPayload bp) {
                if (bp.block() == factorA) {
                    hasFactorA = true;
                } else if (bp.block() == factorB) {
                    hasFactorB = true;
                }
            }
        }

        @Override
        public void updateTile() {
            if (efficiency > 0.0f && hasFactorA && hasFactorB) {
                progress += edelta() / craftTime;
                if (progress >= 1.0f) {
                    progress = 0.0f;
                    hasFactorA = false;
                    hasFactorB = false;
                    if (deliverToHangar) {
                        CargoDroneHangarBlock.deliverDroneToTeam(team);
                    } else if (outputUnit != null) {
                        outputUnit.spawn(team, x, y + size * 4.0f);
                    }
                }
            }
        }

        @Override
        public void write(Writes write) {
            super.write(write);
            write.bool(hasFactorA);
            write.bool(hasFactorB);
            write.f(progress);
        }

        @Override
        public void read(Reads read, byte revision) {
            super.read(read, revision);
            hasFactorA = read.bool();
            hasFactorB = read.bool();
            progress = read.f();
        }
    }
}
