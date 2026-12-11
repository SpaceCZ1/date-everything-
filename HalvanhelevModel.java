package datealive;

import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

/**
 * Halvanhelev's GeckoLib model ({@code geo/entity/halvanhelev.geo.json}): the ten pieces of Sandalphon's throne and the giant
 * sword's grip, moved every frame from the timeline ({@link Halvanhelev}): the throne rises behind you, shakes and bursts, its
 * pieces tumble up into the sword, and the sword leans back and comes down. (The crest's gem hums by itself, from
 * {@code animations/entity/halvanhelev.animation.json}.) The sword itself is Sandalphon's own model, drawn at its grip by
 * {@link HalvanhelevRenderer}. CLIENT ONLY.
 */
public class HalvanhelevModel extends DefaultedEntityGeoModel<HalvanhelevEntity> {
    public HalvanhelevModel() {
        super(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "halvanhelev"));
    }

    @Override
    public void setCustomAnimations(HalvanhelevEntity entity, long instanceId, AnimationState<HalvanhelevEntity> state) {
        super.setCustomAnimations(entity, instanceId, state);
        double t = entity.tickCount + state.getPartialTick();
        for (int i = 0; i < Halvanhelev.PIECES; i++) {
            int piece = i;
            getBone(pieceBone(i)).ifPresent(b -> placePiece(b, piece, t));
        }
        getBone(SWORD_BONE).ifPresent(b -> b.setRotX(Halvanhelev.swordTurn(t)));
    }

    /** The sword's bone: at its grip, turned with it. */
    static final String SWORD_BONE = "sword";

    static String pieceBone(int i) {
        return "piece" + i;
    }

    /** Puts throne piece {@code i} where the timeline has it at tick {@code t}, turned and sized. */
    static void placePiece(GeoBone b, int piece, double t) {
        float s = (float) Halvanhelev.pieceScale(piece, t);
        b.setHidden(s <= 0);
        float[] p = Halvanhelev.bonePosition(Halvanhelev.piece(piece, t));
        b.setPosX(p[0]);
        b.setPosY(p[1]);
        b.setPosZ(p[2]);
        double spin = Math.toRadians(Halvanhelev.pieceSpin(piece, t));
        b.setRotY((float) spin);
        b.setRotX((float) (spin * 0.7));
        b.setScaleX(s);
        b.setScaleY(s);
        b.setScaleZ(s);
    }
}
