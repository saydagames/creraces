package mc.sayda.creraces.spellcraft;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RaceRegistry;
import mc.sayda.creraces.race.ResourceType;
import mc.sayda.creraces.registry.ModAttributes;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Limits and progress of spellcasting. Only races with mana can cast. Casting gives XP, levels give
 * points for pools, and prestige levels allow one more area and function per spell.
 */
@SuppressWarnings("null")
public final class Spellcasting {
    private Spellcasting() {
    }

    public static boolean canUseMagic(Player player) {
        return DataUtils.getVariables(player).map(vars -> {
            Race race = RaceRegistry.get(vars.getRace());
            return race != null && race.resourceType() == ResourceType.MANA;
        }).orElse(false);
    }

    public static SpellBook book(Player player) {
        return DataUtils.getVariables(player).map(IPlayerVariables::getSpellBook).orElseGet(SpellBook::new);
    }

    /** From the config plus the player's own, up to the cap. */
    public static int poolPoints(SpellBook book, SpellPool pool) {
        int start = configured(pool, true);
        if (!CreRacesConfig.SPELL_LEVELING_ENABLED.get()) {
            return start;
        }
        return Math.min(configured(pool, false), start + book.spentPoints(pool));
    }

    public static int poolCap(SpellPool pool) {
        return configured(pool, false);
    }

    /** Maximum areas, and maximum functions, in one spell at this level. */
    public static int maxComponents(SpellBook book) {
        int prestige = CreRacesConfig.SPELL_LEVELING_ENABLED.get()
                ? book.level() / Math.max(1, CreRacesConfig.SPELL_PRESTIGE_INTERVAL.get())
                : 0;
        return Math.min(CreRacesConfig.SPELL_MAX_COMPONENTS.get(), 1 + prestige);
    }

    /** The limits for this player's spells. */
    public static SpellCost.Limits limits(Player player) {
        SpellBook book = book(player);
        Map<SpellPool, Integer> pools = new EnumMap<>(SpellPool.class);
        for (SpellPool pool : SpellPool.values()) {
            pools.put(pool, poolPoints(book, pool));
        }
        return new SpellCost.Limits(player.getAttributeValue(ModAttributes.SPELL_BALANCE.get()), pools,
                maxComponents(book));
    }

    public static double xpForNextLevel(int level) {
        return CreRacesConfig.SPELL_XP_BASE.get() * Math.pow(CreRacesConfig.SPELL_XP_GROWTH.get(), level - 1);
    }

