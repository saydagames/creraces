package mc.sayda.creraces.neoforge.migration;

import mc.sayda.creraces.client.screen.LegacyMigrationPromptScreen;
import net.minecraft.client.Minecraft;

import java.nio.file.Path;

/**
 * Asks whether to migrate a CreRaces Classic world when opening it in singleplayer. Cancels opening
 * it and starts again after the answer (see WorldOpenFlowsMixin). Going back runs openWorld's
 * onFail. For dedicated servers see LegacyMigrationHooks.
 */
public final class LegacyWorldLoadGate {
    /** Set before proceed() calls openWorld again. */
    private static volatile boolean bypassNextCheck = false;

    private LegacyWorldLoadGate() {}

    /** Returns true to cancel openWorld. */
    public static boolean interceptOpenWorld(String levelId, Runnable onFail) {
        if (bypassNextCheck) {
            bypassNextCheck = false;
            return false;
        }

        Path worldRoot = Minecraft.getInstance().getLevelSource().getBaseDir().resolve(levelId);
        if (!LegacyDetection.classicWorldPresent(worldRoot) || LegacyDetection.alreadyHandled(worldRoot)) {
            return false;
        }

        Minecraft.getInstance().setScreen(new LegacyMigrationPromptScreen(
                choice -> onChoiceMade(choice, levelId, worldRoot, onFail)));
        return true;
    }

    private static void onChoiceMade(int choice, String levelId, Path worldRoot, Runnable onFail) {
        switch (choice) {
            case 1 -> onFail.run();
            case 2 -> {
                LegacyDetection.writeMarker(worldRoot, "migrate");
                proceed(levelId, onFail);
            }
            default -> {
                LegacyDetection.writeMarker(worldRoot, "skip");
                proceed(levelId, onFail);
            }
        }
    }

    private static void proceed(String levelId, Runnable onFail) {
        bypassNextCheck = true;
        Minecraft.getInstance().createWorldOpenFlows().openWorld(levelId, onFail);
    }
}
