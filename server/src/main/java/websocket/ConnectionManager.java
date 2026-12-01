package websocket;

import com.google.gson.Gson;
import jakarta.websocket.Session;
import websocket.messages.*;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks which visitor is on each connection and broadcasts notifications to them.
 * Broadcasting is best effort: a failed connection is dropped and never stops the others.
 */
public class ConnectionManager {
    private final ConcurrentHashMap<String, Connection> connections = new ConcurrentHashMap<>();

    public void add(Session session, String username, Integer gameID) {
        var connection = new Connection(username,session,gameID);
        connections.put(username, connection);
    }

    public void remove(String username) {
        connections.remove(username);
    }


    public void broadcastAll(Integer gameID, String user, ServerMessage message) throws IOException{
        String json = new Gson().toJson(message);
        for (Connection c : connections.values()) {
            if (c.session.isOpen() && c.gameID.equals(gameID)) {
                if (!c.username.equals(user)) {
                    c.session.getRemote().sendString(json);
                }
            }
        }
    }
}