package datealive;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.ArrayList;
import java.util.List;

/**
 * The power blocks' window (PowerMenu), laid out for each Kind: bars for power, heat, pressure and water; the numbers; the
 * buttons; and a status line (two lines at most) saying what's in the way. Drawn with plain fills, like the mod's other windows.
 */
public class PowerScreen extends AbstractContainerScreen<PowerMenu> {
    public static final int TEXT = 0x404040, GOOD = 0x2E7D32, BAD = 0xB02020, WARN = 0xB06000;
    public static final int BAR_X = 8, BAR_W = 160, STATUS_Y = 112;

    /** A button: its id (for clickMenuButton), where it is, and what it says. */
    public record Btn(int id, int x, int y, int w, int h, String label) {}

    /** A bar: where it is, its label (left) and value (right) above it, how full, its colour. */
    public record Bar(int y, String label, String value, int percent, int colour) {}

    public PowerScreen(PowerMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = PowerMenu.WIDTH;
        this.imageHeight = PowerMenu.HEIGHT;
        this.inventoryLabelY = PowerMenu.PLAYER_Y - 10;
    }

    // ================================================================================================================ what it says
    /** The buttons for a kind (labels from its numbers). */
    public static List<Btn> buttons(PowerBlockEntity.Kind kind, int[] d) {
        List<Btn> out = new ArrayList<>();
        switch (kind) {
            case ELECTROLYZER -> out.add(new Btn(0, 8, 84, 160, 14, d[10] == 1 ? "Makes: Deuterium" : "Makes: Hydrogen"));
            case PROCESSOR -> out.add(new Btn(0, 8, 84, 160, 14, d[10] == 1 ? "Makes: Tritium" : "Makes: Hydrazine"));
            case FUEL_CELL -> out.add(new Btn(0, 128, 96, 40, 14, d[11] == 1 ? "Stop" : "Start"));
            case RELAY -> {
                out.add(new Btn(0, 8, 40, 24, 14, "-10"));
                out.add(new Btn(1, 34, 40, 20, 14, "-1"));
                out.add(new Btn(2, 122, 40, 20, 14, "+1"));
                out.add(new Btn(3, 144, 40, 24, 14, "+10"));
                out.add(new Btn(4, 8, 58, 160, 14, d[7] == 1 ? "Receiving (click to send)" : "Sending (click to receive)"));
            }
            case FUSION -> {
                out.add(new Btn(0, 8, 94, 78, 14, "Ignite"));
                out.add(new Btn(1, 90, 94, 78, 14, "Shut down"));
            }
            case SHIELD -> {
                out.add(new Btn(0, 8, 20, 16, 14, "-"));
                out.add(new Btn(1, 56, 20, 16, 14, "+"));
                out.add(new Btn(2, 78, 20, 48, 14, d[14] == 1 ? "On" : "Off"));
            }
            case BASE_CORE -> {
                if (d[5] == BaseCoreBlockEntity.Status.INACTIVE.ordinal()) out.add(new Btn(0, 8, 92, 160, 14, "Make this my Base Core"));
            }
            case SURGERY -> out.add(new Btn(Implants.Station.OPERATE, Implants.Station.OPERATE_X, Implants.Station.OPERATE_Y, Implants.Station.OPERATE_W,
                    Implants.Station.OPERATE_H, d[5] == Implants.Station.Status.OPERATING.ordinal() ? "Operating" : "Operate"));
            case LAUNCH -> {
                out.add(new Btn(Orbit.Console.DESIGN, Orbit.Console.DESIGN_X, Orbit.Console.DESIGN_Y, Orbit.Console.DESIGN_W, Orbit.Console.BUTTON_H,
                        Orbit.Design.of(d[6]) == Orbit.Design.CRUISER ? "Design: Cruiser" : "Design: Pod"));
                out.add(new Btn(Orbit.Console.BUILD, Orbit.Console.BUILD_X, Orbit.Console.BUILD_Y, Orbit.Console.BUILD_W, Orbit.Console.BUTTON_H, d[7] == 1 ? "Strip" : "Build"));
            }
            default -> {}
        }
        return out;
    }

