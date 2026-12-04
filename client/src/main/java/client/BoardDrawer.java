package client;

import chess.ChessBoard;
import chess.ChessMove;
import chess.ChessPosition;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

import static chess.ChessGame.TeamColor.BLACK;
import static chess.ChessGame.TeamColor.WHITE;
import static ui.EscapeSequences.*;

public class BoardDrawer {

    public static String drawBlack(ChessBoard chessBoard, ChessPosition position, Collection<ChessMove> validMoves){
        StringBuilder string = new StringBuilder();
        string.append((char) 10);
        drawHeaders("black", string);
        String[] pieces = {"R","N","B","Q","K","B","N","R"};
        for(int i =1; i<=8; i++){
            string.append(SET_BG_COLOR_LIGHT_GREY).append(" ").append(SET_TEXT_COLOR_BLACK).append(i).append(" ");
            for(int j =8; j>=1; j--) {
                ChessPosition square = new ChessPosition(i, j);
                if (chessBoard.getPiece(square) != null) {
                    switch (chessBoard.getPiece(square).getPieceType()) {
                        case ROOK -> drawBoard(chessBoard, string, position, validMoves, "R", square);
                        case KNIGHT -> drawBoard(chessBoard, string, position, validMoves, "N", square);
                        case BISHOP -> drawBoard(chessBoard, string, position, validMoves, "B", square);
                        case QUEEN -> drawBoard(chessBoard, string, position, validMoves, "Q", square);
                        case KING -> drawBoard(chessBoard, string, position, validMoves, "K", square);
                        case PAWN -> drawBoard(chessBoard, string, position, validMoves, "P", square);
                        default -> drawBoard(chessBoard, string, position, validMoves, " ", square);
                    }
                    ;
                }
                else{
                    drawBoard(chessBoard, string, position, validMoves, " ", square);
                }
            }
            string.append(SET_BG_COLOR_LIGHT_GREY).append(" ").append(SET_TEXT_COLOR_BLACK)
                    .append(i).append(SET_TEXT_COLOR_BLACK).append(" ")
                    .append(RESET_BG_COLOR).append("\n");
        }
        drawHeaders("black",string);
        String board = string.toString();
        return board;
    }

    private static void drawBoard(ChessBoard chessBoard, StringBuilder string, ChessPosition startPosition,
                                  Collection<ChessMove> validMoves, String piece, ChessPosition square) {
        Set<ChessPosition> endPositions = new HashSet<>();
        if ((square.getRow() + square.getColumn()) % 2 == 0) {
            string.append(SET_BG_COLOR_BLACK);
        } else {
            string.append(SET_BG_COLOR_WHITE);
        }
        if(validMoves!=null) {
            for (ChessMove move : validMoves) {
                endPositions.add(move.getEndPosition());
            }
            if (startPosition.equals(square)) {
                string.append(SET_BG_COLOR_YELLOW);
            } else if (endPositions.contains(square)) {
                string.append(SET_BG_COLOR_GREEN);
            }
        }
        if(chessBoard.getPiece(square)!=null){
            if(chessBoard.getPiece(square).getTeamColor()==WHITE) {
                string.append(SET_TEXT_COLOR_BLUE).append(" ").append(piece).append(" ");
            }
            else if(chessBoard.getPiece(square).getTeamColor()==BLACK){
                string.append(SET_TEXT_COLOR_RED).append(" ").append(piece).append(" ");
            }
        }
        else{
            string.append(" ").append(piece).append(" ");
        }
    }


    public static String drawWhite(ChessBoard chessBoard, ChessPosition position, Collection<ChessMove> validMoves){
        StringBuilder string = new StringBuilder();
        string.append((char) 10);
        drawHeaders("white",string);
        for(int i =8; i>=1; i--){
            string.append(SET_BG_COLOR_LIGHT_GREY).append(" ").append(SET_TEXT_COLOR_BLACK).append(i).append(" ");
            for(int j =1; j<=8; j++) {
                ChessPosition square = new ChessPosition(i, j);
                if (chessBoard.getPiece(square) != null) {
                    switch (chessBoard.getPiece(square).getPieceType()) {
                        case ROOK -> drawBoard(chessBoard, string, position, validMoves, "R", square);
                        case KNIGHT -> drawBoard(chessBoard, string, position, validMoves, "N", square);
                        case BISHOP -> drawBoard(chessBoard, string, position, validMoves, "B", square);
                        case QUEEN -> drawBoard(chessBoard, string, position, validMoves, "Q", square);
                        case KING -> drawBoard(chessBoard, string, position, validMoves, "K", square);
                        case PAWN -> drawBoard(chessBoard, string, position, validMoves, "P", square);
                        default -> drawBoard(chessBoard, string, position, validMoves, " ", square);
                    }
                }
                else{
                    drawBoard(chessBoard, string, position, validMoves, " ", square);
                }
            }
            string.append(SET_BG_COLOR_LIGHT_GREY).append(" ").append(SET_TEXT_COLOR_BLACK).append(i).append(" ")
                    .append(RESET_BG_COLOR).append("\n");
        }
        drawHeaders("white",string);
        String board = string.toString();
        return board;
    }

    private static void drawHeaders(String color,StringBuilder string) {
        String[] head = {" ", "a","b","c","d","e","f","g","h", " "};
        string.append(SET_BG_COLOR_LIGHT_GREY);
        if (color.equals("white")){
            for(int i = 0; i <=9; i++){
                string.append(SET_TEXT_COLOR_BLACK).append(" ").append(head[i]).append(" ");
            }
        }
        else{
            for (int i = 9; i >=0; i--){
                string.append(SET_TEXT_COLOR_BLACK).append(" ").append(head[i]).append(" ");
            }
        }
        string.append(RESET_BG_COLOR).append("\n");
    }
}
