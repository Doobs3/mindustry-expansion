package quintessence.maps.planet;

import arc.graphics.Color;
import arc.math.geom.Vec3;
import arc.struct.Seq;
import arc.struct.StringMap;
import arc.util.noise.Simplex;
import mindustry.Vars;
import mindustry.content.Blocks;
import mindustry.game.Schematic;
import mindustry.game.Schematics;
import mindustry.maps.planet.SerpuloPlanetGenerator;
import mindustry.world.Block;
import mindustry.world.Tile;
import mindustry.world.TileGen;
import quintessence.Balance;
import quintessence.world.Purity;
import quintessence.world.QuintessenceBlocks;
import quintessence.world.QuintessenceEnvironment;

public class AthanorPlanetGenerator extends SerpuloPlanetGenerator {

    public AthanorPlanetGenerator() {
        defaultLoadout = buildCoreLoadout();
    }

    private static Schematic buildCoreLoadout() {
        if(QuintessenceBlocks.coreHearth == null) {
            return null;
        }
        return new Schematic(
            Seq.with(new Schematic.Stile(QuintessenceBlocks.coreHearth, 0, 0, null, (byte)0)),
            StringMap.of("name", "core-hearth"),
            QuintessenceBlocks.coreHearth.size,
            QuintessenceBlocks.coreHearth.size
        );
    }

    public static Block getBlockForBiome(AthanorBiome biome) {
        return switch(biome) {
            case DEEP_BRINE -> QuintessenceEnvironment.deepBrine;
            case SHALLOW_BRINE -> QuintessenceEnvironment.shallowBrine;
            case SALT_FLAT -> QuintessenceEnvironment.saltFlat;
            case ROCK -> QuintessenceEnvironment.athanorRock;
            case CLIFF -> QuintessenceEnvironment.athanorCliff;
        };
    }

    private float sampleHeight(Vec3 position) {
        return AthanorBiome.normalizeSignedNoise(
            Simplex.noise3d(seed, 4, 0.5, 1.2, position.x, position.y, position.z)
        );
    }

    @Override
    public float getHeight(Vec3 position) {
        float h = sampleHeight(position);
        return Math.max(h, 0f) * 0.8f;
    }

    @Override
    public void getColor(Vec3 position, Color toSet) {
        float h = sampleHeight(position);
        AthanorBiome biome = AthanorBiome.forHeight(h);
        Block block = getBlockForBiome(biome);
        if(block != null && block.mapColor != null) {
            toSet.set(block.mapColor);
        } else {
            toSet.set(Color.black);
        }
    }

    @Override
    public void genTile(Vec3 position, TileGen tile) {
        float h = sampleHeight(position);
        AthanorBiome biome = AthanorBiome.forHeight(h);
        if(biome == AthanorBiome.CLIFF) {
            tile.floor = QuintessenceEnvironment.athanorRock;
            tile.block = QuintessenceEnvironment.athanorCliff;
        } else {
            tile.floor = getBlockForBiome(biome);
            tile.block = Blocks.air;
        }
    }

