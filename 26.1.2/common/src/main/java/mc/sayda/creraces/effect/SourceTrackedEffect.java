package mc.sayda.creraces.effect;

/**
 * An effect that credits its damage to whoever applied it. Their UUID has to be saved in the
 * target's persistent data under {@link #sourceKey()}.
 */
public interface SourceTrackedEffect {
    String SOURCE_KEY = "creraces:source";

    default String sourceKey() {
        return SOURCE_KEY;
    }
}
