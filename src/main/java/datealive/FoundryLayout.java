package datealive;

import java.util.ArrayList;
import java.util.List;

/**
 * Where everything is in the Zero-G Foundry's window (docs/33), and what a click there does: plain numbers, so the tests can
 * check that nothing overlaps and every row has its arrows. FoundryScreen draws it. Positions are from the window's top left.
 */
public final class FoundryLayout {
    private FoundryLayout() {}

    public static final int W = 256, H = 252, OUT_X = 228, OUT_Y = 140, PLAYER_X = 48, PLAYER_Y = 172;
    /** The page tabs. */
    public static final int TAB_Y = 4, TAB_H = 12, FAB_X = 8, FAB_W = 60, SUIT_X = 70, SUIT_W = 68, IMPL_X = 140, IMPL_W = 54;
    /** Under both pages: the status line, the power bar, the job's progress. */
    public static final int STATUS_Y = 141, POWER_Y = 151, PROGRESS_Y = 155, BAR_X0 = 8, BAR_X1 = 222;

    // ---------------------------------------------------------------- Fabricate
    public static final int PICK_Y = 18, ARROW = 12, LEFT_X = 8, RIGHT_X = 236, MATS_Y = 56, MAT_ROW = 11, MAKE_X = 180, MAKE_Y = 118, MAKE_W = 56, MAKE_H = 16;

    // ---------------------------------------------------------------- Custom Suit
    public static final int VIEW_X0 = 6, VIEW_Y0 = 18, VIEW_X1 = 86, VIEW_Y1 = 138, INFO_X = 74, INFO_Y = 20, INFO = 9;
    public static final int PIECE_X = 90, PIECE_Y = 18, PIECE_W = 40, PIECE_GAP = 1, PIECE_H = 11;
    public static final int ROW_Y = 30, ROW_H = 10, LABEL_X = 90, PREV_X = 146, NEXT_X = 238, ARROW_S = 9, VALUE_X = 197;
    /** What the piece needs (its parts as icons), then Build and Restyle (the look onto what she wears). */
    public static final int NEEDS_X = 90, NEEDS_Y = 121, NEED_W = 18, BUILD_X = 150, BUILD_Y = 122, BUILD_W = 40, BUILD_H = 14, RESTYLE_X = 194, RESTYLE_W = 44;

    /** A row on the Custom Suit page: a part to pick, a choice of the look, or a colour. */
    public enum Kind { FRAME, REACTOR, CORE, THRUSTERS, OPTION, COLOUR }

    public record Row(Kind kind, CustomSuit.Option option, CustomSuit.Colour colour, int y) {
        public String label() {
            return switch (kind) {
                case FRAME -> "Frame";
                case REACTOR -> "Reactor";
                case CORE -> "Core";
                case THRUSTERS -> "Thrusters";
                case OPTION -> option.title;
                case COLOUR -> colour.title;
            };
        }
    }

    /** The rows for a piece, top to bottom: its parts, its choices, then the three colours. */
    public static List<Row> rows(CustomSuit.Piece piece) {
        List<Row> out = new ArrayList<>();
        out.add(new Row(Kind.FRAME, null, null, 0));
        if (piece == CustomSuit.Piece.SUIT) {
            out.add(new Row(Kind.REACTOR, null, null, 0));
            out.add(new Row(Kind.CORE, null, null, 0));
        }
        if (piece == CustomSuit.Piece.BOOTS) out.add(new Row(Kind.THRUSTERS, null, null, 0));
        for (CustomSuit.Option o : CustomSuit.Option.on(piece)) out.add(new Row(Kind.OPTION, o, null, 0));
        for (CustomSuit.Colour c : CustomSuit.Colour.values()) out.add(new Row(Kind.COLOUR, null, c, 0));
        List<Row> placed = new ArrayList<>();
        for (int i = 0; i < out.size(); i++) {
            Row r = out.get(i);
            placed.add(new Row(r.kind(), r.option(), r.colour(), ROW_Y + i * ROW_H));
        }
        return placed;
    }

