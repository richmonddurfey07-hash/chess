package websocket;

import chess.ChessGame;
import chess.InvalidMoveException;
import com.google.gson.Gson;
import io.javalin.websocket.WsConnectContext;
import io.javalin.websocket.WsMessageContext;
import org.eclipse.jetty.websocket.api.Session;
import model.GameData;
import websocket.commands.MakeMoveCommand;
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

    public void handleConnect(WsConnectContext ctx) {
        System.out.println("Websocket connected");
        ctx.enableAutomaticPings();
    }

    public void handleMessage(WsMessageContext ctx) throws IOException, DataAccessException, InvalidMoveException {
        try {
            UserGameCommand command = new Gson().fromJson(ctx.message(), UserGameCommand.class);
            System.out.println("DEBUG: Command GameID is " + command.getGameID());
            switch (command.getCommandType()) {
                case CONNECT -> connect(ctx, command);
                case LEAVE -> leave(ctx, command);
                case MAKE_MOVE -> {
                    MakeMoveCommand moveCommand = new Gson().fromJson(ctx.message(), MakeMoveCommand.class);
                    makeMove(ctx, moveCommand);
                }
                case RESIGN -> resign(ctx, command);
            }
        } catch(Exception e){
            var err = new ErrorMessage("Error: " + e.getMessage());
            ctx.session.getRemote().sendString(new Gson().toJson(err));
        }
    }


    private void connect(WsMessageContext ctx, UserGameCommand command) throws IOException {
        try {
            String authToken = command.getAuthToken();
            Integer gameID = command.getGameID();
            String username = authDAO.getAuth(authToken).username();
            GameData gameData = gameDAO.getGame(gameID);
            if (gameData == null) {
                ctx.session.getRemote().sendString(new Gson().toJson(new ErrorMessage("Error: Game not found")));
                return;
            }
            ChessGame game = gameData.game();
            connections.add(ctx.session, username, gameID);
            var loadGame = new LoadGameMessage(game);
            ctx.session.getRemote().sendString(new Gson().toJson(loadGame));
            if(username.equals(gameData.whiteUsername())){
                var message = String.format("%s joined the game as White", username);
                var notification = new NotificationMessage(message);
                connections.broadcast(gameID, username, notification);
            }
            else if(username.equals(gameData.blackUsername())){
                var message = String.format("%s joined the game as Black", username);
                var notification = new NotificationMessage(message);
                connections.broadcast(gameID, username, notification);
            }
            else{
            var message = String.format("%s joined the game as Observer", username);
                var notification = new NotificationMessage(message);
                connections.broadcast(gameID, username, notification);
            }
        } catch(DataAccessException e){
            var errorMessage = new ErrorMessage("Error: " + e.getMessage());
            ctx.session.getRemote().sendString(new Gson().toJson(errorMessage));
        }
    }


    private void leave(WsMessageContext ctx, UserGameCommand command) throws IOException {
            try {
                String authToken = command.getAuthToken();
                Integer gameID = command.getGameID();
                String username = authDAO.getAuth(authToken).username();
                GameData gameData = gameDAO.getGame(gameID);
                if (gameData == null) {
                    throw new DataAccessException("Game not found");
                }
                if (username.equals(gameData.whiteUsername())) {
                    gameDAO.updateGame(new GameData(gameID, null, gameData.blackUsername(), gameData.gameName(), gameData.game()));
                } else if (username.equals(gameData.blackUsername())) {
                    gameDAO.updateGame(new GameData(gameID, gameData.whiteUsername(), null, gameData.gameName(), gameData.game()));
                }
                connections.remove(username);
                var message = String.format("%s left the game", username);
                var notification = new NotificationMessage(message);
                connections.broadcast(gameID, username, notification);
            } catch(DataAccessException | IOException e){
                var errorMessage = new ErrorMessage("Error: " + e.getMessage());
                ctx.session.getRemote().sendString(new Gson().toJson(errorMessage));
            }
    }

    private void makeMove(WsMessageContext ctx, MakeMoveCommand command) throws IOException, InvalidMoveException {
            try{
            String authToken = command.getAuthToken();
            Integer gameID = command.getGameID();
            String username = authDAO.getAuth(authToken).username();
            GameData gameData = gameDAO.getGame(gameID);
            if (gameData == null) {
                throw new DataAccessException("Game not found");
            }
            ChessGame game = gameData.game();
            boolean isWhite = username.equals(gameData.whiteUsername());
            boolean isBlack = username.equals(gameData.blackUsername());
            if (!isWhite && !isBlack) {
                throw new DataAccessException("Error: You are observing and cannot move");
            }
            ChessGame.TeamColor turn = game.getTeamTurn();
            if ((turn == ChessGame.TeamColor.WHITE && !isWhite) ||
                    (turn == ChessGame.TeamColor.BLACK && !isBlack)) {
                throw new DataAccessException("Error: It is not your turn");
            }

            if (game.isGameOver()) {
                throw new DataAccessException("Error: The game is already over");
            }
            game.makeMove(command.getMove());
            gameDAO.updateGame(new GameData(gameID,gameData.whiteUsername(),gameData.blackUsername(),gameData.gameName(),game));
            connections.broadcast(gameID, new LoadGameMessage(game));
            var moveNote = String.format("%s moved %s", username, command.getMove().toString());
            connections.broadcast(gameID, username, new NotificationMessage(moveNote));
            if (game.isInCheckmate(ChessGame.TeamColor.BLACK)) {
                game.setGameOver(true);
                connections.broadcast(gameID, new NotificationMessage("Black is in checkmate!"));
            }
            else if (game.isInCheck(ChessGame.TeamColor.BLACK)) {
                connections.broadcast(gameID, new NotificationMessage("Black is in check!"));
            }
            if (game.isInCheckmate(ChessGame.TeamColor.WHITE)) {
                game.setGameOver(true);
                connections.broadcast(gameID, new NotificationMessage("White is in checkmate!"));
            }
            else if (game.isInCheck(ChessGame.TeamColor.WHITE)) {
                connections.broadcast(gameID, new NotificationMessage("White is in check!"));
            }
            gameDAO.updateGame(new GameData(gameID,gameData.whiteUsername(),gameData.blackUsername(),gameData.gameName(),game));
        } catch (DataAccessException | InvalidMoveException e) {
                var errorMessage = new ErrorMessage("Error: " + e.getMessage());
                ctx.session.getRemote().sendString(new Gson().toJson(errorMessage));
            }
    }


    private void resign(WsMessageContext ctx, UserGameCommand command) throws IOException {
        try {
            String authToken = command.getAuthToken();
            Integer gameID = command.getGameID();
            String username = authDAO.getAuth(authToken).username();
            GameData gameData = gameDAO.getGame(gameID);
            if (gameData == null) {
                throw new DataAccessException("Game not found");
            }
            if (!username.equals(gameData.whiteUsername())&& !username.equals(gameData.blackUsername())){
                throw new DataAccessException("Error: You are observing and cannot move");
            }
            if (gameData.game().isGameOver()) {
                throw new DataAccessException("Error: The game is already over");
            }
            gameData.game().setGameOver(true);
            gameDAO.updateGame(new GameData(gameID,gameData.whiteUsername(),gameData.blackUsername(),gameData.gameName(),gameData.game()));
            connections.broadcast(gameID, new NotificationMessage(String.format("%s resigned",username)));
        } catch (DataAccessException e) {
            var errorMessage = new ErrorMessage("Error: " + e.getMessage());
            ctx.session.getRemote().sendString(new Gson().toJson(errorMessage));
        }

    }

}