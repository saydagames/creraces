package mc.sayda.creraces.item;

import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.entity.GoblinTurretEntity;
import mc.sayda.creraces.race.RacePassives;
import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.registry.ModSounds;
import mc.sayda.creraces.util.TargetList;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * A packed turret, for races with creraces:can_control_turrets. Limited per player by turret_limit.
 * <p>Keeps the turret's tier, rounds, name and target list. New ones are fully loaded, and a
 * crate's custom name becomes the turret's.
 */
public class TurretCrateItem extends Item {
    private static final String KIND_KEY = "Turret";
    private static final String ROUNDS_KEY = "Rounds";
    private static final String TARGETS_KEY = "Targets";

    public TurretCrateItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (!RacePassives.of(player).canControlTurrets()) {
            if (!context.getLevel().isClientSide()) {
                player.sendOverlayMessage(Component.translatable("msg.creraces.turret.cannot_control"));
            }
            return InteractionResult.FAIL;
        }
        if (!(context.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }

        int limit = CreRacesConfig.ENTITY_TURRET_LIMIT.get();
        if (GoblinTurretEntity.countOwnedBy(level.getServer(), player.getUUID()) >= limit) {
            player.sendOverlayMessage(Component.translatable("msg.creraces.turret.limit", limit));
            return InteractionResult.FAIL;
        }

        ItemStack crate = context.getItemInHand();
        GoblinTurretEntity.Kind kind = packedKind(crate);
        if (kind == null) {
            kind = GoblinTurretEntity.Kind.BASIC;
        }
        EntityType<GoblinTurretEntity> type = GoblinTurretEntity.typeOf(kind);
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        double x = pos.getX() + 0.5;
        double z = pos.getZ() + 0.5;
        if (!level.noCollision(type.getDimensions().makeBoundingBox(x, pos.getY(), z))) {
            return InteractionResult.FAIL;
        }
        GoblinTurretEntity turret = type.create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (turret == null) {
            return InteractionResult.FAIL;
        }
        turret.snapTo(x, pos.getY(), z, player.getYRot(), 0);
        turret.setYHeadRot(player.getYRot());
        turret.claim(player);
        turret.setRounds(packedRounds(crate));
        CompoundTag packed = packedData(crate);
        if (packed != null) {
            turret.targets().copyFrom(TargetList.load(packed.getCompoundOrEmpty(TARGETS_KEY)));
        }
        Component name = customName(crate);
        if (name != null) {
            turret.setCustomName(name);
        }
        level.addFreshEntity(turret);
        level.playSound(null, pos, ModSounds.UNLOADING.get(), SoundSource.NEUTRAL, 0.4f, 1.0f);
        if (!player.getAbilities().instabuild) {
            crate.shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    /** {@code name} can be null. */
    public static ItemStack packed(GoblinTurretEntity.Kind kind, int rounds, @Nullable Component name,
            TargetList targets) {
        ItemStack crate = new ItemStack(ModItems.TURRET_CRATE.get());
        CompoundTag tag = new CompoundTag();
        tag.putString(KIND_KEY, kind.name().toLowerCase(Locale.ROOT));
        tag.putInt(ROUNDS_KEY, rounds);
        tag.put(TARGETS_KEY, targets.save());
        setPackedData(crate, tag);
        if (name != null) {
            setCustomName(crate, name);
        }
        return crate;
    }

    /** Null for a new crate. */
    @Nullable
    public static GoblinTurretEntity.Kind packedKind(ItemStack crate) {
        CompoundTag tag = packedData(crate);
        if (tag == null) {
            return null;
        }
        for (GoblinTurretEntity.Kind kind : GoblinTurretEntity.Kind.values()) {
            if (kind.name().equalsIgnoreCase(tag.getStringOr(KIND_KEY, ""))) {
                return kind;
            }
        }
        return null;
    }

    /** New crates are fully loaded. */
    public static int packedRounds(ItemStack crate) {
        CompoundTag tag = packedData(crate);
        return tag == null ? GoblinTurretEntity.CAPACITY : tag.getIntOr(ROUNDS_KEY, 0);
    }

    @Nullable
    private static CompoundTag packedData(ItemStack crate) {
        CustomData data = crate.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().contains(KIND_KEY) ? data.copyTag() : null;
    }

    private static void setPackedData(ItemStack crate, CompoundTag tag) {
        crate.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    @Nullable
    private static Component customName(ItemStack crate) {
        return crate.get(DataComponents.CUSTOM_NAME);
    }

    private static void setCustomName(ItemStack crate, Component name) {
        crate.set(DataComponents.CUSTOM_NAME, name);
    }

    @Override
    public void appendHoverText(ItemStack crate, TooltipContext context, TooltipDisplay display,
            Consumer<Component> tooltip, TooltipFlag flag) {
        GoblinTurretEntity.Kind kind = packedKind(crate);
        if (kind != null) {
            tooltip.accept(Component.translatable(GoblinTurretEntity.typeOf(kind).getDescriptionId())
                    .withStyle(ChatFormatting.GRAY));
            tooltip.accept(Component.translatable("msg.creraces.ammo.rounds", packedRounds(crate),
                    GoblinTurretEntity.CAPACITY).withStyle(ChatFormatting.GRAY));
        }
    }
}
