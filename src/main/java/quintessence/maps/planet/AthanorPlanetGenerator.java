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
        return Simplex.noise3d(seed, 4, 0.5, 1.2, position.x, position.y, position.z);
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
        // 1. Assegnazione biomi per tile del settore
        pass((x, y) -> {
            float h = Simplex.noise2d(seed, 4, 0.5, 1.0 / 60.0, x, y);
            AthanorBiome biome = AthanorBiome.forHeight(h);

            if(biome == AthanorBiome.CLIFF) {
                floor = QuintessenceEnvironment.athanorRock;
                block = QuintessenceEnvironment.athanorCliff;
            } else if(biome == AthanorBiome.SALT_FLAT) {
                float sandNoise = Simplex.noise2d(seed + 1, 3, 0.5, 1.0 / 25.0, x, y);
                floor = sandNoise > 0.35f ? Blocks.sand : QuintessenceEnvironment.saltFlat;
                block = Blocks.air;
            } else {
                floor = getBlockForBiome(biome);
                block = Blocks.air;
            }
        });

        median(2);

        // 2. Filoni minerari con distribuzione pesata della purezza, filoni a parete e Scrap
        pass((x, y) -> {
            if(block == QuintessenceEnvironment.athanorCliff) {
                float wallIronN = Simplex.noise2d(seed + 40, 3, 0.6, 1.0 / 24.0, x, y);
                float wallCopperN = Simplex.noise2d(seed + 41, 3, 0.6, 1.0 / 24.0, x, y);
                float wallBauxiteN = Simplex.noise2d(seed + 42, 3, 0.6, 1.0 / 24.0, x, y);
                float wallTitaniumN = Simplex.noise2d(seed + 43, 3, 0.6, 1.0 / 26.0, x, y);
                AthanorBiome.WallOreType wallOre = AthanorBiome.wallOreForNoise(wallIronN, wallCopperN, wallBauxiteN, wallTitaniumN);
                if(wallOre == AthanorBiome.WallOreType.IRON) {
                    ore = QuintessenceEnvironment.wallOreIron;
                } else if(wallOre == AthanorBiome.WallOreType.COPPER) {
                    ore = QuintessenceEnvironment.wallOreCopper;
                } else if(wallOre == AthanorBiome.WallOreType.BAUXITE) {
                    ore = QuintessenceEnvironment.wallOreBauxite;
                } else if(wallOre == AthanorBiome.WallOreType.TITANIUM) {
                    ore = QuintessenceEnvironment.wallOreTitanium;
                }
                return;
            }

            if(floor == QuintessenceEnvironment.saltFlat && block == Blocks.air) {
                float saltOreN = Simplex.noise2d(seed + 60, 3, 0.6, 1.0 / 28.0, x, y);
                if(AthanorBiome.isSaltFlatOreNoise(saltOreN)) {
                    ore = QuintessenceEnvironment.oreMineralSalt;
                }
                return;
            }

            if(floor != QuintessenceEnvironment.athanorRock || block != Blocks.air) return;

            // Bacini superficiali di petrolio grezzo e scisti oleosi T3
            float oilN = Simplex.noise2d(seed + 70, 3, 0.55, 1.0 / 34.0, x, y);
            if(AthanorBiome.isCrudeOilPoolNoise(oilN)) {
                floor = QuintessenceEnvironment.athanorCrudeOil;
                return;
            }
            if(AthanorBiome.isOilShaleNoise(oilN)) {
                floor = QuintessenceEnvironment.athanorOilShale;
                return;
            }

            // Ferro
            float ironN = Simplex.noise2d(seed + 10, 3, 0.6, 1.0 / 22.0, x, y);
            if(ironN > Balance.ATHANOR_ORE_IRON_THRESHOLD) {
                float pN = (Simplex.noise2d(seed + 11, 2, 0.5, 1.0 / 50.0, x, y) + 1f) * 0.5f;
                int p = AthanorBiome.purityForNoise(pN);
                ore = (p == Purity.RICH) ? QuintessenceEnvironment.oreIronRich :
                      (p == Purity.POOR) ? QuintessenceEnvironment.oreIronPoor :
                      QuintessenceEnvironment.oreIron;
                return;
            }

            // Rame
            float copperN = Simplex.noise2d(seed + 20, 3, 0.6, 1.0 / 22.0, x, y);
            if(copperN > Balance.ATHANOR_ORE_COPPER_THRESHOLD) {
                float pN = (Simplex.noise2d(seed + 21, 2, 0.5, 1.0 / 50.0, x, y) + 1f) * 0.5f;
                int p = AthanorBiome.purityForNoise(pN);
                ore = (p == Purity.RICH) ? QuintessenceEnvironment.oreCopperRich :
                      (p == Purity.POOR) ? QuintessenceEnvironment.oreCopperPoor :
                      QuintessenceEnvironment.oreCopper;
                return;
            }

            // Carbone
            float coalN = Simplex.noise2d(seed + 30, 3, 0.6, 1.0 / 22.0, x, y);
            if(coalN > Balance.ATHANOR_ORE_COAL_THRESHOLD) {
                float pN = (Simplex.noise2d(seed + 31, 2, 0.5, 1.0 / 50.0, x, y) + 1f) * 0.5f;
                int p = AthanorBiome.purityForNoise(pN);
                ore = (p == Purity.RICH) ? QuintessenceEnvironment.oreCoalRich :
                      (p == Purity.POOR) ? QuintessenceEnvironment.oreCoalPoor :
                      QuintessenceEnvironment.oreCoal;
                return;
            }

            // Bauxite T3
            float bauxiteN = Simplex.noise2d(seed + 80, 3, 0.6, 1.0 / 24.0, x, y);
            if(AthanorBiome.isBauxiteOreNoise(bauxiteN)) {
                float pN = (Simplex.noise2d(seed + 81, 2, 0.5, 1.0 / 50.0, x, y) + 1f) * 0.5f;
                int p = AthanorBiome.purityForNoise(pN);
                ore = (p == Purity.RICH) ? QuintessenceEnvironment.oreBauxiteRich :
                      (p == Purity.POOR) ? QuintessenceEnvironment.oreBauxitePoor :
                      QuintessenceEnvironment.oreBauxite;
                return;
            }

            // Piombo T3
            float leadN = Simplex.noise2d(seed + 90, 3, 0.6, 1.0 / 24.0, x, y);
            if(AthanorBiome.isLeadOreNoise(leadN)) {
                float pN = (Simplex.noise2d(seed + 91, 2, 0.5, 1.0 / 50.0, x, y) + 1f) * 0.5f;
                int p = AthanorBiome.purityForNoise(pN);
                ore = (p == Purity.RICH) ? QuintessenceEnvironment.oreLeadRich :
                      (p == Purity.POOR) ? QuintessenceEnvironment.oreLeadPoor :
                      QuintessenceEnvironment.oreLead;
                return;
            }

            // Titanio T4
            float titaniumN = Simplex.noise2d(seed + 100, 3, 0.6, 1.0 / 26.0, x, y);
            if(AthanorBiome.isTitaniumOreNoise(titaniumN)) {
                float pN = (Simplex.noise2d(seed + 101, 2, 0.5, 1.0 / 50.0, x, y) + 1f) * 0.5f;
                int p = AthanorBiome.purityForNoise(pN);
                ore = (p == Purity.RICH) ? QuintessenceEnvironment.oreTitaniumRich :
                      (p == Purity.POOR) ? QuintessenceEnvironment.oreTitaniumPoor :
                      QuintessenceEnvironment.oreTitanium;
                return;
            }

            // Uranio T4
            float uraniumN = Simplex.noise2d(seed + 110, 3, 0.6, 1.0 / 30.0, x, y);
            if(AthanorBiome.isUraniumOreNoise(uraniumN)) {
                float pN = (Simplex.noise2d(seed + 111, 2, 0.5, 1.0 / 50.0, x, y) + 1f) * 0.5f;
                int p = AthanorBiome.purityForNoise(pN);
                ore = (p == Purity.RICH) ? QuintessenceEnvironment.oreUraniumRich :
                      (p == Purity.POOR) ? QuintessenceEnvironment.oreUraniumPoor :
                      QuintessenceEnvironment.oreUranium;
                return;
            }

            // Rottami (Scrap) per scrapSeparator (§9.1, §2)
            float scrapN = Simplex.noise2d(seed + 50, 3, 0.6, 1.0 / 20.0, x, y);
            if(AthanorBiome.isScrapOreNoise(scrapN)) {
                ore = Blocks.oreScrap;
            }
        });

        // 3. Posizionamento Core nel settore iniziale di atterraggio se non presente
        if(sector != null && (sector.id == Balance.ATHANOR_START_SECTOR || !sector.hasBase())) {
            int spawnX = width / 2;
            int spawnY = height / 2;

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