    /** What goes in one of its own slots, shown when the slot is empty and the mouse is over it (null: nothing to say). */
    public static String slotHint(PowerBlockEntity.Kind kind, int slot) {
        return switch (kind) {
            case ELECTROLYZER -> slot == ElectrolyzerBlockEntity.IN ? "Empty Fuel Canisters" : "Filled canisters come out here";
            case PROCESSOR -> switch (slot) {
                case ChemicalProcessorBlockEntity.IN -> "Hydrogen Canisters (Hydrazine), or an empty one (Tritium)";
                case ChemicalProcessorBlockEntity.CATALYST -> "Redstone (Hydrazine), or lithium (Tritium)";
                case ChemicalProcessorBlockEntity.OUT -> "What it made";
                default -> "The empty canisters it gives back";
            };
            case FUEL_CELL -> slot < FuelCellControllerBlockEntity.FUEL_SLOTS ? "Hydrogen or Hydrazine Canisters" : "Spent canisters";
            case FUSION -> switch (slot) {
                case FusionControllerBlockEntity.D -> "A Deuterium Canister";
                case FusionControllerBlockEntity.T -> "A Tritium Canister";
                case FusionControllerBlockEntity.H -> "A Hydrogen Canister (with Reiryoku)";
                case FusionControllerBlockEntity.R -> "A full Reiryoku Container";
                case FusionControllerBlockEntity.EMPTIES -> "Spent canisters";
                default -> "Drained Reiryoku Containers";
            };
            case SHIELD -> "A Territory Amplifier (+strength)";
            case TURRET -> slot == ReiryokuTurretBlockEntity.IN ? "A Reiryoku Container" : "Empty containers come out here";
            case SHELTER -> "Repair materials: steel, iron, obsidian...";
            case SURGERY -> slot >= 0 && slot < Implants.Slot.values().length ? Implants.Slot.values()[slot].title + " implants go here (click one of yours to take it out)" : null;
            case LAUNCH -> Orbit.Console.slotHint(slot);
            case ATMOSPHERE -> "Ice, packed ice or blue ice";
            case CONDENSER -> switch (slot) {
                case Orbit.Condenser.CONTAINERS -> "Full Reiryoku Containers";
                case Orbit.Condenser.EMPTY_CELLS -> "Empty Reiryoku Cells";
                case Orbit.Condenser.OUT -> "Condensed cells come out here";
                default -> "Emptied containers come out here";
            };
            default -> null;
        };
    }

    public static String batteryStatus(int s) {
        return switch (s) {
            case 0 -> "No Battery Cells joined to it";
            case 1 -> "No Battery Port: add one to use it";
            case 3 -> "Two controllers on one bank: remove one";
            default -> "Complete";
        };
    }

    /** The status line, and whether it's good news. */
    public static String status(PowerBlockEntity.Kind kind, int[] d) {
        int s = d[5];
        return switch (kind) {
            case GEOTHERMAL -> Power.GeoStatus.values()[Math.min(s, Power.GeoStatus.values().length - 1)].text(d[8]);
            case BATTERY -> batteryStatus(s);
            case ELECTROLYZER, PROCESSOR -> Power.MachineStatus.values()[Math.min(s, Power.MachineStatus.values().length - 1)].text();
            case FUEL_CELL -> s >= Power.CellStatus.values().length ? "Two controllers on one stack: remove one" : Power.CellStatus.values()[s].text();
            case RELAY -> Power.RelayStatus.values()[Math.min(s, Power.RelayStatus.values().length - 1)].text();
            case FUSION -> Power.FusionStatus.values()[Math.min(s, Power.FusionStatus.values().length - 1)].text();
            case BASE_CORE -> coreStatus(s);
            case SHIELD -> shieldStatus(s, d);
            case SHELTER -> Bunker.Status.values()[Math.min(s, Bunker.Status.values().length - 1)].text;
            case SURGERY -> Implants.Station.Status.values()[Math.max(0, Math.min(s, Implants.Station.Status.values().length - 1))].text;
            case LAUNCH -> Orbit.Console.Status.values()[Math.max(0, Math.min(s, Orbit.Console.Status.values().length - 1))].text;
            case CONDENSER -> Orbit.Condenser.Status.values()[Math.max(0, Math.min(s, Orbit.Condenser.Status.values().length - 1))].text;
            case ATMOSPHERE -> OrbitLife.AirStatus.values()[Math.max(0, Math.min(s, OrbitLife.AirStatus.values().length - 1))].text;
            case TURRET -> switch (s) {
                case 0 -> "Ready: nothing to fire at";
                case 1 -> "Firing";
                default -> "No Reiryoku: give it a container or conduits";
            };
        };
    }

