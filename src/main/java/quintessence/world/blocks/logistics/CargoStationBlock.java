package quintessence.world.blocks.logistics;

import arc.struct.Seq;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.Vars;
import mindustry.gen.Building;
import mindustry.graphics.Pal;
import mindustry.type.Item;
import mindustry.ui.Bar;
import mindustry.world.Block;
import mindustry.world.meta.BlockGroup;
import quintessence.Balance;
import quintessence.world.logistics.CargoDroneModel;

/**
 * Stazione Punto di Carico / Scarico (2x2, T4, §4.4) con filtro risorsa 1x1 e prenotazione atomica.
 */
public class CargoStationBlock extends Block {
    public static final Seq<CargoStationBuild> LOAD_STATIONS = new Seq<>();
    public static final Seq<CargoStationBuild> UNLOAD_STATIONS = new Seq<>();

    public final boolean isLoadStation;
    public int batchSize = Balance.CARGO_DRONE_DEFAULT_BATCH;

    public CargoStationBlock(String name, boolean isLoadStation) {
        super(name);
        this.isLoadStation = isLoadStation;
        size = 2;
        update = true;
        solid = true;
        configurable = true;
        hasPower = true;
        hasItems = true;
        itemCapacity = Balance.CARGO_DRONE_MAX_BATCH;
        group = BlockGroup.transportation;
        buildType = CargoStationBuild::new;

        config(Item.class, (CargoStationBuild b, Item item) -> b.filterItem = item);
        configClear((CargoStationBuild b) -> b.filterItem = null);
    }

    @Override
    public void setBars() {
        super.setBars();
        addBar("quintessence-station-batch", (CargoStationBuild entity) ->
            new Bar(
                () -> (entity.filterItem != null ? entity.filterItem.localizedName : "No Filter")
                    + " " + (entity.items != null && entity.filterItem != null ? entity.items.get(entity.filterItem) : 0),
                () -> entity.reserved ? Pal.lightOrange : Pal.accent,
                () -> (entity.items != null && entity.filterItem != null)
                    ? (float) entity.items.get(entity.filterItem) / itemCapacity
                    : 0.0f
            )
        );
    }

    public class CargoStationBuild extends Building {
        public Item filterItem;
        public boolean reserved = false;

        @Override
        public void add() {
            super.add();
            Seq<CargoStationBuild> reg = isLoadStation ? LOAD_STATIONS : UNLOAD_STATIONS;
            if (!reg.contains(this)) {
                reg.add(this);
            }
        }

        @Override
        public void remove() {
            LOAD_STATIONS.remove(this);
            UNLOAD_STATIONS.remove(this);
            super.remove();
        }

        @Override
        public boolean acceptItem(Building source, Item item) {
            return isLoadStation && filterItem != null && item == filterItem && items != null && items.get(item) < itemCapacity;
        }

        public boolean hasReadyBatch() {
            return isLoadStation && filterItem != null && items != null
                && CargoDroneModel.isBatchReady(items.get(filterItem), batchSize);
        }

        public boolean hasSpaceForBatch() {
            return !isLoadStation && filterItem != null && items != null
                && (itemCapacity - items.get(filterItem)) >= CargoDroneModel.clampBatchSize(batchSize);
        }

        @Override
        public void updateTile() {
            super.updateTile();
            if (!isLoadStation && filterItem != null && items != null && items.get(filterItem) > 0) {
                dump(filterItem);
            }
        }

        @Override
        public void write(Writes write) {
            super.write(write);
            write.s(filterItem == null ? -1 : filterItem.id);
        }

        @Override
        public void read(Reads read, byte revision) {
            super.read(read, revision);
            short id = read.s();
            filterItem = id >= 0 ? Vars.content.item(id) : null;
        }
    }
}
