package mc.sayda.creraces.util;

/** Active while traits, projectiles and effects deal damage, to keep that from triggering traits again. */
public class DamageGuard {
    private static final ThreadLocal<Boolean> PROCESSING = ThreadLocal.withInitial(() -> false);

    public static boolean isProcessing() {
        return PROCESSING.get();
    }

    public static void setProcessing(boolean processing) {
        PROCESSING.set(processing);
    }
}
