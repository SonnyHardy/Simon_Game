package com.example.game;

import com.example.gamePlayer.GamePlayerModel;
import com.example.gamePlayer.GamePlayerRepository;
import com.example.gamePlayer.GamePlayerService;
import com.example.gamePlayer.GamePlayerStatus;
import com.example.user.UserRepository;
import io.vertx.core.AsyncResult;
import io.vertx.core.Future;
import io.vertx.core.Handler;
import io.vertx.core.eventbus.EventBus;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class GameService {

    private static final Logger log = LoggerFactory.getLogger(GameService.class);
    private final GameRepository gameRepository;
    private final UserRepository userRepository;
    private final GamePlayerRepository gamePlayerRepository;

    public GameService() {
        this.gameRepository = new GameRepository();
        this.userRepository = new UserRepository();
        this.gamePlayerRepository = new GamePlayerRepository();

    }

    public void createGame(GameRequest gameRequest, Handler<AsyncResult<JsonObject>> resultHandler) {
        final String[] username = new String[1];
        // Validate hostId
        userRepository.getUserById(gameRequest.hostId(), res -> {
            if (res.succeeded()) {
                JsonObject user = res.result();
                log.info("User found: {}", user.encodePrettily());
                username[0] = user.getString("username");
                log.info("Username: {}", username[0]);
            } else {
                resultHandler.handle(Future.failedFuture(res.cause()));
            }
        });

        final String[] gameId = new String[1];
        // Delegate game creation to repository
        gameRepository.createGame(gameRequest, res -> {
            if (res.succeeded()) {
                log.info("Game created successfully: {}", res.result().encodePrettily());
                gameId[0] = res.result().getString("gameId");
                log.info("Game ID: {}", gameId[0]);

                // join the game after creation
                gamePlayerRepository.joinGame(gameId[0], gameRequest.hostId(), username[0], resp -> {
                    if (resp.failed()) resultHandler.handle(Future.failedFuture(resp.cause()));
                });

                resultHandler.handle(Future.succeededFuture(res.result()));
            }
        });

    }

    public void startGame(String gameId, Handler<AsyncResult<JsonObject>> resultHandler) {
        // Validate gameId
        gameRepository.getGameById(gameId, res -> {
            if (res.succeeded()) {
                JsonObject game = res.result();
                log.info("Game found: {}", game.encodePrettily());

                if (!game.getString("status").equals(GameStatus.PENDING.toString())) {
                    resultHandler.handle(Future.failedFuture(new RuntimeException("Game is already in progress or finished")));
                    return;
                }

                gamePlayerRepository.getAllPlayers(gameId)
                        .onSuccess(players -> {
                            log.info("Players found for game {}: {}", gameId, players.size());
                            for (GamePlayerModel player : players) {
                                if (player.getStatus() != GamePlayerStatus.READY) {
                                    resultHandler.handle(Future.failedFuture(new IllegalArgumentException("All players must be ready to start the game.")));
                                    return;
                                }
                            }
                            // Update game status to STARTED
                            gameRepository.updateGameStatus(gameId, GameStatus.IN_PROGRESS, updateRes -> {
                                if (updateRes.succeeded()) {
                                    log.info("Game started successfully with ID: {}", gameId);
                                    resultHandler.handle(Future.succeededFuture(updateRes.result()));
                                } else {
                                    resultHandler.handle(Future.failedFuture(updateRes.cause()));
                                }
                            });
                        })

                .onFailure(err -> {;
                            log.error("Failed to get players for game {}: {}", gameId, err.getMessage());
                            resultHandler.handle(Future.failedFuture(err));
                        });

            } else {
                resultHandler.handle(Future.failedFuture(res.cause()));
            }
        });
    }

    /**
     * Generates a random sequence of colors based on the current game round.
     * The sequence length increases with higher round numbers, starting with 2 colors at round 0.
     * 
     * @param round The current game round
     * @return JsonObject containing the generated color sequence
     */
    public JsonObject generateNextColorSequence(int round, String nextPlayerId) {
        // Available colors for the sequence
        String[] colors = {"green", "red", "yellow", "blue"};

        // Calculate sequence length based on the round number
        // Start with 2 colors at round 0 and increase
        int sequenceLength = 2 + round;

        // Generate the random color sequence
        JsonArray sequence = new JsonArray();
        for (int i = 0; i < sequenceLength; i++) {
            int randomIndex = (int) (Math.random() * colors.length);
            sequence.add(colors[randomIndex]);
        }

        // Create and return JsonObject with the sequence
        JsonObject result = new JsonObject();
        result.put("round", round);
        result.put("nextPlayerId", nextPlayerId);
        result.put("sequenceLength", sequenceLength);
        result.put("sequence", sequence);

        log.info("Generated color sequence for round {}: {}", round, String.join(", ", sequence.encodePrettily()));

        return result;
    }
}
