package com.example.user;

import com.example.http.ErrorHandler;
import com.example.http.HttpController;
import io.vertx.core.Vertx;
import io.vertx.core.eventbus.EventBus;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class UserController implements HttpController {

    private static final Logger log = LoggerFactory.getLogger(UserController.class);
    private final UserService userService;
    private final EventBus eventBus;
    private final ErrorHandler errorHandler = new ErrorHandler();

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

            // If userId is null, return a 400 error
            errorHandler.handleError(400, ctx, "Missing required field: userId");
            return;
        }

        userService.getUserById(userId, res -> {
            if (res.succeeded()) {
                JsonObject response = res.result();
                ctx.response().setStatusCode(200).end(response.encodePrettily());
                log.info("User retrieved successfully with ID: {}", response.getString("id"));

            } else {
                log.error("Error retrieving user with Id: {}", userId, res.cause());
                // Handle the error using the ErrorHandler
                errorHandler.handleError(res, ctx);

            }
        });
    }

}
