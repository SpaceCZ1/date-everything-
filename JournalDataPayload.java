package datealive;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/** Server -> client: the player's Spirit Journal, ready to show. */
public record JournalDataPayload(List<JournalEntry.View> entries, String alert) implements CustomPacketPayload {
    public static final Type<JournalDataPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "journal_data"));
    public static final int MAX_ENTRIES = 128;

    public static final StreamCodec<FriendlyByteBuf, JournalDataPayload> STREAM_CODEC = new StreamCodec<FriendlyByteBuf, JournalDataPayload>() {
        @Override
        public JournalDataPayload decode(FriendlyByteBuf buf) {
            String alert = buf.readUtf(64);
            int n = buf.readInt();
            if (n < 0 || n > MAX_ENTRIES) throw new IllegalStateException("journal with " + n + " entries");
            List<JournalEntry.View> list = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                String uuid = buf.readUtf(64), name = buf.readUtf(64), personality = buf.readUtf(64), power = buf.readUtf(64), status = buf.readUtf(32);
                int affection = buf.readInt();
                String stage = buf.readUtf(64);
                boolean sealedByYou = buf.readBoolean();
                String where = buf.readUtf(128);
                int met = buf.readInt(), seen = buf.readInt(), good = buf.readInt(), neutral = buf.readInt(), bad = buf.readInt(),
                        walkouts = buf.readInt(), gifts = buf.readInt();
                String loved = buf.readUtf(128);
                int dates = buf.readInt();
                String lastDate = buf.readUtf(64);
                int summonWait = buf.readInt();
                String dateInfo = buf.readUtf(256);
                int notesCount = buf.readInt();
                if (notesCount < 0 || notesCount > JournalEntry.MAX_NOTES) throw new IllegalStateException("too many notes");
                List<String> notes = new ArrayList<>(notesCount);
                for (int j = 0; j < notesCount; j++) notes.add(buf.readUtf(200));
                int memoryCount = buf.readInt();
                if (memoryCount < 0 || memoryCount > JournalEntry.MAX_MEMORIES) throw new IllegalStateException("too many memories");
                List<String> memories = new ArrayList<>(memoryCount);
                for (int j = 0; j < memoryCount; j++) memories.add(buf.readUtf(200));
                String home = buf.readUtf(200);
                int jobCount = buf.readInt();
                if (jobCount < 0 || jobCount > SpiritJobs.JOBS_PER_SPIRIT) throw new IllegalStateException("too many jobs");
                List<String> jobs = new ArrayList<>(jobCount);
                for (int j = 0; j < jobCount; j++) jobs.add(buf.readUtf(200));
                boolean canSendHome = buf.readBoolean();
                list.add(new JournalEntry.View(uuid, name, personality, power, status, affection, stage, sealedByYou, where, met, seen,
                        good, neutral, bad, walkouts, gifts, loved, dates, lastDate, summonWait, dateInfo, List.copyOf(notes), List.copyOf(memories), home, List.copyOf(jobs), canSendHome));
            }
            return new JournalDataPayload(List.copyOf(list), alert);
        }

        @Override
        public void encode(FriendlyByteBuf buf, JournalDataPayload p) {
            buf.writeUtf(cut(p.alert(), 64), 64);
            int n = Math.min(MAX_ENTRIES, p.entries().size());
            buf.writeInt(n);
            for (int i = 0; i < n; i++) {
                JournalEntry.View v = p.entries().get(i);
                buf.writeUtf(v.uuid(), 64);
                buf.writeUtf(cut(v.name(), 64), 64);
                buf.writeUtf(cut(v.personality(), 64), 64);
                buf.writeUtf(cut(v.power(), 64), 64);
                buf.writeUtf(cut(v.status(), 32), 32);
                buf.writeInt(v.affection());
                buf.writeUtf(cut(v.stage(), 64), 64);
                buf.writeBoolean(v.sealedByYou());
                buf.writeUtf(cut(v.where(), 128), 128);
                buf.writeInt(v.metDay());
                buf.writeInt(v.seenDay());
                buf.writeInt(v.good());
                buf.writeInt(v.neutral());
                buf.writeInt(v.bad());
                buf.writeInt(v.walkouts());
                buf.writeInt(v.gifts());
                buf.writeUtf(cut(v.lovedGift(), 128), 128);
                buf.writeInt(v.dates());
                buf.writeUtf(cut(v.lastDatePlace(), 64), 64);
                buf.writeInt(v.summonWait());
                buf.writeUtf(cut(v.dateInfo(), 256), 256);
                int notes = Math.min(JournalEntry.MAX_NOTES, v.notes().size());
                buf.writeInt(notes);
                for (int j = 0; j < notes; j++) buf.writeUtf(cut(v.notes().get(j), 200), 200);
                int memories = Math.min(JournalEntry.MAX_MEMORIES, v.memories().size());
                buf.writeInt(memories);
                for (int j = 0; j < memories; j++) buf.writeUtf(cut(v.memories().get(j), 200), 200);
                buf.writeUtf(cut(v.home(), 200), 200);
                int jobs = Math.min(SpiritJobs.JOBS_PER_SPIRIT, v.jobs().size());
                buf.writeInt(jobs);
                for (int j = 0; j < jobs; j++) buf.writeUtf(cut(v.jobs().get(j), 200), 200);
                buf.writeBoolean(v.canSendHome());
            }
        }
    };

    private static String cut(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max) : s;
    }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handleData(JournalDataPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> JournalClient.open(payload.entries(), payload.alert()));
    }
}
