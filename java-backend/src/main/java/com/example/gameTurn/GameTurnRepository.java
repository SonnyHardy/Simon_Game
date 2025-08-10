package com.example.gameTurn;

import com.example.database.DatabaseClient;
import io.vertx.core.Future;
import io.vertx.jdbcclient.JDBCPool;
import io.vertx.sqlclient.Row;
import io.vertx.sqlclient.Tuple;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;

@Slf4j
public class GameTurnRepository {

    // Database connection pool
    private final JDBCPool jdbcPool;

    public GameTurnRepository() {
        this.jdbcPool = DatabaseClient.getInstance();
    }

    public Future<Optional<GameTurnModel>> getLastTurn(String gameId) {
        log.debug("Getting last turn for game: {}", gameId);
        
        String sql = "SELECT * FROM game_turns WHERE game_id = ? ORDER BY created_at DESC LIMIT 1";

        return Future.future(promise ->
            jdbcPool.preparedQuery(sql)
                .execute(Tuple.of(gameId), ar -> {
                    if (ar.succeeded()) {
                        log.debug("Query executed successfully for game: {}", gameId);
                        if (ar.result().rowCount() > 0) {
                            Row row = ar.result().iterator().next();
                            GameTurnModel gameTurn = mapRowToGameTurn(row);
                            promise.complete(Optional.of(gameTurn));
                        } else {
                            log.debug("No turns found for game: {}", gameId);
                            promise.complete(Optional.empty());
                        }
                    } else {
                        log.error("Failed to execute query for game: {}. Error: {}", gameId, ar.cause().getMessage());
                        promise.fail(ar.cause());
                    }
                })
        );
    }

    private GameTurnModel mapRowToGameTurn(Row row) {
        try {
            log.debug("Mapping row to GameTurnModel: {}", row);
            
            // Log each column value to see what's causing the issue
            String gameId = row.getString("game_id");
            String playerId = row.getString("player_id");
            Integer turnNumber = row.getInteger("turn_number");
            String generatedSequence = row.getString("generated_sequence");
            Integer sequenceLength = row.getInteger("sequence_length");
            String playedSequence = row.getString("played_sequence");
            Integer moveTime = row.getInteger("move_time");
            
            log.debug("Row values: gameId={}, playerId={}, turnNumber={}, generatedSequence={}, sequenceLength={}, playedSequence={}, moveTime={}", 
                gameId, playerId, turnNumber, generatedSequence, sequenceLength, playedSequence, moveTime);
            
            return GameTurnModel.builder()
                    .gameId(gameId)
                    .playerId(playerId)
                    .turnNumber(turnNumber != null ? turnNumber : 0)
                    .generatedSequence(generatedSequence)
                    .sequenceLength(sequenceLength != null ? sequenceLength : 0)
                    .playedSequence(playedSequence)
                    .moveTime(moveTime != null ? moveTime : 0)
                    .build();
                    
        } catch (Exception e) {
            log.error("Exception in mapRowToGameTurn: {}", e.getMessage(), e);
            throw e;
        }
    }
}