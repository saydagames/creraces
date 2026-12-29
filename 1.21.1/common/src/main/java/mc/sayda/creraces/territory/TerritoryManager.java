package mc.sayda.creraces.territory;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RaceRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.*;
import java.util.function.Predicate;

/** Claims, root blocks and diplomacy between races, saved with the overworld. */
public class TerritoryManager extends SavedData {

    private static final String DATA_ID = "creraces_territory";

    private static volatile TerritoryManager INSTANCE;

    public static TerritoryManager get() {
        if (INSTANCE == null) INSTANCE = new TerritoryManager();
        return INSTANCE;
    }

    /** Chunk positions are the same in each dimension, so this includes it. */
    public record ClaimPos(ResourceKey<Level> dimension, long chunk) {
        static ClaimPos of(Level level, ChunkPos chunk) {
            return new ClaimPos(level.dimension(), chunk.toLong());
        }
    }

    private final Map<ClaimPos, ClaimData> claims = new HashMap<>();
    private final Map<ResourceLocation, ClanData> diplomacy = new HashMap<>();

    // Chunks held by each root block, both claimed by it and before it
    private final Map<GlobalPos, RootAnchorData> rootAnchors = new HashMap<>();

    private static final class RootAnchorData {
        Set<ClaimPos> newClaims;
        Set<ClaimPos> preExisting;
        RootAnchorData(Set<ClaimPos> newClaims, Set<ClaimPos> preExisting) {
            this.newClaims = newClaims;
            this.preExisting = preExisting;
        }
    }

    // For the messages when entering territory, not saved
    private final Map<UUID, ClaimPos> lastChunks = new HashMap<>();

    public enum ClaimResultType {
        SUCCESS, UNCLAIM_SUCCESS, INVALID_BIOME, ENEMY_TERRITORY, INSIDE_OWN_TERRITORY, INSUFFICIENT_COINS,
        ANCHOR_CHUNK, OUT_OF_RANGE, NOT_LEADER, MAX_NODES_REACHED, TERRITORY_DISABLED
    }

    public static final class ClaimResult {
        public final ClaimResultType type;
        /** Chunks that were claimed. */
        public final Set<ClaimPos> newClaims;
        /** Chunks the race already had. */
        public final Set<ClaimPos> preExistingClaims;

        private ClaimResult(ClaimResultType type, Set<ClaimPos> newClaims, Set<ClaimPos> preExistingClaims) {
            this.type = type;
            this.newClaims = newClaims;
            this.preExistingClaims = preExistingClaims;
        }

        static ClaimResult success(Set<ClaimPos> newClaims, Set<ClaimPos> preExisting) {
            return new ClaimResult(ClaimResultType.SUCCESS, newClaims, preExisting);
        }

        static ClaimResult insideOwn(Set<ClaimPos> preExisting) {
            return new ClaimResult(ClaimResultType.INSIDE_OWN_TERRITORY, Collections.emptySet(), preExisting);
        }

        /** A failed claim. */
        static ClaimResult refused(ClaimResultType reason) {
            return new ClaimResult(reason, Collections.emptySet(), Collections.emptySet());
        }
    }

    /** From all dimensions. */
    public Map<ClaimPos, ClaimData> getClaims() {
        return Collections.unmodifiableMap(claims);
    }

    @Nullable
    public ClaimData getClaimAt(Level level, ChunkPos chunk) {
        return claims.get(ClaimPos.of(level, chunk));
    }

