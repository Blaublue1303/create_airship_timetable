package io.github.blaublue1303.airshiptimetable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import io.github.blaublue1303.airshiptimetable.timetable.StayMemory;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** What is kept in the world save: learned stay lengths and the stations each player watches. */
public final class TimetableData extends SavedData {
    private static final String NAME = "airshiptimetable";

    private final StayMemory stays = new StayMemory();
    public static final int MAX_WATCHES = 10;

    private final Map<UUID, List<String>> watches = new HashMap<>();

    public static TimetableData get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(new SavedData.Factory<>(TimetableData::new, TimetableData::load), NAME);
    }

    public StayMemory stays() {
        return stays;
    }

    public Map<UUID, List<String>> watches() {
        return watches;
    }

    private static TimetableData load(CompoundTag tag, HolderLookup.Provider registries) {
        TimetableData data = new TimetableData();
        for (Tag entry : tag.getList("stays", Tag.TAG_COMPOUND)) {
            CompoundTag stay = (CompoundTag) entry;
            data.stays.put(stay.getString("stop"), stay.getLongArray("ticks"));
        }
        CompoundTag watches = tag.getCompound("watches");
        for (String player : watches.getAllKeys()) {
            try {
                List<String> stations = new ArrayList<>();
                if (watches.contains(player, Tag.TAG_STRING)) {
                    stations.add(watches.getString(player)); // saved by 0.5.0, one station per player
                } else {
                    watches.getList(player, Tag.TAG_STRING).forEach(station -> stations.add(station.getAsString()));
                }
                if (!stations.isEmpty()) {
                    data.watches.put(UUID.fromString(player), stations);
                }
            } catch (IllegalArgumentException ignored) {
                // not a player id: drop it
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        stays.entries().forEach(entry -> {
            CompoundTag stay = new CompoundTag();
            stay.putString("stop", entry.getKey());
            stay.putLongArray("ticks", entry.getValue());
            list.add(stay);
        });
        tag.put("stays", list);
        CompoundTag players = new CompoundTag();
        watches.forEach((player, stations) -> {
            ListTag names = new ListTag();
            stations.forEach(station -> names.add(StringTag.valueOf(station)));
            players.put(player.toString(), names);
        });
        tag.put("watches", players);
        return tag;
    }
}
