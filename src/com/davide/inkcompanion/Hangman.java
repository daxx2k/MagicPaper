package com.davide.inkcompanion;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import org.json.JSONException;
import org.json.JSONObject;

public final class Hangman {
    private static final int MAX_ERRORS = 6;
    private static final String[] IT = {"BALENA","CASTELLO","DELFINO","FARFALLA","GIRASOLE","LANTERNA","MONTAGNA","PIGNA","QUADERNO","VULCANO"};
    private static final String[] EN = {"CASTLE","DOLPHIN","GARDEN","LANTERN","MOUNTAIN","NOTEBOOK","OCTOPUS","ROCKET","SUNFLOWER","VOLCANO"};

    public static final class Turn {
        public final String state, reply;
        private Turn(String state, String reply) { this.state = state; this.reply = reply; }
    }

    private Hangman() {}

    public static Turn play(String saved, String input) throws JSONException {
        String command = input.trim().toLowerCase(Locale.ROOT).replaceFirst("[.!?]+$", "").trim();
        if (command.matches("(play |new |let's play )?hangman")
                || command.matches("(giochiamo (a|all['’])\\s*|nuovo )?(l['’])?impiccato")) {
            boolean italian = command.endsWith("impiccato");
            String[] words = italian ? IT : EN;
            return render(words[ThreadLocalRandom.current().nextInt(words.length)], "", italian, "");
        }
        if (saved.isEmpty()) return null;
        JSONObject previous = new JSONObject(saved);
        boolean italian = previous.getBoolean("italian");
        if (command.matches("stop hangman|basta impiccato|esci dall['’]impiccato")) {
            return new Turn("", italian ? "Partita chiusa." : "Game ended.");
        }
        String guess = command.replaceFirst("^(lettera|letter)\\s+", "").toUpperCase(Locale.ROOT);
        if (!guess.matches("[A-Z]")) return null;
        String word = previous.getString("word"), guessed = previous.getString("guessed");
        if (guessed.indexOf(guess) >= 0) return render(word, guessed, italian, italian ? "Lettera gia provata. " : "Already tried. ");
        return render(word, guessed + guess, italian, "");
    }

    private static Turn render(String word, String guessed, boolean italian, String prefix) throws JSONException {
        int errors = 0;
        StringBuilder wrong = new StringBuilder();
        for (int i = 0; i < guessed.length(); i++) {
            char letter = guessed.charAt(i);
            if (word.indexOf(letter) < 0) {
                if (wrong.length() > 0) wrong.append(' ');
                wrong.append(letter);
                errors++;
            }
        }
        StringBuilder visible = new StringBuilder();
        boolean solved = true;
        for (int i = 0; i < word.length(); i++) {
            if (i > 0) visible.append(' ');
            char letter = word.charAt(i);
            boolean found = guessed.indexOf(letter) >= 0;
            visible.append(found ? letter : '-');
            solved &= found;
        }
        if (solved) return new Turn("", (italian ? "Hai vinto! " : "You win! ") + word);
        if (errors >= MAX_ERRORS) return new Turn("", (italian ? "La parola era " : "The word was ") + word + ".");
        String state = new JSONObject().put("word", word).put("guessed", guessed).put("italian", italian).toString();
        String count = italian ? "Tentativi rimasti: " : "Guesses left: ";
        String misses = wrong.length() == 0 ? "" : (italian ? "  Errori: " : "  Misses: ") + wrong;
        return new Turn(state, visible + "\n" + prefix + count + (MAX_ERRORS - errors) + misses
                + (guessed.isEmpty() ? (italian ? "\nScrivi una lettera." : "\nWrite a letter.") : ""));
    }
}
