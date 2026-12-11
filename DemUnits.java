package datealive;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

/**
 * What DEM's units have in common: which entities they are (a Bandersnatch, a Nibelcol, an Adeptus), which raid sent one (a tag on
 * it), what its strikes do to a Base Core, and who a defense may shoot at.
 */
public final class DemUnits {
    private DemUnits() {}

    /** The raid a unit belongs to: its player's UUID. */
    public static final String RAID_TAG = "datealive_dem_raid";
    /** PowerIndex lists: Fissure Extractors (the outposts a raid can go for), Territory Shields, turrets. */
    public static final String EXTRACTORS = "extractors", SHIELDS = "shields", TURRETS = "turrets";

    public static boolean isDem(Entity e) {
        return e instanceof BandersnatchEntity || e instanceof NibelcolEntity || e instanceof AdeptusWizardEntity;
    }

    /** What its strikes count as against a core or a shield (DemThreat.strike): 0 Bandersnatch, 1 Nibelcol, 2 Adeptus, 3 named. */
    public static int strikeKind(Entity e) {
        if (e instanceof NibelcolEntity) return 1;
        if (e instanceof AdeptusWizardEntity a) return a.named() != null ? 3 : 2;
        return 0;
    }

    /** How near the target point it must be to strike it: Nibelcol up close, the others from a distance. */
    public static double strikeRange(Entity e) {
        return e instanceof NibelcolEntity ? 3.5 : 14.0;
    }

    public static UUID raidOf(Entity e) {
        String s = e.getPersistentData().getString(RAID_TAG);
        if (s.isEmpty()) return null;
        try {
            return UUID.fromString(s);
        } catch (IllegalArgumentException bad) {
            return null;
        }
    }

    public static void tag(Entity e, UUID player) {
        e.getPersistentData().putString(RAID_TAG, player.toString());
    }

    /** A spirit (her summons aren't monsters, so nothing shoots them anyway): never something a defense shoots. */
    static boolean spiritKind(Entity e) {
        return e instanceof SpiritEntity || e.getPersistentData().getBoolean("is_spirit_ritual");
    }

    /**
     * Whether a turret fires at it: DEM's units always; the AST and other monsters by the rules; never players, spirits, pets or
     * villagers.
     */
    public static boolean turretTarget(Entity e, DemThreat.TurretRules r) {
        if (!(e instanceof LivingEntity l) || !l.isAlive() || e.isRemoved()) return false;
        if (e instanceof Player || e instanceof AbstractVillager || spiritKind(e)) return false;
        if (e instanceof TamableAnimal t && t.isTame()) return false;
        if (isDem(e)) return true;
        if (e instanceof AstSoldierEntity) return r.targetAst();
        return r.targetMonsters() && e instanceof Enemy;
    }

    /** Whether a Territory Shield keeps it out. */
    public static boolean shieldKeepsOut(Entity e, DemThreat.ShieldRules r) {
        if (!(e instanceof LivingEntity) || e instanceof Player || spiritKind(e)) return false;
        if (isDem(e)) return true;
        if (e instanceof AstSoldierEntity) return r.blocksAst();
        return r.blocksMonsters() && e instanceof Enemy;
    }

    /** Whether a shield stops a shot from this shooter (one coming in from outside). */
    public static boolean shieldStopsShot(Entity shooter, DemThreat.ShieldRules r) {
        return shooter != null && shieldKeepsOut(shooter, r);
    }
}
