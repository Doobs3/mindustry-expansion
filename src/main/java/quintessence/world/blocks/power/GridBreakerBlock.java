package quintessence.world.blocks.power;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.scene.ui.layout.Table;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.gen.Building;
import mindustry.graphics.Pal;
import mindustry.ui.Bar;
import mindustry.ui.Styles;
import mindustry.world.blocks.power.PowerBlock;
import mindustry.world.blocks.power.PowerGraph;
import quintessence.Balance;
import quintessence.world.power.GridDynamicController;
import quintessence.world.power.GridFrequencyModel;

/**
 * Sezionatore automatico di rete direzionale (1x1, §5.1, §5.4).
 * Separa il carico industriale a valle ({@code front()}) quando la frequenza sul lato sorgente
 * ({@code back()}) scende sotto la soglia impostata, salvando il black-start.
 */
public class GridBreakerBlock extends PowerBlock {
    private static final int[] THRESHOLD_PRESETS = {75, 80, 85, 90};

    public GridBreakerBlock(String name) {
        super(name);
        rotate = true;
        update = true;
        solid = true;
        insulated = true;
        hasPower = true;
        conductivePower = true;
        connectedPower = false;
        configurable = true;
        saveConfig = true;
        buildType = GridBreakerBuild::new;

        config(Integer.class, (GridBreakerBuild build, Integer packed) -> build.applyPackedConfig(packed));
    }

    @Override
    public void setBars() {
        super.setBars();
        addBar("quintessence-frequency", GridDynamicController::createFrequencyBar);
        addBar("quintessence-breaker-state", (GridBreakerBuild build) -> new Bar(
            () -> build.isCircuitOpen()
                ? (build.manualOpen ? Core.bundle.get("quintessence.ui.breaker.manual-open", "OPEN (MANUAL)") : Core.bundle.get("quintessence.ui.breaker.tripped", "TRIPPED"))
                : Core.bundle.get("quintessence.ui.breaker.closed", "CLOSED"),
            () -> build.isCircuitOpen() ? Pal.remove : Pal.heal,
            () -> build.isCircuitOpen() ? 0.0f : 1.0f
        ));
    }

    public class GridBreakerBuild extends Building {
        public int tripThresholdPercent = Balance.BREAKER_DEFAULT_TRIP_PERCENT;
        public boolean autoReclose = true;
        public boolean manualOpen = false;
        public boolean tripped = false;
        public float recloseTimer = 0.0f;

        public boolean isCircuitOpen() {
            return tripped || manualOpen;
        }

        @Override
        public boolean conductsTo(Building other) {
            if (other == null || other.team != team || other.block == null || !other.block.hasPower) {
                return false;
            }
            if (other == back()) {
                return true;
            }
            return !isCircuitOpen() && other == front();
        }

        @Override
        public void updateTile() {
            super.updateTile();
            if (power == null || power.graph == null) {
                return;
            }

            GridDynamicController.ensureUpdated(power.graph);
            float sourceFreq = GridDynamicController.getFrequency(power.graph);

            if (manualOpen) {
                if (!tripped) {
                    tripCircuit();
                }
                return;
            }

            if (!tripped) {
                float threshold = tripThresholdPercent / 100.0f;
                if (GridFrequencyModel.shouldBreakerTrip(sourceFreq, threshold)) {
                    tripCircuit();
                }
            } else if (autoReclose) {
                if (GridFrequencyModel.shouldBreakerReclose(sourceFreq, Balance.BREAKER_RECLOSE_FREQUENCY)) {
                    recloseTimer += delta() / 60.0f;
                    if (recloseTimer >= Balance.BREAKER_RECLOSE_DELAY_SECONDS) {
                        recloseCircuit();
                    }
                } else {
                    recloseTimer = 0.0f;
                }
            }
        }

        /**
         * Forza lo scatto immediato del sezionatore da un guasto esterno ad alta energia
         * (es. quench termomagnetico del Reattore a Fusione T5, §5.2).
         */
        public void tripFromExternalFault() {
            tripCircuit();
        }

