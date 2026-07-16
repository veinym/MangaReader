package com.zhaiyk.mangareader.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "comments")
public class Comment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Связь с твоим пользователем (это остается классическим Foreign Key)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // А вот тут мы просто храним ID из MangaDex (без @ManyToOne)
    @Column(name = "manga_id", nullable = false)
    private String mangaId;

    @Column(nullable = false, length = 1000)
    private String text;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    // Геттеры, сеттеры, конструкторы...
}
