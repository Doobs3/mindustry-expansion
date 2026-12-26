package quintessence.world.power;

import arc.graphics.Color;
import arc.struct.IntMap;
import arc.struct.IntSeq;
import arc.struct.IntSet;
import arc.struct.Seq;
import arc.util.Time;
import mindustry.gen.Building;
import mindustry.graphics.Pal;
import mindustry.ui.Bar;
import mindustry.world.blocks.power.PowerGraph;
import quintessence.Balance;
import quintessence.world.blocks.power.DumpLoadBlock;
import quintessence.world.blocks.power.FlywheelBlock;
import quintessence.world.blocks.power.GridBreakerBlock;

/**
 * Coordinatore runtime della frequenza di rete per ciascun {@link PowerGraph}.
 * Aggiorna lo stato di frequenza al più una volta per tick di simulazione per grafo
 * e applica gli effetti reali di brownout (<80%) e sovrafrequenza (>115%).
 */
public final class GridDynamicController {
    private static final IntMap<GridState> states = new IntMap<>();
    private static final IntSeq pruneKeys = new IntSeq();
    private static final IntSet seenBuildings = new IntSet();
    private static final Seq<Building> overfreqTargets = new Seq<>();
    private static float lastPruneTime = -1000.0f;

    private GridDynamicController() {
    }

    public static final class GridState {
        public float frequency = Balance.GRID_NOMINAL_FREQUENCY;
        public float lastUpdateTime = -1.0f;
        public int activeFlywheels;
        public float chemicalBatteryStored;
        public float chemicalBatteryCapacity;
        public float producedKw;
        public float neededKw;
        public PowerGraph graphRef;
    }

    public static GridState ensureUpdated(PowerGraph graph) {
        if (graph == null) {
            return new GridState();
        }

        int id = graph.getID();
        GridState state = states.get(id);
        if (state == null) {
            state = new GridState();
            state.graphRef = graph;
            states.put(id, state);
        }

        float now = Time.time;
        if (Math.abs(now - state.lastUpdateTime) < 1e-4f) {
            return state;
        }
        state.lastUpdateTime = now;
        state.graphRef = graph;

        int flywheels = 0;
        float chemStored = 0.0f;
        float chemCapacity = 0.0f;

        for (int i = 0; i < graph.batteries.size; i++) {
            Building b = graph.batteries.items[i];
            if (b == null || !b.enabled || b.block == null || b.block.consPower == null || b.power == null) {
                continue;
            }
            if (b instanceof FlywheelBlock.FlywheelBuild) {
                flywheels++;
            } else {
                float cap = b.block.consPower.capacity;
                chemCapacity += cap;
                chemStored += b.power.status * cap;
            }
        }

        float delta = Math.max(Time.delta, 0.001f);
        float producedKw = (graph.getPowerProduced() / delta) * Balance.POWER_UNIT_KW_RATIO;
        float neededKw = (graph.getPowerNeeded() / delta) * Balance.POWER_UNIT_KW_RATIO;
        float dtSeconds = delta / 60.0f;

        state.activeFlywheels = flywheels;
        state.chemicalBatteryStored = chemStored;
        state.chemicalBatteryCapacity = chemCapacity;
        state.producedKw = producedKw;
        state.neededKw = neededKw;
        state.frequency = GridFrequencyModel.step(
            state.frequency,
            producedKw,
            neededKw,
            chemStored,
            chemCapacity,
            flywheels,
            dtSeconds
        );

        applyGridEffects(graph, state.frequency, dtSeconds);

        pruneIfNeeded(now);
        return state;
    }

    private static boolean isGridProtectionBlock(Building b) {
        return b instanceof GridBreakerBlock.GridBreakerBuild || b instanceof DumpLoadBlock.DumpLoadBuild;
    }

    private static void applyGridEffects(PowerGraph graph, float frequency, float dtSeconds) {
        if (GridFrequencyModel.isBrownout(frequency)) {
            float brownoutScale = GridFrequencyModel.computeBrownoutTimeScale(frequency);
            for (int i = 0; i < graph.consumers.size; i++) {
                Building b = graph.consumers.items[i];
                if (b == null || b.dead() || isGridProtectionBlock(b)) {
                    continue;
                }
                b.applySlowdown(brownoutScale, 2.0f);
            }
        } else if (GridFrequencyModel.isOverfrequency(frequency)) {
            float damage = GridFrequencyModel.computeOverfrequencyDamagePerSec(frequency) * dtSeconds;
            if (damage <= 0.0f) {
                return;
            }
            seenBuildings.clear();
            overfreqTargets.clear();
            collectOverfreqTargets(graph.producers);
            collectOverfreqTargets(graph.consumers);
            for (int i = 0; i < overfreqTargets.size; i++) {
                Building b = overfreqTargets.items[i];
                if (b != null && !b.dead()) {
                    b.damage(damage);
                }
            }
            overfreqTargets.clear();
        }
    }

    private static void collectOverfreqTargets(Seq<Building> buildings) {
        for (int i = 0; i < buildings.size; i++) {
            Building b = buildings.items[i];
            if (b == null || b.dead() || isGridProtectionBlock(b)) {
                continue;
            }
            if (seenBuildings.add(b.id)) {
                overfreqTargets.add(b);
            }
        }
    }

    public static float getFrequency(PowerGraph graph) {
        if (graph == null) {
            return Balance.GRID_NOMINAL_FREQUENCY;
        }
        GridState state = states.get(graph.getID());
        return state != null ? state.frequency : Balance.GRID_NOMINAL_FREQUENCY;
    }

    public static Color frequencyColor(float frequency) {
        if (GridFrequencyModel.isBrownout(frequency) || GridFrequencyModel.isOverfrequency(frequency)) {
            return Pal.remove;
        }
        if (frequency < 0.90f || frequency > 1.08f) {
            return Pal.accent;
        }
        return Pal.heal;
    }

    public static Bar createFrequencyBar(Building build) {
        return new Bar(
            () -> {
                float freq = build != null && build.power != null
                    ? getFrequency(build.power.graph)
                    : Balance.GRID_NOMINAL_FREQUENCY;
                return Math.round(freq * 100.0f) + "% Hz";
            },
            () -> {
                float freq = build != null && build.power != null
                    ? getFrequency(build.power.graph)
                    : Balance.GRID_NOMINAL_FREQUENCY;
                return frequencyColor(freq);
            },
            () -> {
                float freq = build != null && build.power != null
                    ? getFrequency(build.power.graph)
                    : Balance.GRID_NOMINAL_FREQUENCY;
                return Math.min(1.0f, freq / Balance.GRID_MAX_FREQUENCY);
            }
        );
    }

    private static void pruneIfNeeded(float now) {
        if (Math.abs(now - lastPruneTime) < 300.0f) {
            return;
        }
        lastPruneTime = now;
        pruneKeys.clear();
        for (IntMap.Entry<GridState> entry : states.entries()) {
            GridState s = entry.value;
            if (s == null || s.graphRef == null || s.graphRef.all.isEmpty()) {
                pruneKeys.add(entry.key);
            }
        }
        for (int i = 0; i < pruneKeys.size; i++) {
            states.remove(pruneKeys.get(i));
        }
    }
}
