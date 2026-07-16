package com.zhaiyk.mangareader.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "reading_history")
@NoArgsConstructor
@Getter
@Setter
public class ReadingHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Integer lastPage;
    private LocalDateTime lastRead;
}
