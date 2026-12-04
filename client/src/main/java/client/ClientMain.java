package client;

import chess.*;

import model.GameData;
import model.LoginRequest;
import exception.ResponseException;
import websocket.ServerMessageObserver;
import websocket.WebsocketCommunicator;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.util.*;

import static chess.ChessGame.TeamColor.BLACK;
import static chess.ChessGame.TeamColor.WHITE;
import static client.BoardDrawer.*;
import static ui.EscapeSequences.*;


public class ClientMain implements ServerMessageObserver {
    private State state = State.SIGNEDOUT;
    private ServerFacade server;
    private String authToken;
    public ClientMain(String url) {
        serverUrl = url;
        server = new ServerFacade(url);
    }
    private List<GameData> gamesList = new ArrayList<>();
    private ChessGame.TeamColor playerColor;
    private WebsocketCommunicator ws;
    private String serverUrl;
    private ChessGame currentGame;
    private Integer gameID;
    private String username;

    public static void main(String[] args) {
        var serverUrl = "http://localhost:8080";
        new ClientMain(serverUrl).run();
    }

    public void run() {
        System.out.println("♕ 240 Chess Client. Type help to get started. ♕" );

        Scanner scanner = new Scanner(System.in);
        var result = "";
        while (!"quit".equals(result)) {
            printPrompt();
            String line = scanner.nextLine();

            try {
                result = eval(line);
                System.out.print(SET_TEXT_COLOR_BLUE + result);
            } catch (Throwable e) {
                var msg = e.toString();
                System.out.print(msg);
            }
        }
        System.out.println();
    }


    private void printPrompt() {
        System.out.print("\n" + SET_TEXT_COLOR_LIGHT_GREY + "[" + state + "] " + RESET_TEXT_BLINKING +
                SET_TEXT_COLOR_BLUE + ">>> " + SET_TEXT_COLOR_GREEN);
    }



