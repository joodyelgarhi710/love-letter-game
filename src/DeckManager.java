import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DeckManager {
    private List<String> deck;
    private final List<String> originalDeck; // Store the original deck

    public DeckManager() {
        this.originalDeck = initializeDeck();
        this.deck = new ArrayList<>(originalDeck); // Initialize the deck
    }

    // Initialize the original deck
    private List<String> initializeDeck() {
        List<String> deck = new ArrayList<>();
        // Add cards to the deck
        deck.add("Guard");
        deck.add("Guard");
        deck.add("Guard");
        deck.add("Guard");
        deck.add("Priest");
        deck.add("Priest");
        deck.add("Baron");
        deck.add("Handmaid");
        deck.add("Prince");
        deck.add("Prince");
        deck.add("King");
        deck.add("Countess");
        deck.add("Princess");
        return deck;
    }

    // Shuffle the deck
    public void shuffleDeck() {
        Collections.shuffle(deck);
    }

    // Draw a card from the deck
    public String drawCard() {
        if (!deck.isEmpty()) {
            return deck.remove(deck.size() - 1); // Draw the top card
        }
        return null; // No cards left to draw
    }

    // Reset the deck to the original state
    public void resetDeck() {
        this.deck = new ArrayList<>(originalDeck); // Restore the original deck
        shuffleDeck(); // Shuffle the deck after resetting
    }

    // Check if the deck is empty
    public boolean isEmpty() {
        return deck.isEmpty(); // Check the correct list
    }

    // Get the points of a specific card (add your own logic here)
    public int getCardPoints(String cardName) {
        switch (cardName) {
            case "Guard":
                return 1;  // Points for Guard
            case "Priest":
                return 2;  // Points for Priest
            case "Baron":
                return 3;  // Points for Baron
            case "Handmaid":
                return 4;  // Points for Handmaid
            case "Prince":
                return 5;  // Points for Prince
            case "King":
                return 6;  // Points for King
            case "Countess":
                return 7;  // Points for Countess
            case "Princess":
                return 8;  // Points for Princess
            default:
                return 0;  // If the card name is not recognized
        }
    }
}
