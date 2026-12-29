package mc.sayda.creraces.client;

import mc.sayda.creraces.engine.Possession;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.PossessionStrugglePacket;
import mc.sayda.creraces.network.StruggleAttemptPacket;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;

import javax.annotation.Nullable;

/**
 * The minigame for breaking free from possession. A jump press counts while the marker is in the
 * green zone. The server keeps the count.
 */
public final class StruggleOverlay {
    private static final int WIDTH = 140;
    private static final int HEIGHT = 7;
    // Pause after each press while the zone moves, so holding the key doesn't help
    private static final int SETTLE_TICKS = 8;
    // In ticks
    private static final int FLASH_TICKS = 8;
    private static final RandomSource RANDOM = RandomSource.create();

    @Nullable
    private static Possession.Escape escape;
    private static int progress;
    private static float zoneStart;
    private static int clock;
    private static int settle;
    private static int flash;
    private static boolean lastHit;
    // Set at the start, to ignore presses from before the struggle
    private static boolean stalePresses;

    private StruggleOverlay() {
    }

    public static void receive(PossessionStrugglePacket packet) {
        if (escape == null) {
            clock = 0;
            settle = 0;
            flash = 0;
            stalePresses = true;
            escape = packet.escape();
            moveZone();
        }
        escape = packet.escape();
        progress = packet.progress();
    }

    public static void reset() {
        escape = null;
    }

    /** Counts jump presses since the last tick as attempts. */
    public static void tick(Minecraft minecraft) {
        KeyMapping jump = minecraft.options.keyJump;
        if (escape == null || !PossessionClient.isLocalPossessed()) {
            escape = null;
            return;
        }
        if (stalePresses) {
            while (jump.consumeClick()) {
                // From before the struggle
            }
            stalePresses = false;
        }
        // Judged at the middle of the last tick
        float marker = markerAt(clock + 0.5f);
        while (jump.consumeClick()) {
            if (settle > 0) {
                continue;
            }
            lastHit = marker >= zoneStart && marker <= zoneStart + escape.zone();
            BoundaryHandler.sendStruggleAttempt(new StruggleAttemptPacket(lastHit));
            flash = FLASH_TICKS;
            settle = SETTLE_TICKS;
            moveZone();
        }
        clock++;
        settle = Math.max(0, settle - 1);
        flash = Math.max(0, flash - 1);
    }

    public static void render(GuiGraphicsExtractor graphics, float partialTick) {
        Possession.Escape shown = escape;
        if (shown == null || !PossessionClient.isLocalPossessed()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        int left = (graphics.guiWidth() - WIDTH) / 2;
        int top = graphics.guiHeight() / 2 + 24;

        int frame = flash == 0 ? 0xFF000000 : lastHit ? 0xFF7CFC7C : 0xFFCC3333;
        graphics.fill(left - 1, top - 1, left + WIDTH + 1, top + HEIGHT + 1, frame);
        graphics.fill(left, top, left + WIDTH, top + HEIGHT, 0xFF3A3A3A);
        int zoneLeft = left + Math.round(zoneStart * WIDTH);
        int zoneRight = zoneLeft + Math.max(2, Math.round(shown.zone() * WIDTH));
        graphics.fill(zoneLeft, top, zoneRight, top + HEIGHT, 0xFF3FAF4F);
        int marker = left + Math.round(markerAt(clock + partialTick) * WIDTH);
        graphics.fill(marker - 1, top - 2, marker + 1, top + HEIGHT + 2, 0xFFFFFFFF);

        // One pip per hit needed
        int pipsLeft = (graphics.guiWidth() - (shown.hits() * 6 - 2)) / 2;
        for (int i = 0; i < shown.hits(); i++) {
            int x = pipsLeft + i * 6;
            graphics.fill(x, top + HEIGHT + 4, x + 4, top + HEIGHT + 8, i < progress ? 0xFFFFD84A : 0xFF555555);
        }
        graphics.centeredText(minecraft.font, Component.translatable("hud.creraces.possession.struggle",
                minecraft.options.keyJump.getTranslatedKeyMessage()), graphics.guiWidth() / 2, top - 12, 0xFFFFFFFF);
    }

    /** From 0 (left) to 1 (right), {@code time} is in ticks. */
    private static float markerAt(float time) {
        Possession.Escape shown = escape;
        if (shown == null) {
            return 0;
        }
        float sweep = shown.sweepTicks();
        float along = (time % (2 * sweep)) / sweep;
        return along <= 1 ? along : 2 - along;
    }

    private static void moveZone() {
        if (escape != null) {
            zoneStart = RANDOM.nextFloat() * (1 - escape.zone());
        }
    }
}
