package com.example.game;

import com.example.http.ErrorHandler;
import com.example.http.HttpController;
import io.vertx.core.Vertx;
import io.vertx.core.eventbus.EventBus;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import lombok.extern.slf4j.Slf4j;

import java.util.NoSuchElementException;

@Slf4j
public class GameController implements HttpController {

    private final GameService gameService;
    private final EventBus eventBus;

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
            ctx.response()
                    .setStatusCode(400)
                    .end(new JsonObject().put("errorMsg", "Missing required fields: hostId or type").encodePrettily());
            return;
        }
        if (GameType.stringToType(type) == null) {
            ctx.response()
                    .setStatusCode(400)
                    .end(new JsonObject().put("errorMsg", "Invalid game type").encodePrettily());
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
                ErrorHandler errorHandler = new ErrorHandler();
                log.error("Error creating game: {}", res.cause().getMessage());
                errorHandler.handleError(res, ctx);
            }
        });

    }
}
