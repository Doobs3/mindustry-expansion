package quintessence;

import mindustry.content.Fx;
import mindustry.entities.bullet.BasicBulletType;
import mindustry.entities.bullet.LaserBulletType;
import mindustry.gen.MechUnit;
import mindustry.gen.UnitEntity;
import mindustry.gen.UnitWaterMove;
import mindustry.graphics.Pal;
import mindustry.type.UnitType;
import mindustry.type.Weapon;

/**
 * Registrazione delle unità custom di Milestone M4 e M5 (Droni Cargo T4, Chiatta Cisterna,
 * Unità Hazmat schermata, Blindato Balistico T4 e Colosso Plasma T5).
 */
public final class QuintessenceUnits {
    private QuintessenceUnits() {
    }

    public static UnitType cargoDroneT4;
    public static UnitType tankerBarge;
    public static UnitType hazmatUnit;
    public static UnitType ballisticTankT4;
    public static UnitType plasmaColossusT5;

    public static void load() {
        cargoDroneT4 = new UnitType("cargo-drone-t4") {{
            constructor = UnitEntity::create;
            flying = true;
            speed = Balance.CARGO_DRONE_BASE_SPEED;
            accel = 0.08f;
            drag = 0.04f;
            hitSize = 14f;
            health = Balance.CARGO_DRONE_HEALTH;
            itemCapacity = Balance.CARGO_DRONE_DEFAULT_BATCH;
            isEnemy = false;
            playerControllable = false;
            logicControllable = false;
            useUnitCap = false;
            allowedInPayloads = false;
        }};

        tankerBarge = new UnitType("tanker-barge") {{
            constructor = UnitWaterMove::create;
            flying = false;
            naval = true;
            speed = Balance.TANKER_BARGE_SPEED;
            hitSize = 20f;
            health = Balance.TANKER_BARGE_HEALTH;
            rotateSpeed = 2.0f;
            accel = 0.05f;
            drag = 0.06f;
            isEnemy = false;
            playerControllable = false;
            logicControllable = false;
            useUnitCap = false;
            allowedInPayloads = false;
        }};

        hazmatUnit = new UnitType("hazmat-unit") {{
            constructor = UnitEntity::create;
            flying = true;
            speed = Balance.HAZMAT_UNIT_SPEED;
            accel = 0.08f;
            drag = 0.05f;
            hitSize = 12f;
            health = Balance.HAZMAT_UNIT_HEALTH;
            isEnemy = false;
            useUnitCap = false;
            allowedInPayloads = false;
        }};

        ballisticTankT4 = new UnitType("ballistic-tank-t4") {{
            constructor = MechUnit::create;
            flying = false;
            speed = Balance.BALLISTIC_TANK_T4_SPEED;
            hitSize = 24f;
            health = Balance.BALLISTIC_TANK_T4_HEALTH;
            armor = 12f;
            weapons.add(new Weapon("quintessence-ballistic-cannon") {{
                reload = 42f;
                x = 0f;
                y = 6f;
                mirror = false;
                bullet = new BasicBulletType(8f, 65f) {{
                    lifetime = 32f;
                    width = 10f;
                    height = 16f;
                    hitEffect = Fx.blastExplosion;
                }};
            }});
        }};

        plasmaColossusT5 = new UnitType("plasma-colossus-t5") {{
            constructor = MechUnit::create;
            flying = false;
            speed = Balance.PLASMA_COLOSSUS_T5_SPEED;
            hitSize = 36f;
            health = Balance.PLASMA_COLOSSUS_T5_HEALTH;
            armor = Balance.PLASMA_COLOSSUS_T5_ARMOR;
            weapons.add(new Weapon("quintessence-directed-beam") {{
                reload = 75f;
                x = 0f;
                y = 10f;
                mirror = false;
                bullet = new LaserBulletType(360f) {{
                    length = 280f;
                    width = 24f;
                    lifetime = 26f;
                    colors = new arc.graphics.Color[]{Pal.lancerLaser.cpy().a(0.45f), Pal.lancerLaser, arc.graphics.Color.white};
                    hitEffect = Fx.hitLancer;
                }};
            }});
        }};
    }
}