    public static String coreStatus(int s) {
        return switch (s) {
            case 0 -> "Quiet: no strike team coming";
            case 1 -> "Strike team inbound! Get ready";
            case 2 -> "Under attack: defend the core!";
            case 3 -> "Breached: it's offline for now";
            case 4 -> "Not its owner's Base Core now";
            default -> "No owner yet";
        };
    }

    public static String shieldStatus(int s, int[] d) {
        return switch (ShieldGeneratorBlockEntity.Status.of(s)) {
            case UP -> "Up: DEM's units can't get in";
            case CHARGING -> "Charging";
            case REBOOTING -> "Down: back up in " + d[12] + "s";
            case NO_POWER -> String.format("No power: it needs %,d FE/t", d[11]);
            case OFF -> "Switched off";
        };
    }

    public static boolean good(PowerBlockEntity.Kind kind, int s) {
        return switch (kind) {
            case GEOTHERMAL -> s == Power.GeoStatus.RUNNING.ordinal();
            case BATTERY -> s == 2;
            case ELECTROLYZER, PROCESSOR -> s == Power.MachineStatus.WORKING.ordinal() || s == Power.MachineStatus.READY.ordinal();
            case FUEL_CELL -> s == Power.CellStatus.RUNNING.ordinal();
            case RELAY -> s == Power.RelayStatus.LINKED.ordinal();
            case FUSION -> s == Power.FusionStatus.BURNING.ordinal() || s == Power.FusionStatus.READY.ordinal();
            case BASE_CORE -> s == BaseCoreBlockEntity.Status.QUIET.ordinal();
            case SHIELD -> s == ShieldGeneratorBlockEntity.Status.UP.ordinal();
            case TURRET -> s != ReiryokuTurretBlockEntity.Status.EMPTY.ordinal();
            case SHELTER -> s == Bunker.Status.INTACT.ordinal() || s == Bunker.Status.REPAIRING.ordinal();
            case SURGERY -> s != Implants.Station.Status.NO_POWER.ordinal();
            case LAUNCH -> s == Orbit.Console.Status.READY.ordinal() || s == Orbit.Console.Status.DOCKED.ordinal() || s == Orbit.Console.Status.FULL.ordinal();
            case CONDENSER -> s == Orbit.Condenser.Status.WORKING.ordinal();
            case ATMOSPHERE -> s == OrbitLife.AirStatus.SEALED.ordinal() || s == OrbitLife.AirStatus.NOT_NEEDED.ordinal();
        };
    }

