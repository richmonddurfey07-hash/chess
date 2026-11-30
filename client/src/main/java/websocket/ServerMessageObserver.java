package websocket;

import websocket.messages.ServerMessage;

/**
 * Interface that allows the WebsocketCommunicator to notify
 * the UI when a message arrives from the server.
 */
public interface ServerMessageObserver {
    void notify(ServerMessage message);
}
