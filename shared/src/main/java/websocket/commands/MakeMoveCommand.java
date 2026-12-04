package websocket.commands;

import chess.ChessMove;

public class MakeMoveCommand extends UserGameCommand{
    private ChessMove move;
    private String[] positions;
    public MakeMoveCommand(String authToken, Integer gameID, ChessMove move, String[] positions) {
        super(CommandType.MAKE_MOVE,authToken, gameID);
        this.move = move;
        this.positions = positions;
    }
    public ChessMove getMove(){
        return move;
    }

    public String[] getParameters(){ return positions;}
}
