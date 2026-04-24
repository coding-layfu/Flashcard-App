package model;

public class Flashcard {
    private String question;
    private String answer;

    public Flashcard(String question, String answer) {
        this.question = question;
        this.answer = answer;
    }

    public String getQuestion() { return question; }
    public String getAnswer() { return answer; }

    // Convert to file format
    public String toFileString() {
        return question + "|" + answer;
    }

    // Convert from file format
    public static Flashcard fromFileString(String line) {
        String[] parts = line.split("\\|");
        return new Flashcard(parts[0], parts[1]);
    }
}