    /** The text lines a kind shows between its bars and its status: {y, text}. */
    public static List<Object[]> lines(PowerBlockEntity.Kind kind, int[] d, long[] p) {
        List<Object[]> out = new ArrayList<>();
        switch (kind) {
            case GEOTHERMAL -> {
                Power.GeothermalRules r = DateALiveConfig.geothermalRules();
                out.add(new Object[]{62, "Output: " + p[9] + " FE/t"});
                out.add(new Object[]{74, "Exchangers: " + d[7] + " of 8 (+" + d[7] * r.exchangerPercent() + "%)"});
                if (d[8] > 0) out.add(new Object[]{86, "Casings missing: " + d[8]});
            }
            case BATTERY -> {
                out.add(new Object[]{44, "Cells: " + d[6] + " basic, " + d[7] + " advanced"});
                out.add(new Object[]{56, d[8] + " quantum; " + d[9] + " port" + (d[9] == 1 ? "" : "s")});
                out.add(new Object[]{68, String.format("In: %,d FE/t", p[10])});
                out.add(new Object[]{80, String.format("Out: %,d FE/t", p[12])});
                out.add(new Object[]{92, "Sneak-click a port: in/out"});
            }
            case FUEL_CELL -> out.add(new Object[]{99, d[6] + " cells, " + d[7] + " regulators"});
            case RELAY -> {
                out.add(new Object[]{78, "Relays on the channel: " + d[8]});
                out.add(new Object[]{90, (d[7] == 1 ? "Receiving: " : "Sending: ") + p[9] + " FE/t"});
            }
            case BASE_CORE -> {
                out.add(new Object[]{42, "DEM Threat: " + d[8]});
                if (d[5] == BaseCoreBlockEntity.Status.INBOUND.ordinal()) out.add(new Object[]{54, "First drop in " + clock(d[10])});
                else if (d[5] == BaseCoreBlockEntity.Status.UNDER_ATTACK.ordinal()) out.add(new Object[]{54, "Units left: " + d[11]});
                else if (d[5] == BaseCoreBlockEntity.Status.OFFLINE.ordinal()) out.add(new Object[]{54, "Back online in " + clock((int) p[12])});
                out.add(new Object[]{66, "Shields near: " + d[14] + "   Turrets: " + d[15]});
                out.add(new Object[]{78, "Raids come here if you're near"});
            }
            case SHIELD -> {
                out.add(new Object[]{80, String.format("Upkeep: %,d FE/t", d[11])});
                out.add(new Object[]{92, "Amplifiers: " + d[13] + " of 2"});
            }
            case SHELTER -> {
                out.add(new Object[]{24, "Repair materials go here:"});
                out.add(new Object[]{80, d[10] > 0 ? "Protects its " + d[10] + "x" + d[12] + "x" + d[11] + " bunker" : "Protects all within " + d[13] + " blocks"});
                if (d[15] <= 0) out.add(new Object[]{92, "Self-repair: off"});
                else if (p[6] <= 0) out.add(new Object[]{92, "Self-repair: not once broken"});
                else if (d[14] > 0) out.add(new Object[]{92, "Self-repair starts in " + clock(d[14])});
                else out.add(new Object[]{92, "Self-repair: " + d[15] + " HP a minute"});
            }
            case TURRET -> {
                boolean pulse = d[14] == 1;
                out.add(new Object[]{64, "Range: " + d[10] + "   Damage: " + tenths(d[11]) + (pulse ? " to all" : "")});
                out.add(new Object[]{76, "Cost: " + d[12] + " a shot, every " + tenths(d[13] / 2) + "s"});
                out.add(new Object[]{88, String.format("On the conduits: %,d", p[15])});
                out.add(new Object[]{100, "Kills: " + d[17]});
            }
            case LAUNCH -> {
                Orbit.Design design = Orbit.Design.of(d[6]);
                Orbit.DesignRules r = Orbit.rules(design, DateALiveConfig.podRules(), DateALiveConfig.cruiserRules());
                String missing = Orbit.missing(new Orbit.Parts(d[11], d[12], d[13], d[14]), r);
                List<String> ls = Orbit.Console.lines(design, missing, d[7] == 1, d[8], d[9], d[10]);
                for (int i = 0; i < ls.size(); i++) out.add(new Object[]{Orbit.Console.LINES_Y + i * Orbit.Console.LINE_H, ls.get(i)});
            }
            case CONDENSER -> {
                Orbit.CondenserRules r = DateALiveConfig.condenserRules();
                out.add(new Object[]{98, String.format("Per cell: %,d Reiryoku, %s", r.reiryokuPerCell(), Power.fe(r.fePerCell()))});
            }
            case ATMOSPHERE -> {
                out.add(new Object[]{64, d[6] > 0 ? String.format("Room: %,d blocks of air", d[6]) : d[10] == 1 ? "Room: open to space"
                        : d[5] == OrbitLife.AirStatus.TOO_BIG.ordinal() ? "Room: more than it can fill" : "Room: none yet"});
                if (d[10] == 1) out.addAll(wrapAt(76, "Leak: " + OrbitLife.leakWords(d[7], d[8], d[9])));
                else if (d[6] > 0) {
                    out.add(new Object[]{76, "Its air lasts " + clock((int) Math.min(Integer.MAX_VALUE, p[11]))});
                    out.add(new Object[]{88, String.format("Uses %,d FE/t", d[13])});
                }
            }
            default -> {}
        }
        return out;
    }

