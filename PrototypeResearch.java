package datealive;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * A player's prototype research in the game: what she has worked out (Prototypes.Research, kept on her and synced to her
 * game, so her Workshop window knows), the world's hidden codes (from its seed: the server's alone), and the rules.
 * Gamerule prototypeResearch false: every part is known from the start.
 */
public final class PrototypeResearch {
    private PrototypeResearch() {}

    public static Prototypes.Research of(Player p) {
        return Prototypes.Research.parse(p.getData(DateALiveMod.PROTO_RESEARCH));
    }

    public static void save(Player p, Prototypes.Research r) {
        p.setData(DateALiveMod.PROTO_RESEARCH, r.format());
    }

    /** Whether parts have to be researched in this world (on when there's no world to ask). */
    public static boolean enabled(Level level) {
        return level == null || level.getGameRules().getBoolean(DateALiveMod.PROTOTYPE_RESEARCH_RULE);
    }

    public static boolean known(Player p, Prototypes.Part part) {
        return part.basic || !enabled(p.level()) || of(p).solved(part);
    }

    /** Whether she knows every part of a design. */
    public static boolean known(Player p, Prototypes.Design d) {
        if (d == null) return false;
        if (!enabled(p.level())) return true;
        Prototypes.Research r = of(p);
        for (Prototypes.Part part : d.parts()) if (!r.solved(part)) return false;
        return true;
    }

    public static Prototypes.CodeRules codeRules() {
        return DateALiveConfig.codeRules();
    }

    /** The part's code in this world. */
    public static int[] secret(ServerLevel level, Prototypes.Part part) {
        return Prototypes.secret(level.getSeed(), part, codeRules());
    }

    /** The seed the codes come from (the same in every dimension). */
    public static long worldSeed(ServerLevel level) {
        return level.getSeed();
    }

    /**
     * A test of a guess at a part's code (the Workshop has checked and paid for it). Returns {exact, partial}; when it's right
     * the part is hers.
     */
    public static int[] test(ServerPlayer p, Prototypes.Part part, int[] guess) {
        Prototypes.CodeRules r = codeRules();
        int[] fb = Prototypes.feedback(guess, secret(p.serverLevel(), part));
        Prototypes.Research research = of(p);
        boolean right = research.record(part, guess, fb, r.history(), r.length());
        save(p, research);
        if (right) solved(p, part, research);
        else p.displayClientMessage(Component.literal("§b[Workshop] " + Prototypes.letters(guess) + ": §f" + fb[0] + " §7in the right place, §f" + fb[1]
                + " §7in the wrong place."), true);
        return fb;
    }

    /** She worked a part out (a right guess, or a Prototype Schematic). */
    public static void learn(ServerPlayer p, Prototypes.Part part) {
        Prototypes.Research research = of(p);
        if (research.solved(part)) return;
        research.learn(part);
        save(p, research);
        solved(p, part, research);
    }

    static void solved(ServerPlayer p, Prototypes.Part part, Prototypes.Research research) {
        p.displayClientMessage(Component.literal("§a[Workshop] Worked out: " + part.title + "! §7You can build with it now."), false);
        p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.3F);
        ModAdvancements.award(p, "prototype_research");
        if (research.solvedCount() >= Prototypes.techs().size()) ModAdvancements.award(p, "prototype_research_all");
    }
}
