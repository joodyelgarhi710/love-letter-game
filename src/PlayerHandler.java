
import java.io.*;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
/**
 * Handles player connection, communication, and game actions in a multiplayer card game.
 * Each player is represented by an instance of this class which runs as a separate thread.
 *
 * This class manages player actions such as playing cards, sending messages, and game states like
 * player turns, protection, and elimination.
 */
public class PlayerHandler extends Thread {
    private final Socket socket;
    protected String playerName;
    protected PrintWriter out;
    protected BufferedReader in;

    private static final List<String> playerNames = new ArrayList<>();
    private static final List<PrintWriter> playerWriters = new ArrayList<>();
    private static final List<PlayerHandler> playerHandlers = new ArrayList<>();
    private static final List<Integer> playerTokens = new ArrayList<>();

    private static final int MAX_PLAYERS = 4;
    private static final int MIN_PLAYERS = 2;
    private static DeckManager deck = new DeckManager();
    private static int currentPlayerIndex = 0;
    private List<String> hand = new ArrayList<>();
    private boolean isProtected = false;
    private static boolean gameStarted = false;
    private boolean isEliminated = false;

    private static final int[] WINNING_TOKEN_THRESHOLD = {0, 0, 5, 4, 7}; // Threshold based on player count

    private int tokens = 0; // Track the number of tokens for this player
    private PlayerHandler player;

    /**
     * Initializes a new player handler.
     *
     * @param socket The socket representing the player's connection.
     */
    public PlayerHandler(Socket socket) {
        this.socket = socket;
        synchronized (playerHandlers) {
            playerHandlers.add(this);
        }
    }


