package websocket.commands;

import chess.ChessMove;

public class MakeMoveCommand extends UserGameCommand{
    private final Integer gameID;
    private final String authToken;
    private final CommandType commandType;
    private ChessMove move;
    public MakeMoveCommand(String authToken, Integer gameID, ChessMove move) {
        super(CommandType.MAKE_MOVE,authToken, gameID);
        this.commandType = CommandType.MAKE_MOVE;
        this.authToken = authToken;
        this.gameID = gameID;
        this.move = move;
    }
    public ChessMove getMove(){
        return move;
    }
}
