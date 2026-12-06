package com.zhaiyk.mangareader.service;

import com.zhaiyk.mangareader.dto.ChapterResponseDTO;
import com.zhaiyk.mangareader.dto.MangaDexResponseDTO;
import java.util.List;

public interface MangaSource {
    List<MangaDexResponseDTO> getAllManga(int limit, int offset);
    List<MangaDexResponseDTO> searchManga(String title, int limit, int offset);
    MangaDexResponseDTO getMangaById(String id);
    List<ChapterResponseDTO> getMangaChapters(String mangaId, String lang);
    List<String> getChapterPages(String chapterId, boolean dataSaver);
    SourceLinks getSourceLinks(String mangaId);

    record SourceLinks(String aniListId, String officialUrl) {}
}