        private void tripCircuit() {
            if (tripped) {
                return;
            }
            if (power != null && power.graph != null) {
                // Rimuove prima di impostare tripped=true così PowerGraph separa back() e front()
                power.graph.remove(this);
            }
            tripped = true;
            recloseTimer = 0.0f;
            if (power != null) {
                new PowerGraph().add(this);
                updatePowerGraph();
            }
        }

        private void recloseCircuit() {
            if (!tripped) {
                return;
            }
            tripped = false;
            recloseTimer = 0.0f;
            updatePowerGraph();
        }

        @Override
        public void draw() {
            Draw.rect(region, x, y, rotdeg());
            Color indicator = manualOpen ? Pal.accent : (tripped ? Pal.remove : Pal.heal);
            Draw.color(indicator);
            Fill.square(x, y, 2.0f);
            Draw.color();
        }

        @Override
        public void buildConfiguration(Table table) {
            table.background(Styles.black6);
            table.margin(6f);

            Table thresholds = new Table();
            for (int preset : THRESHOLD_PRESETS) {
                int p = preset;
                thresholds.button(p + "%", Styles.flatTogglet, () -> {
                    configure(packConfig(p, autoReclose, manualOpen));
                }).checked(t -> tripThresholdPercent == p).size(48f, 36f).pad(2f);
            }
            table.add(thresholds).row();

            table.button(
                "",
                Styles.flatTogglet,
                () -> configure(packConfig(tripThresholdPercent, !autoReclose, manualOpen))
            ).update(b -> b.setText(autoReclose
                ? Core.bundle.get("quintessence.ui.breaker.auto-on", "Auto-Reclose: ON")
                : Core.bundle.get("quintessence.ui.breaker.auto-off", "Auto-Reclose: OFF")
            )).checked(t -> autoReclose).size(196f, 36f).padTop(4f).row();

            table.button(
                "",
                Styles.flatTogglet,
                () -> {
                    if (manualOpen || tripped) {
                        configure(packConfig(tripThresholdPercent, autoReclose, false));
                    } else {
                        configure(packConfig(tripThresholdPercent, autoReclose, true));
                    }
                }
            ).update(b -> b.setText(isCircuitOpen()
                ? Core.bundle.get("quintessence.ui.breaker.close-cmd", "Close Circuit")
                : Core.bundle.get("quintessence.ui.breaker.open-cmd", "Open Circuit")
            )).checked(t -> isCircuitOpen()).size(196f, 36f).padTop(4f);
        }

        public void applyPackedConfig(int packed) {
            tripThresholdPercent = GridFrequencyModel.clampThresholdPercent(packed & 0xFF);
            autoReclose = (packed & 0x100) != 0;
            boolean wantManualOpen = (packed & 0x200) != 0;
            manualOpen = wantManualOpen;
            if (wantManualOpen) {
                tripCircuit();
            } else if (tripped) {
                recloseCircuit();
            }
        }

        @Override
        public Integer config() {
            return packConfig(tripThresholdPercent, autoReclose, manualOpen);
        }

        private int packConfig(int threshold, boolean auto, boolean manual) {
            int clamped = GridFrequencyModel.clampThresholdPercent(threshold);
            return (clamped & 0xFF) | (auto ? 0x100 : 0) | (manual ? 0x200 : 0);
        }

        @Override
        public byte version() {
            return 1;
        }

        @Override
        public void write(Writes write) {
            super.write(write);
            write.bool(tripped);
            write.bool(manualOpen);
            write.bool(autoReclose);
            write.i(tripThresholdPercent);
            write.f(recloseTimer);
        }

        @Override
        public void read(Reads read, byte revision) {
            super.read(read, revision);
            if (revision >= 1) {
                tripped = read.bool();
                manualOpen = read.bool();
                autoReclose = read.bool();
                tripThresholdPercent = GridFrequencyModel.clampThresholdPercent(read.i());
                recloseTimer = read.f();
            }
        }
    }
}
