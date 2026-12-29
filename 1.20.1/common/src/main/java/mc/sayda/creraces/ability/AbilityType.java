package mc.sayda.creraces.ability;

public enum AbilityType {
    /** Cast with its keybind. */
    ACTIVE,
    /** Reruns its actions on a fixed interval while equipped, e.g. night vision. */
    INNATE,
    /** Like INNATE, but only while its condition holds; on_deactivate runs when it stops holding. */
    PASSIVE,
    /** Cast like ACTIVE; meant for transformations and other signature abilities. */
    ULTIMATE
}
