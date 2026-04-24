package service;

import model.Flashcard;
import java.util.*;
import java.io.*;

public class FlashcardManager {
    private ArrayList<Flashcard> cards = new ArrayList<>();

    public void addCard(Flashcard card) {
        cards.add(card);
    }

    public void deleteCard(int index) {
        if (index >= 0 && index < cards.size()) {
            cards.remove(index);
        }
    }

    public ArrayList<Flashcard> getCards() {
        return cards;
    }

    public boolean saveToFile(String filename) {
        try (PrintWriter writer = new PrintWriter(new FileWriter(filename))) {
            for (Flashcard card : cards) {
                writer.println(card.toFileString());
            }
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    public boolean loadFromFile(String filename) {
        cards.clear();
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = reader.readLine()) != null) {
                cards.add(Flashcard.fromFileString(line));
            }
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}