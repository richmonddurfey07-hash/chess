package websocket;

import com.google.gson.Gson;
import org.eclipse.jetty.websocket.api.Session;
import websocket.messages.*;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;

public class ConnectionManager {
    private final ConcurrentHashMap<String, Connection> connections = new ConcurrentHashMap<>();

    public void add(Session session, String username, Integer gameID) {
        var connection = new Connection(username,session,gameID);
        connections.put(username, connection);
    }

    public void remove(String username) {
        connections.remove(username);
    }


    public void broadcast(Integer gameID, String user, ServerMessage message) throws IOException{
        String json = new Gson().toJson(message);
        for (Connection c : connections.values()) {
            if (c.session.isOpen() && c.gameID.equals(gameID)) {
                if (!c.username.equals(user)) {
                    try{
                        c.session.getRemote().sendString(json);
                    } catch (IOException | IllegalStateException e) {
                        connections.remove(c.username);
                    }
                }
            }
        }
    }

    public void broadcast(Integer gameID, ServerMessage message) throws IOException {
        String json = new Gson().toJson(message);
        for (Connection c : connections.values()) {
            if (c.session.isOpen() && c.gameID.equals(gameID)) {
                c.session.getRemote().sendString(json);
            }
        }
    }
}