    /** What the row says now for this design. */
    public static String value(Row r, CustomSuit.Design d) {
        return switch (r.kind()) {
            case FRAME -> d.frame().title;
            case REACTOR -> d.reactor().title;
            case CORE -> d.core().title;
            case THRUSTERS -> d.thrusters().title;
            case OPTION -> r.option().choices[d.look().choice(r.option())];
            case COLOUR -> CustomSuit.DYES[d.look().dye(r.colour())];
        };
    }

    /** The design with this row stepped by {@code by} (-1 or +1, wrapping round). */
    public static CustomSuit.Design step(Row r, CustomSuit.Design d, int by) {
        return switch (r.kind()) {
            case FRAME -> d.with(CustomSuit.Frame.values()[Math.floorMod(d.frame().ordinal() + by, CustomSuit.Frame.values().length)]);
            case REACTOR -> d.with(CustomSuit.Reactor.values()[Math.floorMod(d.reactor().ordinal() + by, CustomSuit.Reactor.values().length)]);
            case CORE -> d.with(CustomSuit.Core.values()[Math.floorMod(d.core().ordinal() + by, CustomSuit.Core.values().length)]);
            case THRUSTERS -> d.with(CustomSuit.Thrusters.values()[Math.floorMod(d.thrusters().ordinal() + by, CustomSuit.Thrusters.values().length)]);
            case OPTION -> d.with(d.look().step(r.option(), by));
            case COLOUR -> d.with(d.look().step(r.colour(), by));
        };
    }

    static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** What a click on the Custom Suit page does. */
    public sealed interface Click permits PieceTab, Step, Build, Restyle {}
    public record PieceTab(CustomSuit.Piece piece) implements Click {}
    public record Step(Row row, int by) implements Click {}
    public record Build() implements Click {}
    public record Restyle() implements Click {}

    public static Click suitClick(CustomSuit.Piece piece, double mx, double my) {
        for (CustomSuit.Piece p : CustomSuit.Piece.values()) {
            if (in(mx, my, PIECE_X + p.ordinal() * (PIECE_W + PIECE_GAP), PIECE_Y, PIECE_W, PIECE_H)) return new PieceTab(p);
        }
        for (Row r : rows(piece)) {
            if (in(mx, my, PREV_X, r.y(), ARROW_S, ARROW_S)) return new Step(r, -1);
            if (in(mx, my, NEXT_X, r.y(), ARROW_S, ARROW_S)) return new Step(r, 1);
        }
        if (in(mx, my, BUILD_X, BUILD_Y, BUILD_W, BUILD_H)) return new Build();
        if (in(mx, my, RESTYLE_X, BUILD_Y, RESTYLE_W, BUILD_H)) return new Restyle();
        return null;
    }

    /** Fabricate: -1 or +1 for the arrows, 2 for Make, 0 for nothing. */
    public static int fabClick(double mx, double my) {
        if (in(mx, my, LEFT_X, PICK_Y, ARROW, ARROW)) return -1;
        if (in(mx, my, RIGHT_X, PICK_Y, ARROW, ARROW)) return 1;
        if (in(mx, my, MAKE_X, MAKE_Y, MAKE_W, MAKE_H)) return 2;
        return 0;
    }

    /** The tab clicked: 0 Fabricate, 1 Custom Suit, 2 Implants, -1 none. */
    public static int tabClick(double mx, double my) {
        if (in(mx, my, FAB_X, TAB_Y, FAB_W, TAB_H)) return 0;
        if (in(mx, my, SUIT_X, TAB_Y, SUIT_W, TAB_H)) return 1;
        if (in(mx, my, IMPL_X, TAB_Y, IMPL_W, TAB_H)) return 2;
        return -1;
    }
}