    public String eval(String input) {
        try {
            String[] tokens = input.toLowerCase().split(" ");
            String cmd = (tokens.length > 0) ? tokens[0] : "help";
            String[] params = Arrays.copyOfRange(tokens, 1, tokens.length);
            if(state==State.GAME){
                return switch(cmd){
                    case "redraw" -> redrawBoard();
                    case "leave" -> leaveGame();
                    case "make_move" -> makeMove(params);
                    case "resign" -> resign();
                    case "highlight" -> highlightMoves(params);
                    default -> help();
                };
            }
            else if(state==State.OBSERVER){
                return switch(cmd){
                    case "redraw" -> redrawBoard();
                    case "leave" -> leaveGame();
                    case "highlight" -> highlightMoves(params);
                    default -> help();
                };
            }
            else {
                return switch (cmd) {
                    case "register" -> register(params);
                    case "login" -> login(params);
                    case "create" -> createGame(params);
                    case "list" -> listGames();
                    case "join" -> joinGame(params);
                    case "observe" -> observeGame(params);
                    case "logout" -> logout();
                    case "quit" -> "quit";
                    default -> help();
                };
            }
        } catch (ResponseException ex) {
            return ex.getMessage();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private String highlightMoves(String[] params) {
        if (params.length < 1 || !validPosition(params[0])) {
            return "Please enter a valid position, such as e2";
        }
        String[] letters = {"a","b","c","d","e","f","g","h"};
        String newBoard;
        ChessPosition startPosition = null;
        int count = 1;
        String start = params[0];
        String startColumn = String.valueOf(start.charAt(0)).toLowerCase();
        int startRow = Character.getNumericValue(start.charAt(1));
        for(int i = 0; i<8; i++){
            if(startColumn.equals(letters[i])){
                startPosition = new ChessPosition(startRow,count);
                break;
            }
            count++;
        }
        Collection<ChessMove> validMoves = currentGame.validMoves(startPosition);
        if (BLACK.equals(playerColor)) {
            newBoard = drawBlack(currentGame.getBoard(),startPosition,validMoves);
        }
        else{
            newBoard = drawWhite(currentGame.getBoard(),startPosition,validMoves);
        }
        return newBoard;
    }

    private String resign() throws IOException {
        if (!currentGame.isGameOver()) {
            System.out.println("Are you sure you want to resign?");
            Scanner scanner = new Scanner(System.in);
            String line = scanner.nextLine();
            if (Objects.equals(line, "yes")) {
                ws.resign(authToken, gameID);
                return String.format("%s has resigned", username);
            }
            return "";
        }
        return "";
    }

    private boolean validPosition(String position) {
        return position != null && position.matches("[a-h][1-8]");
    }

    private String makeMove(String[] params) throws IOException {
        if(params.length<2||
                !validPosition(params[0]) ||
                !validPosition(params[1])){
            return "Please make a valid move";
        }
        ChessPiece.PieceType promotionPiece = null;
        if (params.length >= 3) {
            String p = params[2].toUpperCase();
            promotionPiece = switch (p) {
                case "Q" -> ChessPiece.PieceType.QUEEN;
                case "R" -> ChessPiece.PieceType.ROOK;
                case "B" -> ChessPiece.PieceType.BISHOP;
                case "N" -> ChessPiece.PieceType.KNIGHT;
                default -> null;
            };
        }
        ChessMove move = parseParams(params, promotionPiece);
        ws.makeMove(authToken, gameID, move, params);
        return "Sending Move";
    }

    private ChessMove parseParams(String[] params, ChessPiece.PieceType promotionPiece) {
        String[] letters = {"a","b","c","d","e","f","g","h"};
        ChessPosition startPosition = null;
        ChessPosition endPosition = null;
        int count = 1;
        String start = params[0];
        String startColumn = String.valueOf(start.charAt(0)).toLowerCase();
        Integer startRow = Character.getNumericValue(start.charAt(1));
        for(int i = 0; i<8; i++){
            if(startColumn.equals(letters[i])){
                startPosition = new ChessPosition(startRow,count);
                count = 1;
                break;
            }
            count++;
        }
        String end = params[1];
        String endColumn = String.valueOf(end.charAt(0)).toLowerCase();
        Integer endRow = Character.getNumericValue(end.charAt(1));
        for(int i = 0; i<8; i++){
            if(endColumn.equals(letters[i])){
                endPosition = new ChessPosition(endRow,count);
                break;
            }
            count++;
        }
        count = 1;
        return new ChessMove(startPosition,endPosition,promotionPiece);
    }

    private String leaveGame() throws IOException {
        ws.leave(authToken,gameID);
        state=State.SIGNEDIN;
        return String.format("%s has left the game", username);
    }

    private String redrawBoard() {
        if(playerColor==BLACK){
            return drawBlack(currentGame.getBoard(),null,null);
        }
        return drawWhite(currentGame.getBoard(),null,null);
    }

    public String register(String... params) throws ResponseException {
        if (params.length >= 3) {
            try{
                var result = server.register(params[0],params[1], params[2]);
                state = State.SIGNEDIN;
                return login(params[0],params[1]);
            } catch (ResponseException e) {
                return "Username or password invalid";
            }
        }
        throw new ResponseException(401,"Please provide Username, password, and email");
    }

    public String login(String... params) throws ResponseException {
        if (params.length >= 2) {
            try{
                var result = server.login(new LoginRequest(params[0], params[1]));
                state = State.SIGNEDIN;
                authToken = result.authToken();
                username = params[0];
                return String.format("You signed in as %s.", params[0]);
            } catch (ResponseException e) {
                return "Incorrect username or password";
            }
        }
        throw new ResponseException(401,"Please enter a username and password");
    }

    private String logout() throws ResponseException{
        try{
            var result = server.logout(authToken);
            state = State.SIGNEDOUT;
            authToken = null;
            username = "";
            return "You signed out";
        } catch (ResponseException e){
            return "Not logged in";
        }
    }

    private String observeGame(String[] params) {
        if (state == State.SIGNEDOUT) {
            return "Please login";
        }
        if (params.length >= 1) {
            try {
                gameID = Integer.parseInt(params[0]);
            } catch (Exception e) {
                return "Please enter a valid Game ID";
            }
            try {
                if (Integer.parseInt(params[0]) > gamesList.size() || Integer.parseInt(params[0]) < 1) {
                    return "Game ID does not exist";
                }
                gameID = gamesList.get(Integer.parseInt(params[0]) - 1).gameID();
                playerColor = null;
                state = State.OBSERVER;
                ws = new WebsocketCommunicator(serverUrl, this);
                ws.connect(authToken, gameID);
            } catch (Exception e) {
                return "Unable to observe game";
            }
        }
        return "Unable to observe game";
    }

    private String joinGame(String[] params) {
        if(state==State.SIGNEDOUT){
            return "Please login";
        }
        if(params.length>=2) {
            try {
                gameID = Integer.parseInt(params[0]);
            } catch(Exception e){
                return "Please enter a valid Game ID";
            }
            try {
                if(Integer.parseInt(params[0])>gamesList.size() || Integer.parseInt(params[0])<1){
                    return "Game ID does not exist";
                }
                gameID = gamesList.get(Integer.parseInt(params[0]) - 1).gameID();
                var color = params[1].toUpperCase();
                if (!"WHITE".equals(color) && !"BLACK".equals(color)){
                    return "Please choose White or Black";
                }
                var games = server.joinGames(gameID, color, authToken);
                if(color.equals("WHITE")){
                    playerColor = WHITE;
                }
                else{
                    playerColor = BLACK;
                }
                state = State.GAME;
                ws = new WebsocketCommunicator(serverUrl, this);
                ws.connect(authToken, gameID);
                return "Joining Game";
            } catch (ResponseException e) {
                return String.format("%s is occupied. Please choose a different color.",params[1].toUpperCase());
            } catch (IOException e) {
                throw new RuntimeException(e);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
        return "Unable to join game";
    }

    private String listGames() {
        if(state==State.SIGNEDOUT){
            return "Please login";
        }
        try{
            var games = server.listGames(authToken);
            gamesList = new ArrayList<>(games.games());
            StringBuilder result = new StringBuilder();
            int i = 1;
            for (var game : gamesList) {
                result.append(String.format("%d. %s (White: %s, Black: %s)\n",
                        i++, game.gameName(), game.whiteUsername(), game.blackUsername()));
            }
            return result.toString();
        } catch (ResponseException e){
            return e.getMessage();
        }
    }

    private String createGame(String... params) {
        if(state==State.SIGNEDOUT){
            return "Please login";
        }
        if (1 <= params.length) {
            try {
                var result = server.createGames(params[0], authToken);
                return String.format("Game %s created",params[0]);
            } catch (ResponseException e) {
                return ("Please enter a game name");
            }
        }
        return "Please enter a game name";
    }

    public String help() {
        if (state == State.SIGNEDOUT) {
            return """
                    - register <username><password><email>
                    - login <username><password>
                    - help
                    - quit
                    """;
        }
        else if(state == State.GAME){
            return """
                     - make_move <start position><end position>
                    - highlight <start position>
                    - resign
                    - leave
                    - help
                    """;
        }
        return """
                - create <Name>
                - list
                - join <ID> [White|Black]
                - observe <ID>
                - logout
                """;
    }

    @Override
    public void notify(ServerMessage message) {
        switch (message.getServerMessageType()) {
            case LOAD_GAME -> {
                LoadGameMessage loadMessage = (LoadGameMessage) message;
                ChessGame game = loadMessage.getGame();
                currentGame = game;
                if(playerColor==BLACK) {
                    System.out.println(drawBlack(game.getBoard(),null,null));
                }
                else{
                    System.out.println(drawWhite(game.getBoard(),null,null));
                }
                printPrompt();
            }
            case NOTIFICATION -> {
                NotificationMessage notification = (NotificationMessage) message;
                System.out.println(notification.getMessage());
            }
            case ERROR -> {
                ErrorMessage err = (ErrorMessage) message;
                System.out.println("Error: " + err.getErrorMessage());
            }
        }
        printPrompt();
    }
}
