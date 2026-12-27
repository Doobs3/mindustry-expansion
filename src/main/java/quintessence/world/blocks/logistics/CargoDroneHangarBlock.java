package quintessence.world.blocks.logistics;

import arc.struct.Seq;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.game.Team;
import mindustry.gen.Building;
import mindustry.graphics.Pal;
import mindustry.ui.Bar;
import mindustry.world.Block;
import mindustry.world.meta.BlockGroup;
import quintessence.Balance;

/**
 * Base di Lancio Centrale Droni Cargo (Hangar 4x4, T4, §4.4).
 * Riceve i droni assemblati dalla Fabbrica Droni e li assegna ai Dock 1:1 liberi.
 */
public class CargoDroneHangarBlock extends Block {
    public static final Seq<CargoDroneHangarBuild> ACTIVE_HANGARS = new Seq<>();

    public CargoDroneHangarBlock(String name) {
        super(name);
        size = 4;
        update = true;
        solid = true;
        hasPower = true;
        group = BlockGroup.units;
        buildType = CargoDroneHangarBuild::new;
    }

    public static boolean deliverDroneToTeam(Team team) {
        for (int i = 0; i < ACTIVE_HANGARS.size; i++) {
            CargoDroneHangarBuild h = ACTIVE_HANGARS.get(i);
            if (h.isAdded() && h.team == team && h.storedDrones < Balance.CARGO_HANGAR_MAX_STORED) {
                h.storedDrones++;
                return true;
            }
        }
        return false;
    }

    public static boolean claimDroneForTeam(Team team) {
        for (int i = 0; i < ACTIVE_HANGARS.size; i++) {
            CargoDroneHangarBuild h = ACTIVE_HANGARS.get(i);
            if (h.isAdded() && h.team == team && h.storedDrones > 0) {
                h.storedDrones--;
                return true;
            }
        }
        return false;
    }

    @Override
    public void setBars() {
        super.setBars();
        addBar("quintessence-hangar-drones", (CargoDroneHangarBuild entity) ->
            new Bar(
                () -> "Drones " + entity.storedDrones + "/" + Balance.CARGO_HANGAR_MAX_STORED,
                () -> Pal.accent,
                () -> (float) entity.storedDrones / Balance.CARGO_HANGAR_MAX_STORED
            )
        );
    }

    public class CargoDroneHangarBuild extends Building {
        public int storedDrones = 0;

        @Override
        public void add() {
            super.add();
            if (!ACTIVE_HANGARS.contains(this)) {
                ACTIVE_HANGARS.add(this);
            }
        }

        @Override
        public void remove() {
            ACTIVE_HANGARS.remove(this);
            super.remove();
        }

        @Override
        public void write(Writes write) {
            super.write(write);
            write.i(storedDrones);
        }

        @Override
        public void read(Reads read, byte revision) {
            super.read(read, revision);
            storedDrones = read.i();
        }
    }
}
