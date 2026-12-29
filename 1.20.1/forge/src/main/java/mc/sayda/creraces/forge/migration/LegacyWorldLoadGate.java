package mc.sayda.creraces.forge.migration;

import mc.sayda.creraces.client.screen.LegacyMigrationPromptScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

import java.nio.file.Path;

/**
 * Asks whether to migrate a CreRaces Classic world when opening it in singleplayer. Cancels opening
 * it and starts again after the answer (see WorldOpenFlowsMixin). For dedicated servers see
 * LegacyMigrationHooks.
 */
public final class LegacyWorldLoadGate {
    /** Set before proceed() calls loadLevel again. */
    private static volatile boolean bypassNextCheck = false;

    private LegacyWorldLoadGate() {}

    /** Returns true to cancel loadLevel. */
    public static boolean interceptLoadLevel(Screen previousScreen, String levelId) {
        if (bypassNextCheck) {
            bypassNextCheck = false;
            return false;
        }

        Path worldRoot = Minecraft.getInstance().getLevelSource().getBaseDir().resolve(levelId);
        if (!LegacyDetection.classicWorldPresent(worldRoot) || LegacyDetection.alreadyHandled(worldRoot)) {
            return false;
        }

        Minecraft.getInstance().setScreen(new LegacyMigrationPromptScreen(
                choice -> onChoiceMade(choice, previousScreen, levelId, worldRoot)));
        return true;
    }

    private static void onChoiceMade(int choice, Screen previousScreen, String levelId, Path worldRoot) {
        switch (choice) {
            case 1 -> Minecraft.getInstance().setScreen(previousScreen);
            case 2 -> {
                LegacyDetection.writeMarker(worldRoot, "migrate");
                proceed(previousScreen, levelId);
            }
            default -> {
                LegacyDetection.writeMarker(worldRoot, "skip");
                proceed(previousScreen, levelId);
            }
        }
    }

    private static void proceed(Screen previousScreen, String levelId) {
        bypassNextCheck = true;
        Minecraft.getInstance().createWorldOpenFlows().loadLevel(previousScreen, levelId);
    }
}
