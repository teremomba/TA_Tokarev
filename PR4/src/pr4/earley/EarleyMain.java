package pr4.earley;

import pr4.cli.ConsoleApplication;
import pr4.grammar.JflapGrammarLoader;

/** Самостоятельная точка запуска; второй алгоритм не входит в её зависимости. */
public final class EarleyMain {
    private EarleyMain() {
    }

    public static void main(String[] args) {
        ConsoleApplication application = new ConsoleApplication(
                new EarleyParser(), new JflapGrammarLoader(), "Earley",
                "java -cp out/earley pr4.earley.EarleyMain");
        int exitCode = application.run(args);
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }
}
