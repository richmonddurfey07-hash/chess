package websocket;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import java.io.IOException;
import java.net.URI;
import jakarta.websocket.*;
import websocket.commands.*;
import websocket.messages.*;
import chess.ChessMove;

public class WebsocketCommunicator extends Endpoint {

    private Session session;
    private ServerMessageObserver observer;

    public WebsocketCommunicator(String url, ServerMessageObserver observer) throws Exception {
        this.observer = observer;
        url = url.replace("http", "ws");
        URI socketURI = new URI(url + "/ws");
        WebSocketContainer container = ContainerProvider.getWebSocketContainer();
        this.session = container.connectToServer(this, socketURI);
        this.session.addMessageHandler(new MessageHandler.Whole<String>() {
            @Override
            public void onMessage(String message) {
                ServerMessage peek = new Gson().fromJson(message, ServerMessage.class);
                ServerMessage realMessage = switch (peek.getServerMessageType()) {
                    case LOAD_GAME -> new Gson().fromJson(message, LoadGameMessage.class);
                    case ERROR -> new Gson().fromJson(message, ErrorMessage.class);
                    case NOTIFICATION -> new Gson().fromJson(message, NotificationMessage.class);
                };
                observer.notify(realMessage);
            }
        });
    }

    @Override
    public void onOpen(Session session, EndpointConfig config) {}

    public void connect(String authToken, Integer gameID) throws IOException {
        var command = new UserGameCommand(UserGameCommand.CommandType.CONNECT, authToken, gameID);
        send(new Gson().toJson(command));
    }

    public void makeMove(String authToken, Integer gameID, ChessMove move, String[] positions) throws IOException {
        var command = new MakeMoveCommand(authToken, gameID, move, positions);
        send(new Gson().toJson(command));
    }

    public void leave(String authToken, Integer gameID) throws IOException {
        var command = new UserGameCommand(UserGameCommand.CommandType.LEAVE, authToken, gameID);
        send(new Gson().toJson(command));
    }

    public void resign(String authToken, Integer gameID) throws IOException {
        var command = new UserGameCommand(UserGameCommand.CommandType.RESIGN, authToken, gameID);
        send(new Gson().toJson(command));
    }

    private void send(String json) throws IOException {
        this.session.getBasicRemote().sendText(json);
    }
}