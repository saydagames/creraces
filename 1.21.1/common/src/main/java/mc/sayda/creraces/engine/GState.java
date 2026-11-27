package mc.sayda.creraces.engine;

import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RaceRegistry;

/**
 * A race's appearance ("creraces:gstate"): always one, or both. Players pick their own in the race
 * menu, stored as MASCULINE, FEMININE or AUTOMATIC; Automatic follows the race.
 */
public enum GState {
    BOTH,
    MALE,
    FEMALE;

    /** A player's choices, as their variables store them. */
    public static final int MASCULINE = 0;
    public static final int FEMININE = 1;
    public static final int AUTOMATIC = 2;

    public static GState fromString(String state) {
        if (state == null)
            return BOTH;
        try {
            return GState.valueOf(state.toUpperCase());
        } catch (IllegalArgumentException e) {
            return BOTH;
        }
    }

    public static boolean isChoice(int value) {
        return value == MASCULINE || value == FEMININE || value == AUTOMATIC;
    }

    /**
     * The appearance a player shows: the one they picked, whatever their race says, or with
     * Automatic their race's. A race that allows both looks masculine on Automatic.
     */
    public static int applied(IPlayerVariables vars) {
        int choice = vars.getGState();
        if (choice == MASCULINE || choice == FEMININE) {
            return choice;
        }
        Race race = RaceRegistry.get(vars.getRace());
        return race != null && race.getGState() == FEMALE ? FEMININE : MASCULINE;
    }
}
