package com.creatordash.data;

import com.creatordash.livestream.Livestream;
import com.creatordash.livestream.LivestreamRepository;
import com.creatordash.video.Video;
import com.creatordash.video.VideoRepository;
import java.util.Arrays;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CsvExportService {

    private final VideoRepository videoRepository;
    private final LivestreamRepository livestreamRepository;

    public CsvExportService(VideoRepository videoRepository, LivestreamRepository livestreamRepository) {
        this.videoRepository = videoRepository;
        this.livestreamRepository = livestreamRepository;
    }

    public String exportVideos(UUID userId) {
        StringBuilder csv = new StringBuilder(
                "title,platform,published_at,content_category,game,views,likes,comments,shares,saves,"
                        + "new_followers,duration_seconds,video_url,caption,hashtags,notes\n");
        for (Video video : videoRepository.findAllByUserIdOrderByPublishedAtDesc(userId)) {
            csv.append(row(
                    video.getTitle(),
                    video.getPlatform().name(),
                    String.valueOf(video.getPublishedAt()),
                    video.getContentCategory(),
                    video.getGame(),
                    toString(video.getViews()),
                    toString(video.getLikes()),
                    toString(video.getComments()),
                    toString(video.getShares()),
                    toString(video.getSaves()),
                    toString(video.getNewFollowers()),
                    toString(video.getDurationSeconds()),
                    video.getVideoUrl(),
                    video.getCaption(),
                    String.join(" ", video.getHashtags()),
                    video.getNotes()));
        }
        return csv.toString();
    }

    public String exportLivestreams(UUID userId) {
        StringBuilder csv = new StringBuilder(
                "title,date,start_time,end_time,duration_minutes,platform,category,average_viewers,"
                        + "peak_viewers,new_followers,likes,gifts_revenue,tags,notes\n");
        for (Livestream stream : livestreamRepository.findAllByUserIdOrderByStreamDateDesc(userId)) {
            csv.append(row(
                    stream.getTitle(),
                    String.valueOf(stream.getStreamDate()),
                    stream.getStartTime() == null ? null : stream.getStartTime().toString(),
                    stream.getEndTime() == null ? null : stream.getEndTime().toString(),
                    toString(stream.getDurationMinutes()),
                    stream.getPlatform().name(),
                    stream.getCategory(),
                    toString(stream.getAverageViewers()),
                    toString(stream.getPeakViewers()),
                    toString(stream.getNewFollowers()),
                    toString(stream.getLikes()),
                    stream.getGiftsRevenue() == null ? null : stream.getGiftsRevenue().toPlainString(),
                    String.join(" ", stream.getTags()),
                    stream.getNotes()));
        }
        return csv.toString();
    }

    private String row(String... cells) {
        return Arrays.stream(cells)
                .map(this::escape)
                .collect(Collectors.joining(","))
                + "\n";
    }

    private String escape(String cell) {
        if (cell == null) {
            return "";
        }
        if (cell.contains(",") || cell.contains("\"") || cell.contains("\n")) {
            return "\"" + cell.replace("\"", "\"\"") + "\"";
        }
        return cell;
    }

    private String toString(Number value) {
        return value == null ? null : value.toString();
    }
}
