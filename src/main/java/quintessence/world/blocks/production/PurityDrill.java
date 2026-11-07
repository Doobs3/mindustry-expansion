package quintessence.world.blocks.production;

import arc.math.Mathf;
import arc.struct.ObjectFloatMap;
import arc.util.Strings;
import arc.Core;
import mindustry.content.Fx;
import mindustry.type.Item;
import mindustry.world.Tile;
import mindustry.world.blocks.production.Drill;
import quintessence.Balance;
import quintessence.world.Purity;
import quintessence.world.blocks.environment.PurityOreBlock;

public class PurityDrill extends Drill {
    protected final ObjectFloatMap<Item> oreYield = new ObjectFloatMap<>();
    public float returnYield = 0f;

    public PurityDrill(String name) {
        super(name);
        buildType = PurityDrillBuild::new;
    }

    public float getTileYield(Tile tile) {
        if (tile == null) return 0f;
        if (tile.overlay() instanceof PurityOreBlock pob) {
            return Purity.multiplier(pob.purity);
        }
        return Balance.PURITY_NORMAL_MULTIPLIER;
    }

    @Override
    protected void countOre(Tile tile) {
        oreCount.clear();
        itemArray.clear();
        oreYield.clear();

        for (Tile other : tile.getLinkedTilesAs(this, tempTiles)) {
            if (canMine(other)) {
                Item drop = getDrop(other);
                float yield = getTileYield(other);
                oreCount.increment(drop, 0, 1);
                oreYield.put(drop, oreYield.get(drop, 0f) + yield);
            }
        }

        for (Item item : oreCount.keys()) {
            itemArray.add(item);
        }

        itemArray.sort((item1, item2) -> {
            int c = Float.compare(oreYield.get(item1, 0f), oreYield.get(item2, 0f));
            if (c == 0) return Integer.compare(item1.id, item2.id);
            return c;
        });

        if (itemArray.size == 0) {
            returnItem = null;
            returnCount = 0;
            returnYield = 0f;
            return;
        }

        returnItem = itemArray.peek();
        returnCount = oreCount.get(returnItem, 0);
        returnYield = oreYield.get(returnItem, 0f);
    }

    @Override
    public void drawPlace(int x, int y, int rotation, boolean valid) {
        super.drawPlace(x, y, rotation, valid);

        Tile tile = mindustry.Vars.world.tile(x, y);
        if (tile == null) return;

        countOre(tile);
        if (returnItem != null) {
            float speed = 60f / getDrillTime(returnItem) * returnYield;
            drawPlaceText(Core.bundle.format("bar.drillspeed", Strings.autoFixed(speed, 2)), x, y, valid);
        }
    }

    public class PurityDrillBuild extends DrillBuild {
        public float dominantYield = 0f;

        @Override
        public void onProximityUpdate() {
            super.onProximityUpdate();
            dominantYield = returnYield;
        }

        @Override
        public void updateTile() {
            if (timer(timerDump, dumpTime / timeScale)) {
                dump(dominantItem != null && items.has(dominantItem) ? dominantItem : null);
            }

            if (dominantItem == null) {
                return;
            }

            timeDrilled += warmup * delta();

            float delay = getDrillTime(dominantItem);

            if (items.total() < itemCapacity && dominantItems > 0 && efficiency > 0) {
                float speed = Mathf.lerp(1f, liquidBoostIntensity, optionalEfficiency) * efficiency;
                lastDrillSpeed = (speed * dominantYield * warmup) / delay;
                warmup = Mathf.approachDelta(warmup, speed, warmupSpeed);
                progress += delta() * dominantYield * warmup * speed;
            } else {
                warmup = Mathf.approachDelta(warmup, 0f, warmupSpeed);
                lastDrillSpeed = 0f;
            }

            if (dominantItems > 0 && efficiency > 0 && warmup > 0f && (drillEffect != Fx.none || updateEffect != Fx.none)) {
                if (Mathf.chanceDelta(updateEffectChance * warmup)) {
                    updateEffect.at(x + Mathf.range(size * 2f), y + Mathf.range(size * 2f));
                }

                if (drillEffect != Fx.none && Mathf.chanceDelta(drillEffectChance * warmup)) {
                    drillEffect.at(x + Mathf.range(drillEffectRnd), y + Mathf.range(drillEffectRnd), dominantItem.color);
                }
            }

            if (progress >= delay) {
                items.add(dominantItem, 1);
                progress %= delay;
            }
        }
    }
}

