package pr4.cyk;

import pr4.cli.ConsoleApplication;
import pr4.grammar.JflapGrammarLoader;

/** Самостоятельная точка запуска; второй алгоритм не входит в её зависимости. */
public final class CykMain {
    private CykMain() {
    }

    public static void main(String[] args) {
        ConsoleApplication application = new ConsoleApplication(
                new CykParser(), new JflapGrammarLoader(), "CYK",
                "java -cp out/cyk pr4.cyk.CykMain");
        int exitCode = application.run(args);
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }
}