    /** Text in lines from y down, 12 apart, as wide as a bar. */
    static List<Object[]> wrapAt(int y, String text) {
        List<Object[]> out = new ArrayList<>();
        List<String> ls = Orbit.wrap(text, BAR_W);
        for (int i = 0; i < ls.size(); i++) out.add(new Object[]{y + i * 12, ls.get(i)});
        return out;
    }

    /** 120 -> "12", 15 -> "1.5". */
    public static String tenths(int t) {
        return t / 10 + (t % 10 != 0 ? "." + Math.abs(t % 10) : "");
    }

    /** "1:05". */
    public static String clock(int seconds) {
        int s = Math.max(0, seconds);
        return s / 60 + ":" + String.format("%02d", s % 60);
    }

    /** "14.6M / 20M FE": what it holds of what it can. */
    public static String power(long energy, long capacity) {
        return Power.fe(energy).replace(" FE", "") + " / " + Power.fe(capacity);
    }

    /** The bars a kind shows (the battery bank's power comes in thousands). */
    public static List<Bar> bars(PowerBlockEntity.Kind kind, int[] d, long[] p) {
        List<Bar> out = new ArrayList<>();
        boolean kilo = kind == PowerBlockEntity.Kind.BATTERY;
        long energy = kilo ? p[0] * 1000 : p[0], capacity = kilo ? p[2] * 1000 : p[2];
        String pw = power(energy, capacity);
        int pct = Power.percent(p[0], p[2]);
        switch (kind) {
            case GEOTHERMAL -> {
                out.add(new Bar(20, "Power", pw, pct, 0xFF00E0FF));
                out.add(new Bar(40, "Vent heat", d[6] + "%", d[6], 0xFFFF8030));
            }
            case BATTERY -> out.add(new Bar(20, "Stored", pw, pct, 0xFF00E0FF));
            case ELECTROLYZER, PROCESSOR -> {
                out.add(new Bar(44, "Power", pw, pct, 0xFF00E0FF));
                out.add(new Bar(64, "Water", String.format("%,d / %,d mB", p[6], p[8]), Power.percent(p[6], p[8]), 0xFF3060E0));
            }
            case FUEL_CELL -> {
                Power.FuelCellRules r = DateALiveConfig.fuelCellRules();
                Power.Fuel f = d[9] == 2 ? Power.Fuel.HYDRAZINE : Power.Fuel.HYDROGEN;
                out.add(new Bar(42, "Power", pw, pct, 0xFF00E0FF));
                out.add(new Bar(60, "Pressure (" + d[7] * r.perRegulator(f) + " safe)", d[8] / 10 + "%", d[8] / 10, heatColour(d[8] / 10)));
                out.add(new Bar(78, "Fuel", d[9] == 0 ? "none" : (d[9] == 2 ? "Hydrazine " : "Hydrogen ") + d[10] + "%", d[9] == 0 ? 0 : d[10], 0xFF60D0A0));
            }
            case RELAY -> out.add(new Bar(20, "Power", pw, pct, 0xFF00E0FF));
            case FUSION -> {
                String label = d[6] == Power.Phase.HEATING.ordinal() ? "Heating: " + d[8] + "%" : d[6] == Power.Phase.BURNING.ordinal() ? "Burn: " + d[9] + "% left" : "Power";
                out.add(new Bar(42, label, pw, pct, d[6] == Power.Phase.BURNING.ordinal() ? 0xFFFF60E0 : 0xFF00E0FF));
                out.add(new Bar(60, "Heat", d[7] + "%", d[7], heatColour(d[7])));
                out.add(new Bar(78, "Coolant", String.format("%,d mB", p[10]), Power.percent(p[10], p[12]), 0xFF3060E0));
            }
            case BASE_CORE -> {
                int pc = Power.percent(d[6], Math.max(1, d[7]));
                out.add(new Bar(20, "Integrity", String.format("%,d / %,d", d[6], d[7]), pc, heatColour(100 - pc)));
            }
            case SHIELD -> {
                out.add(new Bar(42, "Power", pw, pct, 0xFF00E0FF));
                int sp = Power.percent(p[6], Math.max(1, p[8]));
                out.add(new Bar(60, "Strength", String.format("%,d / %,d", p[6], p[8]), sp, sp < 25 ? 0xFFE03050 : 0xFF70C8FF));
            }
            case SHELTER -> {
                int pc = Power.percent(p[6], Math.max(1, p[8]));
                out.add(new Bar(42, "HP", String.format("%,d / %,d", p[6], p[8]), pc, heatColour(100 - pc)));
                out.add(new Bar(60, "Power", pw, pct, 0xFF00E0FF));
            }
            case TURRET -> out.add(new Bar(44, "Reiryoku", String.format("%,d / %,d", p[6], p[8]), Power.percent(p[6], Math.max(1, p[8])), 0xFFB070FF));
            case LAUNCH -> out.add(new Bar(60, "Power", pw, pct, 0xFF00E0FF));
            case ATMOSPHERE -> out.add(new Bar(42, "Power", pw, pct, 0xFF00E0FF));
            case CONDENSER -> {
                out.add(new Bar(62, "Power", pw, pct, 0xFF00E0FF));
                out.add(new Bar(80, "Reiryoku", String.format("%,d / %,d", p[6], p[8]), Power.percent(p[6], Math.max(1, p[8])), 0xFFB070FF));
            }
        }
        return out;
    }

