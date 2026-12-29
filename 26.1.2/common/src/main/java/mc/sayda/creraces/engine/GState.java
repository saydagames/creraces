package mc.sayda.creraces.engine;

import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RaceRegistry;

import java.util.Locale;

/**
 * Masculine and feminine appearance. Races allow one or both, and players can override it.
 * Automatic follows the race, or the player's preference if both are allowed.
 */
public enum GState {
    BOTH,
    MALE,
    FEMALE;

    /** As saved in the player's variables. */
    public static final int MASCULINE = 0;
    public static final int FEMININE = 1;
    public static final int AUTOMATIC = 2;

    public static GState fromString(String state) {
        if (state == null)
            return BOTH;
        try {
            return GState.valueOf(state.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return BOTH;
        }
    }

    public static boolean isChoice(int value) {
        return value == MASCULINE || value == FEMININE || value == AUTOMATIC;
    }

    /** True for anything except Automatic. */
    public static boolean isAppearance(int value) {
        return value == MASCULINE || value == FEMININE;
    }

    /**
     * The appearance to show: the player's choice, or on Automatic the race's. If the race allows
     * both, or without a race, it's the preference.
     */
    public static int applied(IPlayerVariables vars) {
        int choice = vars.getGState();
        if (isAppearance(choice)) {
            return choice;
        }
        Race race = RaceRegistry.get(vars.getRace());
        if (race != null && race.getGState() == MALE) {
            return MASCULINE;
        }
        if (race != null && race.getGState() == FEMALE) {
            return FEMININE;
        }
        return vars.getGStatePreference() == FEMININE ? FEMININE : MASCULINE;
    }
}
