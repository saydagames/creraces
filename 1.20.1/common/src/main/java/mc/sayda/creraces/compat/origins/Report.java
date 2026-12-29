package mc.sayda.creraces.compat.origins;

import mc.sayda.creraces.CreRaces;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;

/**
 * Logs how an origin's powers were translated, with a summary at the end that counts each power by
 * its worst result. Errors use the mod logger, so DataErrors reports them to operators.
 */
final class Report {
    private final String origin;
    private int translated;
    private int approximated;
    private int skipped;
    private int failed;

    @Nullable
    private ResourceLocation power;
    private boolean powerApproximated;
    private boolean powerSkipped;
    private boolean powerFailed;

    Report(String origin) {
        this.origin = origin;
    }

    void begin(ResourceLocation power) {
        this.power = power;
        this.powerApproximated = false;
        this.powerSkipped = false;
        this.powerFailed = false;
    }

    void end() {
        if (powerFailed) {
            failed++;
        } else if (powerSkipped) {
            skipped++;
        } else if (powerApproximated) {
            approximated++;
        } else {
            translated++;
        }
        power = null;
    }

    /** Translated, but works differently from Origins. */
    void approximated(String how) {
        powerApproximated = true;
        CreRaces.LOGGER.info("Origins bridge: {} in {}: {}", power, origin, how);
    }

    /** A known feature without an equivalent. */
    void skipped(String what) {
        powerSkipped = true;
        CreRaces.LOGGER.warn("Origins bridge: {} in {}: {} is not supported, so it is left out", power, origin,
                what);
    }

    /** Broken JSON, an unknown type or a missing reference. */
    void error(String what) {
        powerFailed = true;
        CreRaces.LOGGER.error("Origins bridge: {} in {}: {}", power, origin, what);
    }

    void summary() {
        CreRaces.LOGGER.info("Origins bridge: {}: {} powers translated, {} approximated, {} skipped, {} failed",
                origin, translated, approximated, skipped, failed);
    }
}
