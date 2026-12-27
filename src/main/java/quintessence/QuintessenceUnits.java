package quintessence;

import mindustry.content.Fx;
import mindustry.entities.bullet.BasicBulletType;
import mindustry.gen.MechUnit;
import mindustry.gen.UnitEntity;
import mindustry.gen.UnitWaterMove;
import mindustry.type.UnitType;
import mindustry.type.Weapon;

/**
 * Registrazione delle unità custom di Milestone M4 (Droni Cargo T4, Chiatta Cisterna,
 * Unità Hazmat schermata e Blindato Balistico T4).
 */
public final class QuintessenceUnits {
    private QuintessenceUnits() {
    }

    public static UnitType cargoDroneT4;
    public static UnitType tankerBarge;
    public static UnitType hazmatUnit;
    public static UnitType ballisticTankT4;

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
    }
}
