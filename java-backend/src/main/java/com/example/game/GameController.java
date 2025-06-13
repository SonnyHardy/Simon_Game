package com.example.game;

import com.example.http.ErrorHandler;
import com.example.http.HttpController;
import io.vertx.core.Vertx;
import io.vertx.core.eventbus.EventBus;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class GameController implements HttpController {

    private final GameService gameService;
    private final EventBus eventBus;
    private final ErrorHandler errorHandler = new ErrorHandler();

    public GameController(Vertx vertx) {
        this.eventBus = vertx.eventBus();
        this.gameService = new GameService();
    }

    @Override
    public void registerRoutes(Router router) {
        router.post("/api/games").handler(this::handleCreateGame);
        //router.get("/api/games/:id").handler(this::handleGetGame);
        //router.delete("/api/games/:id").handler(this::handleDeleteGame);
    }

    private void handleCreateGame(RoutingContext ctx) {
        String type = ctx.body().asJsonObject().getString("type");
        String hostId = ctx.body().asJsonObject().getString("hostId");
        if (hostId == null || type == null) {

            // If hostId or type is null, return a 400 error
            errorHandler.handleError(400, ctx, "Missing required fields: hostId or type");
            return;
        }
        if (GameType.stringToType(type) == null) {

            // If type is not valid, return a 400 error
            errorHandler.handleError(400, ctx, "Invalid game type");
            return;
        }

        GameRequest gameRequest = ctx.body().asJsonObject().mapTo(GameRequest.class);

        log.info("ctx.body().asJsonObject(): {} : {}", gameRequest.hostId(), gameRequest.type());

        gameService.createGame(gameRequest, res -> {
            if (res.succeeded()) {
                JsonObject response = res.result();

                ctx.response().setStatusCode(201).end(response.encodePrettily());
                log.debug("Game created successfully with ID: {}", response.getString("gameId"));

                // Publish the created object to the event bus
                eventBus.publish("game.created", response);

                log.info("Event published: game.created with ID: {}", response.getString("gameId"));

            } else {
                log.error("Error creating game: {}", res.cause().getMessage());
                // Handle the error using the ErrorHandler
                errorHandler.handleError(res, ctx);
            }
        });

    }
}
