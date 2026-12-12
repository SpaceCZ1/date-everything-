package datealive;

import net.minecraft.nbt.CompoundTag;

/** Lets ConversationService keep its numbers in a Minecraft NBT tag (an entity's persistent data). */
public final class TagStore implements ConversationService.Store {
    private final CompoundTag tag;

    public TagStore(CompoundTag tag) {
        this.tag = tag;
    }

    @Override public int getInt(String key) { return tag.getInt(key); }
    @Override public void putInt(String key, int value) { tag.putInt(key, value); }
    @Override public long getLong(String key) { return tag.getLong(key); }
    @Override public void putLong(String key, long value) { tag.putLong(key, value); }
    @Override public boolean getBoolean(String key) { return tag.getBoolean(key); }
    @Override public void putBoolean(String key, boolean value) { tag.putBoolean(key, value); }
    @Override public String getString(String key) { return tag.getString(key); }
    @Override public void putString(String key, String value) { tag.putString(key, value); }
    @Override public void remove(String key) { tag.remove(key); }
}