    /**
     * Claims the chunks around {@code center} in the configured radius, except ones {@code include}
     * returns false for. Returns INSIDE_OWN_TERRITORY if the race already had all of them. Chunks
     * of other races make it fail with ENEMY_TERRITORY if TERRITORY_INTER_RACE_BLOCKING is on,
     * otherwise they are taken over.
     */
    public ClaimResult claimIsland(Level level, ResourceLocation raceId, ChunkPos center, UUID claimerUUID,
            Predicate<ChunkPos> include) {
        // Players can only have so many root blocks
        int maxNodes = CreRacesConfig.TERRITORY_MAX_NODES_PER_PLAYER.get();
        if (maxNodes > 0) {
            long playerNodeCount = rootAnchors.values().stream()
                .filter(rad -> rad.newClaims.stream().anyMatch(k -> {
                    ClaimData cd = claims.get(k);
                    return cd != null && claimerUUID.equals(cd.getOwnerUUID());
                }))
                .count();
            if (playerNodeCount >= maxNodes) return ClaimResult.refused(ClaimResultType.MAX_NODES_REACHED);
        }

        boolean interRaceBlocking = CreRacesConfig.TERRITORY_INTER_RACE_BLOCKING.get();

        ClaimData existingCenter = getClaimAt(level, center);
        if (interRaceBlocking && existingCenter != null && !existingCenter.getRaceId().equals(raceId)) {
            return ClaimResult.refused(ClaimResultType.ENEMY_TERRITORY);
        }

        int radius = CreRacesConfig.TERRITORY_DEFAULT_CLAIM_RADIUS.get();
        // Check for other races first
        if (interRaceBlocking) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    ChunkPos cp = new ChunkPos(center.x + dx, center.z + dz);
                    if (!include.test(cp)) continue;
                    ClaimData cd = getClaimAt(level, cp);
                    if (cd != null && !cd.getRaceId().equals(raceId)) {
                        return ClaimResult.refused(ClaimResultType.ENEMY_TERRITORY);
                    }
                }
            }
        }

        // Then claim
        Set<ClaimPos> newClaims = new HashSet<>();
        Set<ClaimPos> preExisting = new HashSet<>();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                ChunkPos cp = new ChunkPos(center.x + dx, center.z + dz);
                if (!include.test(cp)) continue;
                ClaimPos pos = ClaimPos.of(level, cp);
                ClaimData existing = claims.get(pos);
                if (existing != null && existing.getRaceId().equals(raceId)) {
                    preExisting.add(pos);
                    continue;
                }
                removeClaim(pos);
                claims.put(pos, new ClaimData(raceId, false, claimerUUID));
                newClaims.add(pos);
            }
        }

        if (newClaims.isEmpty()) return ClaimResult.insideOwn(preExisting);
        setDirty();
        return ClaimResult.success(newClaims, preExisting);
    }

    /** For the territory map. */
    public ClaimResult claimChunk(Level level, ResourceLocation raceId, ChunkPos chunk, UUID claimerUUID,
            int pricePaid) {
        ClaimPos pos = ClaimPos.of(level, chunk);
        ClaimData existing = claims.get(pos);
        if (existing != null) {
            if (existing.getRaceId().equals(raceId)) return ClaimResult.insideOwn(Set.of(pos));
            return ClaimResult.refused(ClaimResultType.ENEMY_TERRITORY);
        }
        claims.put(pos, new ClaimData(raceId, false, claimerUUID, pricePaid));
        setDirty();
        return ClaimResult.success(Set.of(pos), Collections.emptySet());
    }

    public boolean unclaimChunk(Level level, ResourceLocation raceId, ChunkPos chunk) {
        ClaimData cd = getClaimAt(level, chunk);
        if (cd == null || !cd.getRaceId().equals(raceId)) return false;
        if (cd.isPersistent()) return false;
        return removeClaim(ClaimPos.of(level, chunk));
    }

    /** Only if the player owns it, also for persistent ones. */
    public boolean unclaimOwnChunk(Level level, UUID callerUUID, ChunkPos chunk) {
        ClaimData cd = getClaimAt(level, chunk);
        if (cd == null || !callerUUID.equals(cd.getOwnerUUID())) return false;
        return removeClaim(ClaimPos.of(level, chunk));
    }

    /** For admins, also for persistent ones. */
    public boolean forceUnclaimChunk(Level level, ChunkPos chunk) {
        return removeClaim(ClaimPos.of(level, chunk));
    }

    /** Also removes it from all root blocks, or removing one of them later would remove the chunk's next claim. */
    private boolean removeClaim(ClaimPos pos) {
        if (claims.remove(pos) == null) return false;
        rootAnchors.values().removeIf(anchor -> {
            anchor.newClaims.remove(pos);
            anchor.preExisting.remove(pos);
            return anchor.newClaims.isEmpty() && anchor.preExisting.isEmpty();
        });
        setDirty();
        return true;
    }

    /**
     * Called when a root block is placed. Makes the chunks persistent and stores which of them are
     * new, for when it's removed.
     */
    public void placeRootBlock(Level level, BlockPos rootPos, Set<ClaimPos> newClaims, Set<ClaimPos> preExisting) {
        Set<ClaimPos> anchoredNew = pin(newClaims);
        Set<ClaimPos> anchoredPre = pin(preExisting);
        if (!anchoredNew.isEmpty() || !anchoredPre.isEmpty()) {
            rootAnchors.put(GlobalPos.of(level.dimension(), rootPos.immutable()),
                    new RootAnchorData(anchoredNew, anchoredPre));
            setDirty();
        }
    }

    /** Makes claims persistent and returns them. */
    private Set<ClaimPos> pin(Set<ClaimPos> chunks) {
        Set<ClaimPos> pinned = new HashSet<>();
        for (ClaimPos pos : chunks) {
            ClaimData cd = claims.get(pos);
            if (cd != null) {
                claims.put(pos, new ClaimData(cd.getRaceId(), true, cd.getOwnerUUID(), cd.getPricePaid()));
                pinned.add(pos);
            }
        }
        return pinned;
    }

    /**
     * Called when a root block is removed. Unclaims the chunks it claimed and makes the others
     * non-persistent, unless another root holds them too.
     */
    public void removeRootBlock(Level level, BlockPos rootPos) {
        RootAnchorData data = rootAnchors.remove(GlobalPos.of(level.dimension(), rootPos));
        if (data == null) return;
        Set<ClaimPos> stillPinned = pinnedChunks();
        for (ClaimPos pos : data.newClaims) {
            if (!stillPinned.contains(pos)) claims.remove(pos);
        }
        for (ClaimPos pos : data.preExisting) {
            if (!stillPinned.contains(pos)) unpin(pos);
        }
        setDirty();
    }

    /** For admins, in all dimensions. */
    public void unclaimAllForRace(ResourceLocation raceId) {
        claimsWhere(claim -> claim.getRaceId().equals(raceId)).forEach(this::removeClaim);
    }

    private Set<ClaimPos> claimsWhere(Predicate<ClaimData> test) {
        Set<ClaimPos> matching = new HashSet<>();
        claims.forEach((pos, claim) -> {
            if (test.test(claim)) matching.add(pos);
        });
        return matching;
    }

    /**
     * Called when a player's race changes. Removes all their claims and root blocks. Chunks of
     * other players held by those become non-persistent, unless another root holds them too.
     */
    public void unclaimAllForPlayer(UUID playerUUID) {
        Set<ClaimPos> owned = claimsWhere(claim -> playerUUID.equals(claim.getOwnerUUID()));
        if (owned.isEmpty()) return;
        owned.forEach(claims::remove);

        Set<ClaimPos> unpinned = new HashSet<>();
        rootAnchors.values().removeIf(anchor -> {
            // Same check as for the node limit
            if (!Collections.disjoint(anchor.newClaims, owned)) {
                unpinned.addAll(anchor.newClaims);
                unpinned.addAll(anchor.preExisting);
                return true;
            }
            anchor.newClaims.removeAll(owned);
            anchor.preExisting.removeAll(owned);
            return anchor.newClaims.isEmpty() && anchor.preExisting.isEmpty();
        });
        unpinned.removeAll(pinnedChunks());
        unpinned.forEach(this::unpin);
        setDirty();
    }

    /** All chunks held by a root block. */
    private Set<ClaimPos> pinnedChunks() {
        Set<ClaimPos> pinned = new HashSet<>();
        for (RootAnchorData anchor : rootAnchors.values()) {
            pinned.addAll(anchor.newClaims);
            pinned.addAll(anchor.preExisting);
        }
        return pinned;
    }

    /** Makes the claim non-persistent, so it can be unclaimed. */
    private void unpin(ClaimPos pos) {
        ClaimData cd = claims.get(pos);
        if (cd != null) claims.put(pos, new ClaimData(cd.getRaceId(), false, cd.getOwnerUUID(), cd.getPricePaid()));
    }

    public ClanData getOrCreateClan(ResourceLocation raceId) {
        ClanData existing = diplomacy.get(raceId);
        if (existing != null) return existing;
        ClanData created = new ClanData(raceId);
        diplomacy.put(raceId, created);
        setDirty();
        return created;
    }

    public ClanData getClanOrEmpty(ResourceLocation raceId) {
        ClanData existing = diplomacy.get(raceId);
        return existing != null ? existing : new ClanData(raceId);
    }

    public DiplomacyStatus getDiplomacy(ResourceLocation raceA, ResourceLocation raceB) {
        ClanData clan = diplomacy.get(raceA);
        if (clan == null) return DiplomacyStatus.NEUTRAL;
        return clan.getRelation(raceB);
    }

    public void setDiplomacy(ResourceLocation raceA, ResourceLocation raceB, DiplomacyStatus status) {
        ClanData clan = getOrCreateClan(raceA);
        clan.setRelation(raceB, status);
        if (clan.getRelations().isEmpty()) diplomacy.remove(raceA);
        setDirty();
    }

    public void clearPlayerTracking(UUID playerUUID) {
        lastChunks.remove(playerUUID);
    }

    /** Shows a message when a player enters or leaves territory. */
    public void tick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            UUID playerId = player.getUUID();
            ClaimPos current = ClaimPos.of(player.level(), player.chunkPosition());
            ClaimPos last = lastChunks.put(playerId, current);

            if (last == null || last.equals(current)) continue;

            ResourceLocation newRace = raceAt(current);
            ResourceLocation oldRace = raceAt(last);

            if (Objects.equals(newRace, oldRace)) continue;

            ResourceLocation myRace = DataUtils.getVariables(player)
                    .map(IPlayerVariables::getRace)
                    .orElse(null);

            MutableComponent msg = null;

            if (newRace != null) {
                String name = raceName(newRace);
                if (newRace.equals(myRace)) {
                    msg = Component.translatable("msg.creraces.territory.entered_own", name);
                } else {
                    DiplomacyStatus rel = myRace != null ? getDiplomacy(myRace, newRace) : DiplomacyStatus.NEUTRAL;
                    String key = switch (rel) {
                        case ALLY -> "msg.creraces.territory.entered_ally";
                        case ENEMY -> "msg.creraces.territory.entered_enemy";
                        case NEUTRAL -> "msg.creraces.territory.entered_neutral";
                    };
                    msg = Component.translatable(key, name);
                }
            } else if (oldRace != null && oldRace.equals(myRace)) {
                msg = Component.translatable("msg.creraces.territory.left", raceName(oldRace));
            }

            if (msg != null && CreRacesConfig.TERRITORY_ENTRY_MESSAGES.get())
                player.displayClientMessage(msg, true);
        }
    }

    @Nullable
    private ResourceLocation raceAt(ClaimPos pos) {
        ClaimData claim = claims.get(pos);
        return claim != null ? claim.getRaceId() : null;
    }

    private static String raceName(ResourceLocation raceId) {
        Race race = RaceRegistry.get(raceId);
        return race != null ? race.name().getString() : raceId.getPath();
    }

    // Saved as <world>/data/creraces_territory.dat

    public static void load(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        // No datafixer, NeoForge and Fabric API allow null here
        SavedData.Factory<TerritoryManager> factory = new SavedData.Factory<>(
                TerritoryManager::new,
                (tag, registries) -> fromTag(tag),
                null);
        INSTANCE = overworld.getDataStorage().computeIfAbsent(factory, DATA_ID);
        CreRaces.LOGGER.info("Loaded territory data: {} claims, {} diplomacy records, {} root anchors",
                INSTANCE.claims.size(), INSTANCE.diplomacy.size(), INSTANCE.rootAnchors.size());
    }

    /** Saves right away and not with the next autosave. */
    public static void save(MinecraftServer server) {
        if (INSTANCE != null) {
            INSTANCE.setDirty();
            server.overworld().getDataStorage().save();
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag claimsTag = new ListTag();
        claims.forEach((pos, claim) -> {
            CompoundTag claimTag = serializeClaim(claim);
            claimTag.putString("dimension", pos.dimension().location().toString());
            claimTag.putLong("chunk", pos.chunk());
            claimsTag.add(claimTag);
        });
        tag.put("claims", claimsTag);

        CompoundTag diplomacyTag = new CompoundTag();
        for (Map.Entry<ResourceLocation, ClanData> e : diplomacy.entrySet()) {
            diplomacyTag.put(e.getKey().toString(), serializeClan(e.getValue()));
        }
        tag.put("diplomacy", diplomacyTag);

        // The chunks are always in the root's dimension
        ListTag anchorsTag = new ListTag();
        rootAnchors.forEach((root, anchor) -> {
            CompoundTag anchorTag = new CompoundTag();
            anchorTag.putString("dimension", root.dimension().location().toString());
            anchorTag.putLong("root", root.pos().asLong());
            anchorTag.put("new", chunkArray(anchor.newClaims));
            anchorTag.put("pre", chunkArray(anchor.preExisting));
            anchorsTag.add(anchorTag);
        });
        tag.put("rootAnchors", anchorsTag);
        return tag;
    }

    public static TerritoryManager fromTag(CompoundTag tag) {
        TerritoryManager tm = new TerritoryManager();

        for (Tag entry : tag.getList("claims", Tag.TAG_COMPOUND)) {
            CompoundTag claimTag = (CompoundTag) entry;
            try {
                tm.claims.put(new ClaimPos(dimensionOf(claimTag), claimTag.getLong("chunk")),
                        deserializeClaim(claimTag));
            } catch (Exception ex) {
                CreRaces.LOGGER.warn("Skipping malformed claim {}: {}", claimTag, ex.getMessage());
            }
        }

        CompoundTag diplomacyTag = tag.getCompound("diplomacy");
        for (String key : diplomacyTag.getAllKeys()) {
            try {
                ResourceLocation raceId = ResourceLocation.parse(key);
                tm.diplomacy.put(raceId, deserializeClan(raceId, diplomacyTag.getCompound(key)));
            } catch (Exception ex) {
                CreRaces.LOGGER.warn("Skipping malformed diplomacy '{}': {}", key, ex.getMessage());
            }
        }

        for (Tag entry : tag.getList("rootAnchors", Tag.TAG_COMPOUND)) {
            CompoundTag anchorTag = (CompoundTag) entry;
            try {
                ResourceKey<Level> dimension = dimensionOf(anchorTag);
                tm.rootAnchors.put(GlobalPos.of(dimension, BlockPos.of(anchorTag.getLong("root"))),
                        new RootAnchorData(chunkSet(dimension, anchorTag.getLongArray("new")),
                                chunkSet(dimension, anchorTag.getLongArray("pre"))));
            } catch (Exception ex) {
                CreRaces.LOGGER.warn("Skipping malformed root anchor {}: {}", anchorTag, ex.getMessage());
            }
        }

        return tm;
    }

    private static ResourceKey<Level> dimensionOf(CompoundTag tag) {
        return ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(tag.getString("dimension")));
    }

    private static LongArrayTag chunkArray(Set<ClaimPos> chunks) {
        return new LongArrayTag(chunks.stream().mapToLong(ClaimPos::chunk).toArray());
    }

    private static Set<ClaimPos> chunkSet(ResourceKey<Level> dimension, long[] chunks) {
        Set<ClaimPos> set = new HashSet<>();
        for (long chunk : chunks) set.add(new ClaimPos(dimension, chunk));
        return set;
    }

    private static CompoundTag serializeClaim(ClaimData c) {
        CompoundTag tag = new CompoundTag();
        tag.putString("race", c.getRaceId().toString());
        tag.putBoolean("persistent", c.isPersistent());
        if (c.getOwnerUUID() != null) tag.putString("owner", c.getOwnerUUID().toString());
        if (c.getPricePaid() > 0) tag.putInt("price", c.getPricePaid());
        return tag;
    }

    private static ClaimData deserializeClaim(CompoundTag tag) {
        ResourceLocation race = ResourceLocation.parse(tag.getString("race"));
        boolean persistent = tag.getBoolean("persistent");
        UUID owner = tag.contains("owner") ? UUID.fromString(tag.getString("owner")) : null;
        int price = tag.contains("price") ? tag.getInt("price") : 0;
        return new ClaimData(race, persistent, owner, price);
    }

    private static CompoundTag serializeClan(ClanData c) {
        CompoundTag tag = new CompoundTag();
        CompoundTag relations = new CompoundTag();
        for (Map.Entry<ResourceLocation, DiplomacyStatus> e : c.getRelations().entrySet()) {
            relations.putString(e.getKey().toString(), e.getValue().name());
        }
        tag.put("relations", relations);
        return tag;
    }

    private static ClanData deserializeClan(ResourceLocation raceId, CompoundTag tag) {
        ClanData c = new ClanData(raceId);
        CompoundTag relations = tag.getCompound("relations");
        for (String key : relations.getAllKeys()) {
            try {
                c.setRelation(ResourceLocation.parse(key), DiplomacyStatus.valueOf(relations.getString(key)));
            } catch (Exception ex) {
                CreRaces.LOGGER.warn("Skipping malformed diplomacy entry '{}'", key);
            }
        }
        return c;
    }
}
