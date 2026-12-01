package websocket;

import chess.ChessGame;
import com.google.gson.Gson;
import io.javalin.websocket.WsConnectContext;
import io.javalin.websocket.WsMessageContext;
import jakarta.websocket.Session;
import model.GameData;
import websocket.commands.UserGameCommand;
import dataaccess.*;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;

import java.io.IOException;

public class WebSocketHandler {

    private final ConnectionManager connections;
    private final AuthDAO authDAO;
    private final GameDAO gameDAO;

    public WebSocketHandler(AuthDAO authDAO, GameDAO gameDAO, ConnectionManager connections) {
        this.connections = connections;
        this.authDAO = authDAO;
        this.gameDAO = gameDAO;
    }

    @Override
    public void handleConnect(WsConnectContext ctx) {
        System.out.println("Websocket connected");
        ctx.enableAutomaticPings();
    }

    @Override
    public void handleMessage(WsMessageContext ctx) throws IOException, DataAccessException {
        UserGameCommand command = new Gson().fromJson(ctx.message(), UserGameCommand.class);
        switch (command.getCommandType()) {
            case CONNECT -> connect(ctx,command);
            case LEAVE -> leave(ctx,command);
            case MAKE_MOVE -> makeMove();
            case RESIGN -> resign();
        }
    }

    private void connect(WsMessageContext ctx, UserGameCommand command) throws DataAccessException, IOException {
        try {
            String authToken = command.getAuthToken();
            Integer gameID = command.getGameID();
            String username = authDAO.getAuth(authToken).username();
            ChessGame game = gameDAO.getGame(gameID).game();
            connections.add((Session) ctx.session, username, gameID);
            var loadGame = new LoadGameMessage(game);
            ctx.session.getRemote().sendString(new Gson().toJson(loadGame));
            var message = String.format("%s joined the game", username);
            var notification = new NotificationMessage(message);
            connections.broadcastAll(gameID, username, notification);
        } catch(DataAccessException e){
            var errorMessage = new ErrorMessage("Error: " + e.getMessage());
            ctx.session.getRemote().sendString(new Gson().toJson(errorMessage));
    }


    private void leave(Connection connection) {
        String visitorName = connections.remove(connection);
        if (visitorName != null) {
            var message = String.format("%s left the shop", visitorName);
            var notification = new NotificationMessage(message);
            connections.broadcastAll(notification);
        }
    }

}