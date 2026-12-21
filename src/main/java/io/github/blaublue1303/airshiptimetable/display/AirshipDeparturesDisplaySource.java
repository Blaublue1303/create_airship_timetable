package io.github.blaublue1303.airshiptimetable.display;

import java.util.ArrayList;
import java.util.List;

import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.source.StationSummaryDisplaySource;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import com.simibubi.create.content.trains.display.FlapDisplayBlockEntity;
import com.simibubi.create.content.trains.display.FlapDisplayLayout;
import com.simibubi.create.content.trains.display.FlapDisplaySection;
import com.simibubi.create.foundation.utility.CreateLang;

import io.github.blaublue1303.airshiptimetable.aal.AalBridge;
import io.github.blaublue1303.airshiptimetable.timetable.BoardEntry;
import io.github.blaublue1303.airshiptimetable.timetable.EtaText;
import io.github.blaublue1303.airshiptimetable.timetable.StationFilter;
import io.github.blaublue1303.airshiptimetable.timetable.TimetableCache;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;

/**
 * "Airship Departures": Create's train station board, filled with automated airships.
 *
 * <p>Configuration (station name filter, column sizes) and look are Create's own. The minutes column is two digits
 * wide, because airship flights often take longer than the 9 minutes a train board can show.
 */
public class AirshipDeparturesDisplaySource extends StationSummaryDisplaySource {
    /** Longest time the board shows in minutes; longer flights show "~". */
    private static final int MAX_MINUTES = 99;

    @Override
    public List<MutableComponent> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
        List<MutableComponent> lines = new ArrayList<>();
        for (BoardEntry entry : entries(context, stats.maxRows())) {
            lines.add(Component.empty()
                    .append(EtaText.of(entry.arrival()))
                    .append(" ")
                    .append(entry.shipName())
                    .append(destination(entry).isEmpty() ? "" : " > " + destination(entry)));
        }
        return lines.isEmpty() ? EMPTY : lines;
    }

    @Override
    public List<List<MutableComponent>> provideFlapDisplayText(DisplayLinkContext context, DisplayTargetStats stats) {
        boolean hasPlatform = context.sourceConfig().getString("Filter").contains("*");
        List<List<MutableComponent>> rows = new ArrayList<>();
        for (BoardEntry entry : entries(context, stats.maxRows())) {
            List<MutableComponent> row = new ArrayList<>();
            long ticks = entry.arrival().etaTicks();
            if (ticks < 0 || ticks >= (MAX_MINUTES + 1) * 1200L - 300) {
                row.add(WHITESPACE);
                row.add(UNPREDICTABLE);
            } else if (ticks < 200) {
                row.add(WHITESPACE);
                row.add(CreateLang.translateDirect("display_source.station_summary.now"));
            } else {
                int min = (int) (ticks / 1200);
                int sec = Mth.ceil((ticks / 20 % 60) / 15.0F) * 15;
                if (sec == 60) {
                    min++;
                    sec = 0;
                }
                row.add(min > 0 ? Component.literal(String.valueOf(min)) : WHITESPACE);
                row.add(min > 0
                        ? CreateLang.translateDirect("display_source.station_summary.minutes")
                        : CreateLang.translateDirect("display_source.station_summary.seconds", sec));
            }
            row.add(Component.literal(entry.shipName()));
            row.add(Component.literal(destination(entry)));
            if (hasPlatform) {
                row.add(Component.literal(platform(context.sourceConfig().getString("Filter"), entry.arrival().stationName())));
            }
            rows.add(row);
        }
        while (rows.size() < stats.maxRows()) {
            rows.add(hasPlatform ? EMPTY_ENTRY_5 : EMPTY_ENTRY_4);
        }
        return rows;
    }

    private static List<BoardEntry> entries(DisplayLinkContext context, int maxRows) {
        return TimetableCache.board(context.level().dimension(), StationFilter.of(context.sourceConfig().getString("Filter")), maxRows);
    }

    /** Shown in the destination column: the schedule's title, else the next station after this stop. */
    private static String destination(BoardEntry entry) {
        String title = entry.scheduleTitle();
        if (io.github.blaublue1303.airshiptimetable.Config.titleAsDestination() && title != null && !title.isBlank() && !title.equals("Airship Schedule")) {
            return title;
        }
        return entry.arrival().nextStationName();
    }

    /** Like Create: the parts of the station name that the "*" in the filter stands for. */
    private static String platform(String filter, String stationName) {
        String platform = stationName;
        for (String part : filter.split("\\*")) {
            if (!part.isEmpty()) {
                platform = platform.replace(part, "");
            }
        }
        return platform.replace("*", "?").trim();
    }

    @Override
    public void loadFlapDisplayLayout(DisplayLinkContext context, FlapDisplayBlockEntity flapDisplay, FlapDisplayLayout layout) {
        CompoundTag conf = context.sourceConfig();
        int nameColumn = conf.getInt("NameColumn");
        int platformColumn = conf.getInt("PlatformColumn");
        boolean hasPlatform = conf.getString("Filter").contains("*");
        String layoutName = "AirshipDepartures" + nameColumn + hasPlatform + platformColumn;
        if (layout.isLayout(layoutName)) {
            return;
        }
        float minutesWidth = 14.0F; // two digits
        float timeWidth = 20.0F;
        float gapSize = 8.0F;
        float totalSize = flapDisplay.xSize * 32.0F - 4.0F - gapSize * 2.0F - timeWidth - minutesWidth;
        float platformWidth = Math.min(platformColumn * 7.0F, totalSize - gapSize);
        platformWidth = (int) (platformWidth / 7.0F) * 7.0F;
        if (hasPlatform) {
            totalSize -= gapSize + platformWidth;
        }
        if (platformWidth == 0 && hasPlatform) {
            totalSize += gapSize;
        }
        int nameWidth = (int) (nameColumn / 100.0F * totalSize / 7.0F);
        int destinationWidth = Math.round((1.0F - nameColumn / 100.0F) * totalSize / 7.0F);

        List<FlapDisplaySection> sections = new ArrayList<>();
        sections.add(new FlapDisplaySection(minutesWidth, "numeric", false, false).rightAligned());
        sections.add(new FlapDisplaySection(timeWidth, "arrival_time", true, true));
        sections.add(new FlapDisplaySection(nameWidth * 7.0F, "alphabet", false, nameWidth > 0));
        sections.add(new FlapDisplaySection(destinationWidth * 7.0F, "alphabet", false,
                hasPlatform && destinationWidth > 0 && platformWidth > 0));
        if (hasPlatform) {
            sections.add(new FlapDisplaySection(platformWidth, "numeric", false, false).rightAligned());
        }
        layout.configure(layoutName, sections);
    }

    @Override
    protected String getTranslationKey() {
        return "airship_departures";
    }

    @Override
    public void populateData(DisplayLinkContext context) {
        CompoundTag conf = context.sourceConfig();
        if (!conf.contains("Filter")) {
            AalBridge.stationName(context.getSourceBlockEntity()).ifPresent(name -> conf.putString("Filter", name));
        }
        super.populateData(context); // column defaults; leaves an existing filter alone
    }
}
