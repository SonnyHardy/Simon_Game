package com.example.user;

import com.example.http.HttpController;
import io.vertx.core.Vertx;
import io.vertx.core.eventbus.EventBus;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.NoSuchElementException;

public class UserController implements HttpController {

    private static final Logger log = LoggerFactory.getLogger(UserController.class);
    private final UserService userService;
    private final EventBus eventBus;

    public UserController(Vertx vertx) {
        this.eventBus = vertx.eventBus();
        this.userService = new UserService();
    }

    @Override
    public void registerRoutes(Router router) {
        router.get("/api/users/:id").handler(this::handleGetUserById);
    }

    private void handleGetUserById(RoutingContext ctx) {
        String userId = ctx.pathParam("id");
        if (userId == null) {
            ctx.response()
                    .setStatusCode(400)
                    .end("Missing required field: id");
        }

        userService.getUserById(userId, res -> {
            if (res.succeeded()) {
                JsonObject response = res.result();
                ctx.response().setStatusCode(200).end(response.encodePrettily());
                log.info("User retrieved successfully with ID: {}", response.getString("id"));

            } else {
                if (res.cause() instanceof NoSuchElementException) {
                    ctx.response().setStatusCode(404).end("User not found with id: " + userId);
                    log.error("User not found with ID: {}", userId);
                } else ctx.response().setStatusCode(500).end("Failed to retrieve user: "+ res.cause());
            }
        });
    }

}
