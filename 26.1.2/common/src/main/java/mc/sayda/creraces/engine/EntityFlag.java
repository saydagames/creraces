package mc.sayda.creraces.engine;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.util.RaceUtils;
import mc.sayda.creraces.util.SpiritRealmUtils;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * Flags for the flag condition and set_flag. Players have them in their race data, other entities
 * as a "creraces:&lt;flag&gt;" tag.
 */
public enum EntityFlag {
    IN_SPIRIT_REALM("in_spirit_realm"),
    MINI_BUILD("mini_build"),
    /** Show mini blocks with full size textures. */
    MINI_BUILD_FULL_SCALE("mini_build_full_scale"),
    /** Place large blocks (see LargeBuild). */
    LARGE_BUILD("large_build"),
    /** Mine 2×2×2 blocks at once (see LargeMining). */
    LARGE_MINE("large_mine"),
    /** Always true for spirit races. */
    SPIRIT("spirit"),
    /** Also true for mini races, and at Mini size (see RaceUtils.isMini). */
    MINI("mini"),
    /** Also true for large races, and at Large size (see RaceUtils.isLarge). */
    LARGE("large"),
    /** Read-only, use the morph action to change it. */
    MORPHED("morphed");

    private final String id;

    EntityFlag(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public boolean isWritable() {
        return this != MORPHED;
    }

    public boolean get(LivingEntity entity) {
        if (!(entity instanceof Player player)) {
            return entity.entityTags().contains(tag());
        }
        if (this == SPIRIT) {
            return RaceUtils.isSpirit(player);
        }
        if (this == MINI) {
            return RaceUtils.isMini(player);
        }
        if (this == LARGE) {
            return RaceUtils.isLarge(player);
        }
        return DataUtils.getVariables(player).map(this::read).orElse(false);
    }

    /** Mini build can't be turned on in blacklisted dimensions. */
    public void set(LivingEntity entity, boolean value) {
        if (!(entity instanceof Player player)) {
            if (value) {
                entity.addTag(tag());
            } else {
                entity.removeTag(tag());
            }
            return;
        }
        if (this == IN_SPIRIT_REALM) {
            SpiritRealmUtils.setInSpiritRealm(player, value);
            return;
        }
        DataUtils.getVariables(player).ifPresent(vars -> {
            boolean next = value;
            if (this == MINI_BUILD && CreRacesConfig.MINI_BUILD_DIMENSION_BLACKLIST.get()
                    .contains(player.level().dimension().identifier().toString())) {
                next = false;
            }
            if (read(vars) == next) {
                return;
            }
            switch (this) {
                case MINI_BUILD -> vars.setMiniBuild(next);
                case MINI_BUILD_FULL_SCALE -> vars.setMiniBuildFullScale(next);
                case LARGE_BUILD -> vars.setLargeBuild(next);
                case LARGE_MINE -> vars.setLargeMine(next);
                case SPIRIT -> vars.setSpirit(next);
                case MINI -> vars.setMini(next);
                case LARGE -> vars.setLarge(next);
                default -> {
                    return;
                }
            }
            // Changes how other players see this one, and the client needs it for large blocks
            BoundaryHandler.resyncForAllTrackers(player);
            BoundaryHandler.resyncVariables(player, player);
        });
    }

    private String tag() {
        return CreRaces.MODID + ":" + id;
    }

    private boolean read(IPlayerVariables vars) {
        return switch (this) {
            case MINI_BUILD -> vars.isMiniBuild();
            case MINI_BUILD_FULL_SCALE -> vars.isMiniBuildFullScale();
            case LARGE_BUILD -> vars.isLargeBuild();
            case LARGE_MINE -> vars.isLargeMine();
            case SPIRIT -> vars.isSpirit();
            case MINI -> vars.isMini();
            case LARGE -> vars.isLarge();
            case IN_SPIRIT_REALM -> vars.isInSpiritRealm();
            case MORPHED -> vars.isMorphed();
        };
    }

    @Nullable
    public static EntityFlag byId(String id) {
        for (EntityFlag flag : values()) {
            if (flag.id.equals(id)) {
                return flag;
            }
        }
        return null;
    }

    public static String knownIds() {
        StringBuilder ids = new StringBuilder();
        for (EntityFlag flag : values()) {
            ids.append(ids.isEmpty() ? "" : ", ").append(flag.id);
        }
        return ids.toString();
    }

    /** For set_flag's error message. */
    public static String writableIds() {
        StringBuilder ids = new StringBuilder();
        for (EntityFlag flag : values()) {
            if (flag.isWritable()) {
                ids.append(ids.isEmpty() ? "" : ", ").append(flag.id);
            }
        }
        return ids.toString();
    }
}
