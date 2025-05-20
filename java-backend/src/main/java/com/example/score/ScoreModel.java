package com.example.score;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ScoreModel {

    private String id;
    private String gameId;
    private String userId;
    private int score;
    private LocalDateTime createdAt;
}