    @Override
    protected void generate() {
        // 1. Assegnazione biomi per tile del settore (Simplex di Arc è in [0, 1], normalizzato a [-1, 1])
        pass((x, y) -> {
            float h = AthanorBiome.normalizeSignedNoise(
                Simplex.noise2d(seed, 4, 0.5, 1.0 / 90.0, x, y)
            );
            AthanorBiome biome = AthanorBiome.forHeight(h);

            if(biome == AthanorBiome.CLIFF) {
                floor = QuintessenceEnvironment.athanorRock;
                block = QuintessenceEnvironment.athanorCliff;
            } else if(biome == AthanorBiome.SALT_FLAT) {
                float sandNoise = Simplex.noise2d(seed + 1, 3, 0.5, 1.0 / 25.0, x, y);
                floor = sandNoise > 0.62f ? Blocks.sand : QuintessenceEnvironment.saltFlat;
                block = Blocks.air;
            } else {
                floor = getBlockForBiome(biome);
                block = Blocks.air;
            }
        });

        median(2);

        final Block[] wallOres = {
            QuintessenceEnvironment.wallOreIron,
            QuintessenceEnvironment.wallOreCopper,
            QuintessenceEnvironment.wallOreBauxite,
            QuintessenceEnvironment.wallOreTitanium
        };
        final Block[][] groundOres = {
            {QuintessenceEnvironment.oreIronPoor, QuintessenceEnvironment.oreIron, QuintessenceEnvironment.oreIronRich},
            {QuintessenceEnvironment.oreCopperPoor, QuintessenceEnvironment.oreCopper, QuintessenceEnvironment.oreCopperRich},
            {QuintessenceEnvironment.oreCoalPoor, QuintessenceEnvironment.oreCoal, QuintessenceEnvironment.oreCoalRich},
            {QuintessenceEnvironment.oreLeadPoor, QuintessenceEnvironment.oreLead, QuintessenceEnvironment.oreLeadRich},
            {QuintessenceEnvironment.oreBauxitePoor, QuintessenceEnvironment.oreBauxite, QuintessenceEnvironment.oreBauxiteRich},
            {QuintessenceEnvironment.oreTitaniumPoor, QuintessenceEnvironment.oreTitanium, QuintessenceEnvironment.oreTitaniumRich},
            {QuintessenceEnvironment.oreUraniumPoor, QuintessenceEnvironment.oreUranium, QuintessenceEnvironment.oreUraniumRich},
            {Blocks.oreScrap, Blocks.oreScrap, Blocks.oreScrap}
        };
        final float[] secondaryOffsets = {-0.02f, -0.02f, -0.01f, 0.00f, 0.01f, 0.02f, 0.04f, 0.02f};
        final int sectorOffset = sector != null ? sector.id * 10 : 0;

        // 2. Filoni minerari, filoni a parete, petrolio e scisti con doppia maschera stile SerpuloPlanetGenerator
        pass((x, y) -> {
            if(block == QuintessenceEnvironment.athanorCliff) {
                for(int i = 0; i < wallOres.length; i++) {
                    float n1 = Simplex.noise2d(seed + 400 + i * 19, 2, 0.7, 1.0 / (36.0 + i * 2.0), x - 4, y + 23 + i * 777);
                    float n2 = Simplex.noise2d(seed + 450 + i * 19, 1, 1.0, 1.0 / (26.0 + i * 3.0), x - 4, y + 23 - i * 777);
                    if(AthanorBiome.isOrePatchMatch(n1, n2, 0.23f + i * 0.008f, 0.37f + i * 0.012f)) {
                        ore = wallOres[i];
                        return;
                    }
                }
                return;
            }

            if(floor == QuintessenceEnvironment.saltFlat && block == Blocks.air) {
                float n1 = Simplex.noise2d(seed + 60, 2, 0.7, 1.0 / 42.0, x - 4, y + 23);
                float n2 = Simplex.noise2d(seed + 61, 1, 1.0, 1.0 / 32.0, x - 4, y - 23);
                if(AthanorBiome.isOrePatchMatch(n1, n2, 0.22f, 0.37f)) {
                    ore = QuintessenceEnvironment.oreMineralSalt;
                }
                return;
            }

            if(floor != QuintessenceEnvironment.athanorRock || block != Blocks.air) return;

            // Bacini superficiali di petrolio grezzo e scisti oleosi T3 (pattern tar di SerpuloPlanetGenerator)
            float oilN1 = Simplex.noise2d(seed + 70, 2, 0.7, 1.0 / 80.0, x - 40, y);
            float oilN2 = Simplex.noise2d(seed + 71, 1, 1.0, 1.0 / 60.0, x, y + sectorOffset);
            if(AthanorBiome.isOrePatchMatch(oilN1, oilN2, 0.25f, 0.41f)) {
                floor = QuintessenceEnvironment.athanorCrudeOil;
                return;
            }
            if(AthanorBiome.isOrePatchMatch(oilN1, oilN2, 0.22f, 0.36f)) {
                floor = QuintessenceEnvironment.athanorOilShale;
                return;
            }

            // Filoni a terra: ferro, rame, carbone, piombo, bauxite, titanio, uranio, rottami
            for(int i = 0; i < groundOres.length; i++) {
                float n1 = Simplex.noise2d(seed + 100 + i * 17, 2, 0.7, 1.0 / (40.0 + i * 2.0), x - 4, y + 23 + i * 999);
                float n2 = Simplex.noise2d(seed + 200 + i * 17, 1, 1.0, 1.0 / (30.0 + i * 4.0), x - 4, y + 23 - i * 999);
                if(AthanorBiome.isOrePatchMatch(n1, n2, 0.22f + i * 0.008f, 0.37f + secondaryOffsets[i])) {
                    if(i == 7) {
                        ore = Blocks.oreScrap;
                    } else {
                        float pN = Simplex.noise2d(seed + 300 + i * 17, 2, 0.5, 1.0 / 50.0, x, y);
                        int p = AthanorBiome.purityForNoise(pN);
                        ore = (p == Purity.RICH) ? groundOres[i][2] :
                              (p == Purity.POOR) ? groundOres[i][0] :
                              groundOres[i][1];
                    }
                    return;
                }
            }
        });

        // 3. Posizionamento Core nel settore iniziale di atterraggio se non presente
        if(sector != null && (sector.id == Balance.ATHANOR_START_SECTOR || !sector.hasBase())) {
            int spawnX = width / 2;
            int spawnY = height / 2;

            // Piattaforma asciutta di raggio 8 per evitare spawn in mezzo alla salamoia o dentro le scogliere
            for(int dx = -8; dx <= 8; dx++) {
                for(int dy = -8; dy <= 8; dy++) {
                    if(dx * dx + dy * dy > 64) continue;
                    Tile t = tiles.get(spawnX + dx, spawnY + dy);
                    if(t == null) continue;
                    if(t.floor() == QuintessenceEnvironment.deepBrine
                        || t.floor() == QuintessenceEnvironment.shallowBrine
                        || t.block() == QuintessenceEnvironment.athanorCliff) {
                        t.setFloor(QuintessenceEnvironment.athanorRock.asFloor());
                        t.setBlock(Blocks.air);
                    }
                }
            }

            for(int dx = -4; dx <= 4; dx++) {
                for(int dy = -4; dy <= 4; dy++) {
                    Tile t = tiles.get(spawnX + dx, spawnY + dy);
                    if(t != null) {
                        t.setFloor(QuintessenceEnvironment.athanorRock.asFloor());
                        t.setBlock(Blocks.air);
                        t.setOverlay(Blocks.air);
                    }
                }
            }

            if(defaultLoadout == null) {
                defaultLoadout = buildCoreLoadout();
            }
            Schematics.placeLaunchLoadout(spawnX, spawnY);
        }

        // 4. Regole Pure Factory per M1
        if(Vars.state != null && Vars.state.rules != null) {
            Vars.state.rules.waves = false;
            Vars.state.rules.hideSpawns = true;
        }
    }
}
