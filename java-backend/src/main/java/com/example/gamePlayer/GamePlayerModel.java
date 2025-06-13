package com.example.gamePlayer;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GamePlayerModel {

    private String gameId;
    private String userId;
    private LocalDateTime joinedAt;

}