    /** Each level gives a point. */
    public static void grantXp(ServerPlayer player, double amount) {
        if (!CreRacesConfig.SPELL_LEVELING_ENABLED.get() || amount <= 0) {
            return;
        }
        SpellBook book = book(player);
        int maxLevel = CreRacesConfig.SPELL_MAX_LEVEL.get();
        double xp = book.xp() + amount;
        int gained = 0;
        while (book.level() < maxLevel && xp >= xpForNextLevel(book.level())) {
            xp -= xpForNextLevel(book.level());
            book.setLevel(book.level() + 1);
            book.setUnspentPoints(book.unspentPoints() + 1);
            gained++;
        }
        book.setXp(book.level() < maxLevel ? xp : 0);
        if (gained > 0) {
            player.displayClientMessage(Component.translatable("msg.creraces.spell_level_up", book.level())
                    .withStyle(ChatFormatting.LIGHT_PURPLE), false);
            player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS,
                    0.6f, 1.4f);
        }
        BoundaryHandler.resyncVariables(player, player);
    }

    /** Can't be undone. Returns false without a point or if the pool is full. */
    public static boolean spendPoint(SpellBook book, SpellPool pool) {
        if (book.unspentPoints() <= 0 || poolPoints(book, pool) >= configured(pool, false)) {
            return false;
        }
        book.setUnspentPoints(book.unspentPoints() - 1);
        book.setSpentPoints(pool, book.spentPoints(pool) + 1);
        return true;
    }

    /**
     * Teaches a spell if the player could cast it, unless it has the same trigger as one they know.
     * Sends a message either way.
     */
    public static boolean learn(ServerPlayer player, JsonObject json) {
        if (!canUseMagic(player)) {
            refuse(player, Component.translatable("msg.creraces.spell_no_magic"));
            return false;
        }
        SpellcraftingData data = SpellcraftingData.current();
        Spell spell;
        try {
            spell = Spell.fromJson(json, data);
        } catch (JsonParseException | IllegalStateException e) {
            refuse(player, Component.translatable("msg.creraces.spell_unreadable"));
            return false;
        }
        SpellCost.Result result = SpellCost.evaluate(spell, data, limits(player));
        if (!result.problems().isEmpty()) {
            refuse(player, Component.translatable("msg.creraces.spell_cannot_learn", spell.name(),
                    result.problems().get(0)));
            return false;
        }
        if (!result.castable()) {
            refuse(player, Component.translatable("msg.creraces.spell_too_complex", spell.name(),
                    String.format("%+.1f", result.total())));
            return false;
        }
        SpellBook book = book(player);
        if (book.spells().size() >= CreRacesConfig.SPELL_MAX_KNOWN.get()) {
            refuse(player, Component.translatable("msg.creraces.spell_book_full"));
            return false;
        }
        for (SpellBook.Entry known : book.spells()) {
            Spell other;
            try {
                other = known.spell(data);
            } catch (JsonParseException | IllegalStateException e) {
                continue;
            }
            if (clashes(spell, other)) {
                refuse(player, Component.translatable("msg.creraces.spell_trigger_taken", spell.name(), known.name()));
                return false;
            }
        }
        book.add(json);
        BoundaryHandler.resyncVariables(player, player);
        player.displayClientMessage(Component.translatable("msg.creraces.spell_learned", spell.name())
                .withStyle(ChatFormatting.LIGHT_PURPLE), false);
        return true;
    }

    public static boolean forget(ServerPlayer player, UUID id) {
        if (!book(player).remove(id)) {
            return false;
        }
        BoundaryHandler.resyncVariables(player, player);
        return true;
    }

    /** Whether the same input would cast both. */
    static boolean clashes(Spell first, Spell second) {
        if (first.trigger() instanceof Spell.Ritual a && second.trigger() instanceof Spell.Ritual b) {
            return PointCloudMatcher.matches(a.strokes(), a.candles(), b, 0);
        }
        if (!Objects.equals(first.conduit(), second.conduit())) {
            return false;
        }
        if (first.trigger() instanceof Spell.Vocal a && second.trigger() instanceof Spell.Vocal b) {
            return a.phrase().equalsIgnoreCase(b.phrase());
        }
        if (first.trigger() instanceof Spell.Gesture a && second.trigger() instanceof Spell.Gesture b) {
            return GestureRecognizer.matches(a.points(), b.points());
        }
        return false;
    }

    private static void refuse(ServerPlayer player, Component message) {
        player.displayClientMessage(message.copy().withStyle(ChatFormatting.RED), false);
    }

    private static int configured(SpellPool pool, boolean start) {
        Supplier<Integer> value = switch (pool) {
            case AREA -> start ? CreRacesConfig.SPELL_POOL_START_AREA : CreRacesConfig.SPELL_POOL_MAX_AREA;
            case STRENGTH -> start ? CreRacesConfig.SPELL_POOL_START_STRENGTH : CreRacesConfig.SPELL_POOL_MAX_STRENGTH;
            case DURATION -> start ? CreRacesConfig.SPELL_POOL_START_DURATION : CreRacesConfig.SPELL_POOL_MAX_DURATION;
            case TIME -> start ? CreRacesConfig.SPELL_POOL_START_TIME : CreRacesConfig.SPELL_POOL_MAX_TIME;
            case MANA -> start ? CreRacesConfig.SPELL_POOL_START_MANA : CreRacesConfig.SPELL_POOL_MAX_MANA;
            case ORIGIN -> start ? CreRacesConfig.SPELL_POOL_START_ORIGIN : CreRacesConfig.SPELL_POOL_MAX_ORIGIN;
        };
        return value.get();
    }
}