    int[] numbers() {
        int[] d = new int[PowerBlockEntity.DATA_COUNT];
        for (int i = 0; i < d.length; i++) d[i] = this.menu.get(i);
        return d;
    }

    long[] pairs() {
        long[] p = new long[PowerBlockEntity.DATA_COUNT];
        for (int i = 0; i + 1 < p.length; i++) p[i] = this.menu.pair(i);
        return p;
    }

    // ================================================================================================================ drawing
    void bar(GuiGraphics g, int x, int y, String label, String value, int percent, int colour) {
        g.drawString(this.font, label, x + BAR_X, y, TEXT, false);
        g.drawString(this.font, value, x + BAR_X + BAR_W - this.font.width(value), y, TEXT, false);
        g.fill(x + BAR_X - 1, y + 9, x + BAR_X + BAR_W + 1, y + 15, 0xFF373737);
        g.fill(x + BAR_X, y + 10, x + BAR_X + BAR_W, y + 14, 0xFF1A1A22);
        int w = BAR_W * Math.max(0, Math.min(100, percent)) / 100;
        if (w > 0) g.fill(x + BAR_X, y + 10, x + BAR_X + w, y + 14, colour);
    }

    static int heatColour(int percent) {
        return percent >= 80 ? 0xFFE03020 : percent >= 50 ? 0xFFE0A020 : 0xFF40C060;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos, y = this.topPos;
        g.fill(x - 1, y - 1, x + this.imageWidth + 1, y + this.imageHeight + 1, 0xFF000000);
        g.fill(x, y, x + this.imageWidth, y + this.imageHeight, 0xFFC6C6C6);
        g.fill(x, y, x + this.imageWidth, y + 1, 0xFFFFFFFF);
        g.fill(x, y, x + 1, y + this.imageHeight, 0xFFFFFFFF);
        g.fill(x + 1, y + this.imageHeight - 1, x + this.imageWidth, y + this.imageHeight, 0xFF555555);
        g.fill(x + this.imageWidth - 1, y + 1, x + this.imageWidth, y + this.imageHeight, 0xFF555555);
        for (Slot slot : this.menu.slots) {
            int sx = x + slot.x, sy = y + slot.y;
            g.fill(sx - 1, sy - 1, sx + 17, sy + 17, slot.index < this.menu.own() ? 0xFF2A4A6A : 0xFF373737);
            g.fill(sx, sy, sx + 17, sy + 17, 0xFFFFFFFF);
            g.fill(sx, sy, sx + 16, sy + 16, 0xFF8B8B8B);
        }
        int[] d = numbers();
        long[] p = pairs();
        PowerBlockEntity.Kind kind = this.menu.kind();
        for (Bar b : bars(kind, d, p)) bar(g, x, y + b.y(), b.label(), b.value(), b.percent(), b.colour());
        switch (kind) {
            case ELECTROLYZER, PROCESSOR -> {                                     // the job's progress, between the slots
                int ax = x + (kind == PowerBlockEntity.Kind.ELECTROLYZER ? 48 : 68), aw = x + 128 - ax;
                g.fill(ax - 1, y + 27, ax + aw + 1, y + 33, 0xFF373737);
                g.fill(ax, y + 28, ax + aw, y + 32, 0xFF1A1A22);
                g.fill(ax, y + 28, ax + aw * d[11] / 100, y + 32, 0xFFB070FF);
            }
            case RELAY -> {
                String ch = "Channel " + d[6];
                g.drawString(this.font, ch, x + 88 - this.font.width(ch) / 2, y + 43, TEXT, false);
            }
            case SHIELD -> {
                String r = "r " + d[10];
                g.drawString(this.font, r, x + 40 - this.font.width(r) / 2, y + 23, TEXT, false);
            }
            case BASE_CORE -> {
                for (int i = 0; i < DemThreat.STARS; i++) DemThreatHud.star(g, x + 112 + i * 11, y + 41, i < d[9] ? 0xFFE0A020 : 0xFF8A8A8A);
            }
            case SURGERY -> surgery(g, x, y, d);
            case CONDENSER -> {                                                   // the cell's progress, between the slots
                int ax = x + 30, aw = 116;
                g.fill(ax - 1, y + 37, ax + aw + 1, y + 43, 0xFF373737);
                g.fill(ax, y + 38, ax + aw, y + 42, 0xFF1A1A22);
                g.fill(ax, y + 38, ax + aw * Math.max(0, Math.min(100, d[10])) / 100, y + 42, 0xFFB070FF);
            }
            case FUSION -> {
                Power.FusionRules r = DateALiveConfig.fusionRules();
                int mark = BAR_W * Power.percent(r.ignitionEnergy(), Math.max(1, p[2])) / 100;   // the ignition energy, marked on the power bar
                g.fill(x + BAR_X + mark, y + 50, x + BAR_X + mark + 1, y + 58, 0xFFFFFFFF);
                // the fuel slots this world's reactors don't take are greyed out
                for (int i = 0; i < 4; i++) {
                    boolean usable = i < 2 ? r.dt() : r.reiryoku();
                    Slot s = this.menu.slots.get(i);
                    if (!usable) g.fill(x + s.x, y + s.y, x + s.x + 16, y + s.y + 16, 0xC0555555);
                }
            }
            default -> {}
        }
        for (Btn b : buttons(kind, d)) {
            boolean over = mouseX >= x + b.x() && mouseX < x + b.x() + b.w() && mouseY >= y + b.y() && mouseY < y + b.y() + b.h();
            g.fill(x + b.x(), y + b.y(), x + b.x() + b.w(), y + b.y() + b.h(), 0xFF202020);
            g.fill(x + b.x() + 1, y + b.y() + 1, x + b.x() + b.w() - 1, y + b.y() + b.h() - 1, over ? 0xFF6A8AC8 : 0xFF5A7AA8);
            g.drawString(this.font, b.label(), x + b.x() + (b.w() - this.font.width(b.label())) / 2, y + b.y() + 3, 0xFFFFFF, false);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        super.renderLabels(g, mouseX, mouseY);
        int[] d = numbers();
        long[] p = pairs();
        PowerBlockEntity.Kind kind = this.menu.kind();
        for (Object[] line : lines(kind, d, p)) g.drawString(this.font, (String) line[1], 8, (Integer) line[0], TEXT, false);
        if (kind == PowerBlockEntity.Kind.SURGERY && this.minecraft != null && this.minecraft.player != null) {
            var me = this.minecraft.player;
            for (Object[] line : Implants.Station.panel(NeuralService.installed(me), NeuralService.tolerance(me), NeuralService.strain(me), p[0], d[8], p[9], d[7],
                    DateALiveConfig.implantRules())) g.drawString(this.font, (String) line[1], Implants.Station.PANEL_X, (Integer) line[0], TEXT, false);
        }
        g.drawWordWrap(this.font, Component.literal(status(kind, d)), 8, STATUS_Y, BAR_W, good(kind, d[5]) ? GOOD : BAD);
    }

    /** The station's body: the figure, a line from each slot to its part, and her own implants faded in their empty slots (red X: marked to come out). */
    void surgery(GuiGraphics g, int x, int y, int[] d) {
        int fx = x + Implants.Station.FIGURE_X, cx = fx + Implants.Station.FIGURE_W / 2, body = 0xFF5A5A6E, wire = 0xFF7A8AA8;
        g.fill(cx - 5, y + 16, cx + 5, y + 28, body);              // head
        g.fill(cx - 9, y + 30, cx + 9, y + 66, body);              // torso
        g.fill(cx - 15, y + 31, cx - 10, y + 64, body);            // arms
        g.fill(cx + 10, y + 31, cx + 15, y + 64, body);
        g.fill(cx - 8, y + 67, cx - 1, y + 104, body);             // legs
        g.fill(cx + 1, y + 67, cx + 8, y + 104, body);
        var me = this.minecraft == null ? null : this.minecraft.player;
        var mine = me == null ? java.util.Map.<Implants.Slot, Implants.Implant>of() : NeuralService.installed(me);
        for (Implants.Slot s : Implants.Slot.values()) {
            int[] at = Implants.Station.at(s), pt = Implants.Station.bodyPoint(s);
            boolean left = at[0] < Implants.Station.FIGURE_X;
            int sx = x + at[0] + (left ? 17 : -1), sy = y + at[1] + 8, px = x + pt[0], py = y + pt[1];
            int mx = left ? Math.min(sx + 4, px) : Math.max(sx - 4, px);
            g.fill(Math.min(sx, mx), sy, Math.max(sx, mx) + 1, sy + 1, wire);
            g.fill(mx, Math.min(sy, py), mx + 1, Math.max(sy, py) + 1, wire);
            g.fill(Math.min(mx, px), py, Math.max(mx, px) + 1, py + 1, wire);
            g.fill(px - 1, py - 1, px + 2, py + 2, 0xFF39D8F0);
            Implants.Implant have = mine.get(s);
            Slot slot = this.menu.slots.get(s.ordinal());
            if (have != null && !slot.hasItem()) {
                int ix = x + slot.x, iy = y + slot.y;
                g.renderFakeItem(new net.minecraft.world.item.ItemStack(NeuralService.item(have)), ix, iy);
                g.fill(ix, iy, ix + 16, iy + 16, 0x808B8B8B);
                if ((d[6] & (1 << s.ordinal())) != 0) {
                    for (int k = 0; k < 14; k++) {
                        g.fill(ix + 1 + k, iy + 1 + k, ix + 3 + k, iy + 2 + k, 0xFFE03030);
                        g.fill(ix + 13 - k, iy + 1 + k, ix + 15 - k, iy + 2 + k, 0xFFE03030);
                    }
                }
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // the station: clicking one of her implants (faded in its empty slot) marks it to come out
        if (button == 0 && this.menu.kind() == PowerBlockEntity.Kind.SURGERY && this.hoveredSlot != null && this.hoveredSlot.index < this.menu.own()
                && !this.hoveredSlot.hasItem() && this.menu.getCarried().isEmpty() && this.minecraft != null && this.minecraft.player != null
                && this.minecraft.gameMode != null && NeuralService.installed(this.minecraft.player).get(Implants.Slot.values()[this.hoveredSlot.index]) != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, this.hoveredSlot.index);
            return true;
        }
        if (button == 0) {
            for (Btn b : buttons(this.menu.kind(), numbers())) {
                double bx = mouseX - this.leftPos - b.x(), by = mouseY - this.topPos - b.y();
                if (bx >= 0 && bx < b.w() && by >= 0 && by < b.h()) {
                    if (this.minecraft != null && this.minecraft.gameMode != null) this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, b.id());
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        Slot over = this.hoveredSlot;
        String hint = over != null && over.index < this.menu.own() && !over.hasItem() ? slotHint(this.menu.kind(), this.menu.be.slots().get(over.index).index()) : null;
        if (hint != null) g.renderTooltip(this.font, Component.literal(hint), mouseX, mouseY);
        else this.renderTooltip(g, mouseX, mouseY);
    }
}
