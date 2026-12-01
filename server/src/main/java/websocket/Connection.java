package websocket;

import jakarta.websocket.Session;

import java.io.IOException;

public class Connection {
    public String username; // Needed to identify the "Root Client"
    public Session session;
    public Integer gameID;

    public Connection(String username, Session session, Integer gameID) {
        this.username = username;
        this.session = session;
        this.gameID = gameID;
    }

    public void send(String msg) throws IOException {
        session.getNegotiatedExtensions().sendString(msg);
    }
}