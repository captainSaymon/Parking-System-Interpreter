package parking;

import org.antlr.v4.runtime.*;
import org.antlr.v4.runtime.tree.ParseTreeWalker;
import parking.generated.ParkingLexer;
import parking.generated.ParkingParser;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;

public class Main {

    // nasluchuje bledy
    static class ErrorCollector extends BaseErrorListener {
        int count = 0;
        @Override
        public void syntaxError(Recognizer<?, ?> r, Object sym, int line, int pos, String msg, RecognitionException e) {
            count++;
            System.out.println("[ERROR] Błąd składniowy w linii " + line + ":" + pos + ": " + msg + " -> SYGNAŁ SPRZĘTOWY: Zablokowano. Operacja odrzucona.");
        }
    }

    public static void main(String[] args) throws Exception {
        // kodowanie na utf-8
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));

        // pobeiranie danych wejsciowych
        String file = args.length > 0 ? args[0] : "input/wejscie.txt";
        CharStream input = CharStreams.fromPath(Paths.get(file), StandardCharsets.UTF_8);

        ErrorCollector errors = new ErrorCollector();

        // tworzenie leksera
        ParkingLexer lexer = new ParkingLexer(input);

        // ustawianie wlasnego przechwytywania bledow
        lexer.removeErrorListeners();
        lexer.addErrorListener(errors);

        // pobranie tokenow i tworzenie parsera
        ParkingParser parser = new ParkingParser(new CommonTokenStream(lexer));

        // ustawianie wlasnego przechwytywania bledow
        parser.removeErrorListeners();
        parser.addErrorListener(errors);

        // uruchomienie reguly start i tworzenie drzewa
        ParkingParser.StartContext tree = parser.start();

        // zakonczenie przy bledzie
        if (errors.count > 0) return;

        try {
            // tworzenie interpretora z przekzaniem drzewa
            ParseTreeWalker.DEFAULT.walk(new ParkingInterpreter(), tree);
        }
        catch (RuntimeException e) {
            // przechywtywanie bledu przy nie poprawnej instrukcji (blad semantyczny)
            System.out.println("[ERROR] Błąd semantyczny: " + e.getMessage());
        }
    }
}