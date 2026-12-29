package mc.sayda.creraces.spellcraft;

import javax.annotation.Nullable;

/**
 * Settings that spellcasting points can be put into. Each point allows one more step away from the
 * default, shared between all parts of a spell that use it.
 */
public enum SpellPool {
    AREA("area"),
    STRENGTH("strength"),
    DURATION("duration"),
    TIME("time"),
    MANA("mana"),
    ORIGIN("origin");

    private final String key;

    SpellPool(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }

    @Nullable
    public static SpellPool byKey(String key) {
        for (SpellPool pool : values()) {
            if (pool.key.equals(key)) {
                return pool;
            }
        }
        return null;
    }
}