    /**
     * Runs the main loop for the player's actions, including message handling and game updates.
     */
    public void run() {
        try {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);

            synchronized (playerNames) {
                if (playerNames.size() >= MAX_PLAYERS) {
                    System.out.println("FULL SERVER");
                    out.println("Server is full. Please try again later.");
                    socket.close();
                    return;
                }
            }

            handlePlayerName();

            broadcastMessage(playerName + " joined the room");
            checkForGameStart();

            String message;
            try {
                while ((message = in.readLine()) != null) { // 'in' is a BufferedReader for the player's input
                    processMessage(message); // Call processMessage on every incoming message
                }
            } catch (IOException e) {
                e.printStackTrace();
            }

            String playerMessage;
            while ((playerMessage = in.readLine()) != null) {
                System.out.println(playerName + " says: " + playerMessage);
                if (playerMessage.equalsIgnoreCase("bye")) {
                    handlePlayerExit();
                    break;
                } else {
                    broadcastMessage(playerName + ": " + playerMessage);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            closeConnection();
        }
    }

    /**
     * Processes and sets the player's chosen name, ensuring uniqueness and validity.
     *
     * @throws IOException If an I/O error occurs.
     */
    private void handlePlayerName() throws IOException {
        while (true) {
            out.println("Enter your name: ");
            String proposedName = in.readLine();

            synchronized (playerNames) {
                if (proposedName != null && !proposedName.isEmpty() && !playerNames.contains(proposedName)) {
                    playerName = proposedName;
                    playerNames.add(playerName);
                    playerTokens.add(0); // Initialize tokens for new player
                    playerWriters.add(out);
                    sendPrivateMessage("Welcome " + playerName + "!");
                    break;
                } else {
                    sendPrivateMessage("Name already taken or invalid. Please choose another name.");
                }
            }
        }
    }

    /**
     * Sends a message to all connected players.
     *
     * @param message The message to broadcast.
     */
    private void broadcastMessage(String message) {
        synchronized (playerWriters) {
            for (PrintWriter writer : playerWriters) {
                writer.println(message);
            }
        }
    }

    /**
     * Handles player disconnection and updates all relevant game states.
     */
    private void handlePlayerExit() {
        synchronized (playerHandlers) {
            broadcastMessage(playerName + " has left the game.");

            // Remove player from all tracking collections
            playerHandlers.remove(this);
            playerNames.remove(playerName);
            playerWriters.remove(out);

            // If game is in progress, check if we need to end the round
            if (gameStarted) {
                boolean isEliminated = true;
                checkRoundEnd();

                // If not enough players, end the game
                if (playerHandlers.size() < MIN_PLAYERS) {
                    gameStarted = false;
                    broadcastMessage("Not enough players to continue. Game ended.");
                }
            }

            // Adjust currentPlayerIndex if needed
            if (currentPlayerIndex >= playerHandlers.size()) {
                currentPlayerIndex = 0;
            }
        }
    }

    /**
     * Processes incoming player commands and messages.
     *
     * @param message The command or message received from the player.
     */

    private void processMessage(String message) {
        if (message.startsWith("/play")) {
            handlePlayCommand();
        } else if (message.startsWith("/dm")) {
            System.out.println("Received /play command from " + playerName);
            System.out.println("currentPlayerIndex: " + currentPlayerIndex);
            System.out.println("It's " + playerHandlers.get(currentPlayerIndex).playerName + "'s turn.");
            handleDirectMessage(message);
        } else {
            // If it's not a command, treat it as a regular chat message
            broadcastMessage(playerName + ": " + message);
        }
    }

    /**
     * Handles direct message (DM) to a specific player.
     *
     * @param message The direct message command with player and message content.
     */
    private void handleDirectMessage(String message) {
        // Extract recipient's name and the message
        String[] splitMessage = message.split(" ", 3);
        if (splitMessage.length < 3) {
            sendPrivateMessage("Invalid format! Use /dm <playerName> <message>");
            return;
        }

        String recipientName = splitMessage[1];
        String directMessage = splitMessage[2];

        // Find the recipient by name
        PlayerHandler recipient = findPlayerByName(recipientName);
        if (recipient == null) {
            sendPrivateMessage("Player '" + recipientName + "' not found.");
            return;
        }

        // Send the message privately to the recipient
        recipient.sendPrivateMessage("DM from " + playerName + ": " + directMessage);
        sendPrivateMessage("DM to " + recipientName + ": " + directMessage);
    }

    /**
     * Processes the play command, allowing players to play a card if it is their turn.
     */

    private void handlePlayCommand() {
        System.out.println("handlePlayCommand triggered by: " + this.playerName);
        System.out.println("currentPlayerIndex: " + currentPlayerIndex);
        System.out.println("It's " + playerHandlers.get(currentPlayerIndex).playerName + "'s turn.");

        if (isEliminated) {
            sendPrivateMessage("You cannot play cards while eliminated from this round.");
            return;
        }

        if (!isPlayerTurn(this)) {
            System.out.println("Player is not allowed to play - it's not their turn.");
            sendPrivateMessage("It's not your turn!");
            return;
        }

        if (hand.size() == 2) {
            sendPrivateMessage("It's your turn! Your current hand is: " + hand);
            sendPrivateMessage("Type the name of the card you want to discard:");

            // Ask the player for their choice
            try {
                String cardToPlay = in.readLine().trim();

                // Validate if the chosen card exists in hand
                if (!hand.contains(cardToPlay)) {
                    sendPrivateMessage("Invalid choice. You don't have " + cardToPlay + " in your hand. Please try again.");
                    return;
                }

                hand.remove(cardToPlay); // Remove chosen card from hand
                playCard(cardToPlay); // Execute card action based on game rules

                if (!isGameEnding) {
                    sendPrivateMessage("You've played " + cardToPlay + ".");
                    nextTurn();
                }
            } catch (IOException e) {
                sendPrivateMessage("There was an error processing your choice. Please try again.");
                e.printStackTrace();
            }
        } else {
            sendPrivateMessage("You need two cards in your hand to use the /play command.");
        }
    }

    /**
     * Closes the player's connection and cleans up resources.
     */
    private void closeConnection() {
        try {
            if (out != null) {
                synchronized (playerWriters) {
                    playerWriters.remove(out);
                }
            }
            if (in != null) in.close();
            if (out != null) out.close();
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * Executes the action associated with the played card.
     *
     * @param cardName The name of the card being played.
     */
    private void playCard(String cardName) {
        if (!isPlayerTurn(this)) {
            sendPrivateMessage("It's not your turn!");
            return;
        }

        try {
            broadcastMessage(playerName + " played " + cardName);

            switch (cardName.toLowerCase()) {
                case "guard":
                    handleGuardCard();
                    break;
                case "priest":
                    handlePriestCard();
                    break;
                case "baron":
                    handleBaronCard();
                    break;
                case "handmaid":
                    handleHandmaidCard();
                    break;
                case "prince":
                    handlePrinceCard();
                    break;
                case "king":
                    handleKingCard();
                    break;
                case "countess":
                    handleCountessCard();
                    break;
                case "princess":
                    handlePrincessCard();
                    break;
                default:
                    sendPrivateMessage("Unknown card: " + cardName);
            }
        } catch (IOException e) {
            sendPrivateMessage("Error processing card action. Please try again.");
            e.printStackTrace();
        }
    }

    /**
     * Checks if it is the current player's turn.
     *
     * @param player The player being checked.
     * @return true if it's the player's turn; otherwise, false.
     */
    private boolean isPlayerTurn(PlayerHandler player) {
        this.player = player;
        System.out.println("Checking if it's " + player.playerName + "'s turn.");
        synchronized (playerHandlers) {
           return playerHandlers.indexOf(player) == currentPlayerIndex && !player.isEliminated;

        }
    }

    /**
     * Draws a card for the player, ensuring a maximum hand size of two cards.
     */
    private void drawCard() {
        if (hand.size() >= 2) {
            sendPrivateMessage("You already have 2 cards!");
            return;
        }

        String card = deck.drawCard();
        if (card != null) {
            hand.add(card);
            sendPrivateMessage("You drew: " + card);
            sendPrivateMessage("Your hand: " + hand);
        } else {
            sendPrivateMessage("No cards left in the deck!");
            checkRoundEnd();
        }
    }

    // Card handling methods
    private void handleGuardCard() throws IOException {
        sendPrivateMessage("Name a player to target and a card to guess (except Guard):");
        sendPrivateMessage("Format: playername cardname");
        String input = in.readLine();
        String[] parts = input.split(" ", 2);

        if (parts.length != 2) {
            sendPrivateMessage("Invalid input format!");
            return;
        }

        PlayerHandler target = findPlayerByName(parts[0]);
        String guessedCard = parts[1].toLowerCase();

        if (target == null || target == this || target.isProtected || target.isEliminated) {
            sendPrivateMessage("Invalid target player!");
            return;
        }

        if (guessedCard.equals("guard")) {
            sendPrivateMessage("You cannot guess Guard!");
            return;
        }

        if (target.hand.stream().anyMatch(card -> card.toLowerCase().equals(guessedCard))) {
            broadcastMessage(playerName + " correctly guessed " + target.playerName + "'s card!");
            target.setEliminated(true);
            broadcastMessage(target.playerName + " has been eliminated from this round!");
        } else {
            sendPrivateMessage("Wrong guess!");
        }
    }

    private void handlePriestCard() throws IOException {
        sendPrivateMessage("Choose a player to look at their hand:");
        String targetName = in.readLine();
        PlayerHandler target = findPlayerByName(targetName);

        if (target == null || target == this || target.isProtected || target.isEliminated) {
            sendPrivateMessage("Invalid target player!");
            return;
        }

        sendPrivateMessage(target.playerName + "'s hand: " + target.hand);
    }

    private void handleBaronCard() throws IOException {
        sendPrivateMessage("Choose a player to compare hands with:");
        String targetName = in.readLine();
        PlayerHandler target = findPlayerByName(targetName);

        if (target == null || target == this || target.isProtected || target.isEliminated) {
            sendPrivateMessage("Invalid target player!");
            return;
        }

        int playerCard = deck.getCardPoints(hand.get(0));
        int targetCard = deck.getCardPoints(target.hand.get(0));

        if (playerCard > targetCard) {
            target.setEliminated(true);
            broadcastMessage(target.playerName + " was eliminated by " + playerName + "'s Baron!");
        } else if (playerCard < targetCard) {
            setEliminated(true);
            broadcastMessage(playerName + " was eliminated by their own Baron!");
        } else {
            broadcastMessage("Baron comparison resulted in a tie!");
        }
    }

    private void handleHandmaidCard() {
        isProtected = true;
        broadcastMessage(playerName + " is protected until their next turn!");
    }

    private void handlePrinceCard() throws IOException {
        sendPrivateMessage("Choose a player to force to discard their hand:");
        String targetName = in.readLine();
        PlayerHandler target = findPlayerByName(targetName);

        if (target == null || target.isProtected || target.isEliminated) {
            sendPrivateMessage("Invalid target player!");
            return;
        }

        String discardedCard = target.hand.remove(0);
        if (discardedCard.equalsIgnoreCase("princess")) {
            target.setEliminated(true);
            broadcastMessage(target.playerName + " was forced to discard the Princess and is eliminated!");
        }

        String newCard = deck.drawCard();
        if (newCard != null) {
            target.hand.add(newCard);
            target.sendPrivateMessage("You drew: " + newCard);
        }
    }

    private void handleKingCard() throws IOException {
        sendPrivateMessage("Choose a player to trade hands with:");
        String targetName = in.readLine();
        PlayerHandler target = findPlayerByName(targetName);

        if (target == null || target == this || target.isProtected || target.isEliminated) {
            sendPrivateMessage("Invalid target player!");
            return;
        }

        List<String> tempHand = new ArrayList<>(hand);
        hand.clear();
        hand.addAll(target.hand);
        target.hand.clear();
        target.hand.addAll(tempHand);

        sendPrivateMessage("Your new hand: " + hand);
        target.sendPrivateMessage("Your new hand: " + target.hand);
        broadcastMessage(playerName + " traded hands with " + target.playerName);
    }

    private void handleCountessCard() {
        // Countess has no active effect, it must be discarded if held with King or Prince
        broadcastMessage(playerName + " played the Countess");
    }

    private void handlePrincessCard() {
        setEliminated(true);
        broadcastMessage(playerName + " played the Princess and is eliminated!");
    }

    /**
     * Finds a player by their name.
     *
     * @param name The name of the player to find.
     * @return The PlayerHandler for the specified player, or null if not found.
     */
    private PlayerHandler findPlayerByName(String name) {
        synchronized (playerHandlers) {
            return playerHandlers.stream()
                    .filter(p -> p.playerName.equalsIgnoreCase(name))
                    .findFirst()
                    .orElse(null);
        }
    }

    /**
     * Checks if the game should start based on the number of connected players.
     */
    private void checkForGameStart() {
        synchronized (playerNames) {
            if (playerNames.size() < MIN_PLAYERS) {
                broadcastMessage("Waiting for more players. Need at least " + MIN_PLAYERS + " players to start.");
                return;
            }

            if (!gameStarted && playerNames.size() >= MIN_PLAYERS && playerNames.size() <= MAX_PLAYERS) {
                gameStarted = true;
                broadcastMessage("Game is starting with " + playerNames.size() + " players!");
                startNewRound();
            } else if (playerNames.size() > MAX_PLAYERS) {
                sendPrivateMessage("Server is full. Cannot start game.");
            }
        }
    }
    /**
     * Sends a private message to the player.
     *
     * @param message The message to send privately.
     */
    private void sendPrivateMessage(String message) {
        if (out != null) {
            out.println(message);
        }
    }

    /**
     * Handles playing a specific card from the player's hand.
     *
     * @param cardToPlay The card the player wishes to play.
     */



    private void handlePlayCard(String cardToPlay) {
        if (isEliminated) {
            sendPrivateMessage("You cannot play cards while eliminated from this round.");
            return;
        }

        if (!isPlayerTurn(this)) {
            sendPrivateMessage("It's not your turn!");
            return;
        }

        // Check if player is trying to play Countess illegally
        if ((hand.contains("King") || hand.contains("Prince")) &&
                hand.contains("Countess") &&
                !cardToPlay.equals("Countess")) {
            sendPrivateMessage("You must play the Countess when you have a King or Prince!");
            return;
        }

        if (hand.contains(cardToPlay)) {
            // Remove the card from hand before playing it
            hand.remove(cardToPlay);

            // Play the card
            playCard(cardToPlay);

            // Check if the round should end
            if (!isGameEnding) {
                checkRoundEnd();
            }

            // If player wasn't eliminated by their card play and game isn't ending,
            // move to next turn
            if (!isEliminated && !isGameEnding) {
                nextTurn();
            }
        } else {
            sendPrivateMessage("You don't have that card in your hand!");
        }
    }

    /**
     * Moves to the next player's turn, skipping eliminated players.
     */
    private synchronized void nextTurn() {
        synchronized (playerHandlers) {
            System.out.println("nextTurn triggered.");
            System.out.println("currentPlayerIndex before increment: " + currentPlayerIndex);

            // Increment the current player index to move to the next player
           System.out.println("Current Player Index before: " + currentPlayerIndex);
            currentPlayerIndex = (currentPlayerIndex + 1) % playerHandlers.size();
           System.out.println("Current Player Index after: " + currentPlayerIndex);

            // Find the next active (non-eliminated) player
            PlayerHandler nextPlayer = playerHandlers.get(currentPlayerIndex);
            while (nextPlayer.isEliminated) {
                currentPlayerIndex = (currentPlayerIndex + 1) % playerHandlers.size();
                nextPlayer = playerHandlers.get(currentPlayerIndex);
            }

            nextPlayer.isProtected = false;

            // Check if only one player is still active (remaining players who are not eliminated)
            int activePlayers = 0;
            for (PlayerHandler player : playerHandlers) {
                if (!player.isEliminated) {
                    activePlayers++;
                }
            }

            // If only one active player remains, they win the game
            if (activePlayers == 1) {
                for (PlayerHandler player : playerHandlers) {
                    if (!player.isEliminated) {
                        // Declare the winner and reset the game
                        broadcastMessage(player.playerName + " has won the game!");
                        resetGame();
                        return;  // End the method here, as the game is reset
                    }
                }
            }


            // Notify all players about the next turn
            broadcastMessage("It's " + nextPlayer.playerName + "'s turn.");

            // Draw a card if they don’t have two cards
            if (nextPlayer.hand.size() < 2) {
                nextPlayer.drawCard();
            }

            // Send a private message to the next player with their hand
            nextPlayer.sendPrivateMessage("It's your turn! Your hand: " + nextPlayer.hand);
        }
    }

    /**
     * Checks if the player is eliminated.
     *
     * @return true if the player is eliminated, false otherwise.
     */
    private boolean isEliminated() {
        return isEliminated;
    }

    /**
     * Sets the player's elimination status.
     *
     * @param eliminated The elimination status to set.
     */
    private void setEliminated(boolean eliminated) {
        this.isEliminated = eliminated;
        if (eliminated) {
            broadcastMessage(playerName + " has been eliminated from this round!");
            hand.clear(); // Clear the eliminated player's hand

            // Check if the round should end
            checkRoundEnd();
        }
    }

    /**
     * Checks if the round should end based on active players or if the deck is empty.
     */
    private void checkRoundEnd() {
        System.out.println("checkRoundEnd triggered.");
        synchronized (playerHandlers) {
            // Count active players
            int activePlayers = 0;
            PlayerHandler lastActivePlayer = null;

            for (PlayerHandler player : playerHandlers) {
                if (!player.isEliminated()) {
                    activePlayers++;
                    lastActivePlayer = player;
                }
            }

            // Round ends if only one player remains or deck is empty
            if (activePlayers == 1 || deck.isEmpty()) {
                isGameEnding = true; // Set flag to prevent recursive calls

                if (lastActivePlayer != null) {
                    lastActivePlayer.tokens++;
                    System.out.println("Broadcasting win message: " + lastActivePlayer.playerName + " wins this round! They now have " + lastActivePlayer.tokens + " tokens.");
                    broadcastMessage(lastActivePlayer.playerName + " wins this round! They now have " +
                            lastActivePlayer.tokens + " tokens.");

                    // Check if the game is won
                    int requiredTokens = WINNING_TOKEN_THRESHOLD[playerHandlers.size()];
                    System.out.println("Required tokens: " + requiredTokens + ", " + lastActivePlayer.playerName + " tokens: " + lastActivePlayer.tokens);
                    if (lastActivePlayer.tokens >= requiredTokens) {
                        broadcastMessage(lastActivePlayer.playerName + " has won the game with " +
                                lastActivePlayer.tokens + " tokens!");
                        resetGame();
                    } else {
                        // Start a new round after a short delay
                        try {
                            Thread.sleep(3000); // Give players time to see the results
                            startNewRound();
                        } catch (InterruptedException e) {
                            e.printStackTrace();
                        }
                    }
                } else {
                    broadcastMessage("Round ended in a draw! Starting new round...");
                    startNewRound();
                }
                isGameEnding = false; // Reset flag
            }
        }
    }

    /**
     * Starts a new round by resetting players, reshuffling the deck, and dealing cards.
     */
    private void startNewRound() {
        synchronized (playerHandlers) {
            // Reset all players for new round
            for (PlayerHandler player : playerHandlers) {
                player.setEliminated(false);
                player.isProtected = false;
                player.hand.clear();
            }

            // Reset and shuffle deck
            deck.resetDeck();
            deck.shuffleDeck();

            // Deal initial cards
            for (PlayerHandler player : playerHandlers) {
                String card = deck.drawCard();
                if (card != null) {
                    player.hand.add(card);
                    player.sendPrivateMessage("Your starting card is: " + card);
                }
            }

            // Reset turn counter and start first turn
            currentPlayerIndex = 0;
            broadcastMessage("New round started! It's " +
                    playerHandlers.get(currentPlayerIndex).playerName + "'s turn.");

            PlayerHandler firstPlayer = playerHandlers.get(currentPlayerIndex);
            firstPlayer.drawCard(); // Draw second card for first player
            firstPlayer.sendPrivateMessage("It's your turn! Your hand: " + firstPlayer.hand);
        }
    }

    // Add these fields to the class
    private static boolean isGameEnding = false; // Flag to prevent recursive round end checks
    private final Object gameLock = new Object(); // Lock object for synchronization

    // Add this method to properly reset the game
    /**
     * Resets the game by clearing player states and resetting the deck.
     */
    private void resetGame() {
        synchronized (gameLock) {
            gameStarted = false;
            isGameEnding = false;
           currentPlayerIndex = 0;

            // Reset all player states
            for (PlayerHandler player : playerHandlers) {
                player.tokens = 0;
                player.hand.clear();
                player.isEliminated = false;
                player.isProtected = false;
            }

            // Reset deck
            deck.resetDeck();

            broadcastMessage("Game has been reset. Starting new game...");
            checkForGameStart();
        }
    }
}

          