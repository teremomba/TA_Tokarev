package pr4.cli;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import pr4.grammar.Grammar;
import pr4.grammar.GrammarLoader;
import pr4.parsing.Parser;
import pr4.parsing.ParseResult;

/** Общий ввод-вывод. Алгоритм и загрузчик передаются через интерфейсы. */
public final class ConsoleApplication {
    private final Parser parser;
    private final GrammarLoader loader;
    private final ParseTreePrinter treePrinter = new ParseTreePrinter();
    private final String algorithmName;
    private final String launchCommand;

    public ConsoleApplication(Parser parser, GrammarLoader loader,
                              String algorithmName, String launchCommand) {
        this.parser = parser;
        this.loader = loader;
        this.algorithmName = algorithmName;
        this.launchCommand = launchCommand;
    }

    public int run(String[] args) {
        if (args.length < 1) {
            System.err.println("Usage: " + launchCommand + " grammar.jff [--trace] [strings...]");
            return 1;
        }
        try {
            Grammar grammar = loader.load(args[0]);
            parser.validateGrammar(grammar);
            boolean trace = args.length > 1 && "--trace".equals(args[1]);
            int firstInput = trace ? 2 : 1;
            System.out.println("Algorithm: " + algorithmName);
            System.out.println("Grammar: " + args[0] + " | Start: " + grammar.start);
            if (firstInput < args.length) {
                for (int i = firstInput; i < args.length; i++) {
                    analyze(grammar, decodeInput(args[i]), trace);
                }
            } else {
                System.out.println("Enter one string per line. Empty line = eps. Type exit to quit.");
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(System.in, StandardCharsets.UTF_8));
                String line;
                while ((line = reader.readLine()) != null) {
                    if ("exit".equalsIgnoreCase(line.trim())) {
                        break;
                    }
                    analyze(grammar, decodeInput(line), trace);
                }
            }
            return 0;
        } catch (Exception exception) {
            System.err.println("Error: " + exception.getMessage());
            return 1;
        }
    }

    private void analyze(Grammar grammar, String input, boolean trace) {
        ParseResult result = parser.parse(grammar, input);
        if (trace) {
            for (String line : result.trace()) {
                System.out.println(line);
            }
            if (result.accepted()) {
                System.out.println("Parse tree:");
                treePrinter.print(result.tree(), System.out);
            }
        }
        System.out.println("Input: " + (input.isEmpty() ? "eps" : input)
                + " | Result: " + (result.accepted() ? "Accept" : "Reject"));
    }

    private static String decodeInput(String input) {
        return "eps".equals(input) || "\u03b5".equals(input) ? "" : input;
    }
}
