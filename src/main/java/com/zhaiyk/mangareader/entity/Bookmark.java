package com.zhaiyk.mangareader.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.zhaiyk.mangareader.enums.BookmarkStatus;

import java.time.LocalDateTime;

@Entity
@Table(name = "bookmarks")
@NoArgsConstructor
@Getter
@Setter
public class Bookmark {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Классическая связь — закладка принадлежит конкретному твоему юзеру
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // Вместо @ManyToOne к Manga, просто храним строковый ID от MangaDex!
    @Column(name = "manga_id", nullable = false)
    private String mangaId;

    // Можно добавить статус (ЧИТАЮ, В ПЛАНАХ, БРОШЕНО) из твоего com.zhaiyk.mangareader.enums.BookmarkStatus
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookmarkStatus status;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();
}
