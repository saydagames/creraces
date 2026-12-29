package mc.sayda.creraces.compat.origins;

/**
 * Thrown when part of a power can't be translated. {@code unknown} means it isn't valid in any
 * version of Origins, which is logged as an error.
 */
final class Unsupported extends RuntimeException {
    final boolean unknown;

    private Unsupported(String message, boolean unknown) {
        super(message, null, false, false);
        this.unknown = unknown;
    }

    /** A known feature without an equivalent. */
    static Unsupported feature(String what) {
        return new Unsupported(what, false);
    }

    static Unsupported unknown(String what) {
        return new Unsupported(what, true);
    }
}
