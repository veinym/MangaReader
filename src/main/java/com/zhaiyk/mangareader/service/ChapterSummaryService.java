package com.zhaiyk.mangareader.service;

import com.zhaiyk.mangareader.dto.ChapterResponseDTO;
import com.zhaiyk.mangareader.dto.ChapterSummaryDTO;
import org.springframework.stereotype.Service;

import java.math.RoundingMode;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class ChapterSummaryService {
    private static final Set<String> OFFICIAL_HOSTS = Set.of(
            "viz.com", "mangaplus.shueisha.co.jp", "shogakukanasia.com",
            "kodansha.us", "kmanga.kodansha.com", "global.bookwalker.jp", "comikey.com", "webtoons.com");
    private final MangaSource source;
    private final AniListClient aniList;

    public ChapterSummaryService(MangaSource source, AniListClient aniList) {
        this.source = source;
        this.aniList = aniList;
    }

    public ChapterSummaryDTO getSummary(String mangaId, String language) {
        List<ChapterResponseDTO> chapters = source.getMangaChapters(mangaId, language);
        // Decimal parts of the same chapter count once; specials with no number
        // are not comparable to AniList's full chapter count.
        long available = chapters.stream().filter(ch -> ch.chapterNumber() != null && ch.chapterNumber().signum() > 0)
                .map(ch -> (ch.volume() == null ? "" : ch.volume().trim()) + ":" +
                        ch.chapterNumber().setScale(0, RoundingMode.DOWN).toPlainString())
                .distinct().count();
        Integer expected = null;
        String status = null;
        String officialUrl = null;
        try {
            var links = source.getSourceLinks(mangaId);
            if (links != null) {
                officialUrl = trustedOfficialUrl(links.officialUrl());
                var metadata = aniList.findById(links.aniListId());
                if (metadata.isPresent()) {
                    expected = metadata.get().chapters();
                    status = metadata.get().status();
                }
            }
        } catch (Exception ignored) {
            // Metadata is optional; the chapter list must remain available.
        }
        Boolean incomplete = expected == null ? null : available * 100 < expected.longValue() * 80;
        return new ChapterSummaryDTO(chapters, expected, (int) available, incomplete, status, officialUrl);
    }

    static String trustedOfficialUrl(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            URI uri = URI.create(raw);
            String host = uri.getHost();
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getUserInfo() != null || host == null) return null;
            host = host.toLowerCase(Locale.ROOT);
            for (String allowed : OFFICIAL_HOSTS) {
                if (host.equals(allowed) || host.endsWith("." + allowed)) return uri.toASCIIString();
            }
        } catch (IllegalArgumentException ignored) {
            // A malformed or untrusted link is never exposed as an official source.
        }
        return null;
    }
}
