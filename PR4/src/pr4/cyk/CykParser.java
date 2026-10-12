package pr4.cyk;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import pr4.grammar.Grammar;
import pr4.grammar.Rule;
import pr4.parsing.ParseResult;
import pr4.parsing.Parser;
import pr4.parsing.ParseTree;

/** Восходящий КЯК: таблица НФХ и восстановление дерева по разбиениям. */
public final class CykParser implements Parser {
    @Override
    public void validateGrammar(Grammar grammar) {
        if (grammar == null) {
            throw new IllegalArgumentException("Grammar is required.");
        }
        for (Rule rule : grammar.rules) {
            boolean terminal = rule.right.length() == 1
                    && !grammar.variables.contains(rule.right.charAt(0));
            boolean binary = rule.right.length() == 2
                    && grammar.variables.contains(rule.right.charAt(0))
                    && grammar.variables.contains(rule.right.charAt(1));
            boolean startEmpty = rule.left == grammar.start && rule.right.isEmpty();
            if (!terminal && !binary && !startEmpty) {
                throw new IllegalArgumentException(
                        "CYK requires CNF: invalid rule " + rule.left + " -> " + rule.right);
            }
        }
        boolean hasEmptyStart = false;
        for (Rule rule : grammar.rules) {
            hasEmptyStart |= rule.left == grammar.start && rule.right.isEmpty();
        }
        if (hasEmptyStart) {
            for (Rule rule : grammar.rules) {
                if (rule.right.indexOf(grammar.start) >= 0) {
                    throw new IllegalArgumentException(
                            "In CNF with S -> eps, S cannot occur on right sides.");
                }
            }
        }
    }

    private static final class CykLink {
        final Rule rule;
        final int split;

        CykLink(Rule rule, int split) {
            this.rule = rule;
            this.split = split;
        }
    }

    private static final class CykResult implements ParseResult {
        final Map<Character, CykLink>[][] table;
        final ParseTree tree;
        final String input;

        CykResult(Map<Character, CykLink>[][] table, ParseTree tree, String input) {
            this.table = table;
            this.tree = tree;
            this.input = input;
        }

        @Override
        public ParseTree tree() {
            return tree;
        }

        @Override
        public List<String> trace() {
            List<String> lines = new ArrayList<String>();
            lines.add("CYK table T[i,length], positions start at 1:");
            for (int length = 1; length <= input.length(); length++) {
                StringBuilder row = new StringBuilder("length " + length + ": ");
                for (int i = 0; i + length <= input.length(); i++) {
                    if (i != 0) {
                        row.append("; ");
                    }
                    row.append("T[").append(i + 1).append(',').append(length)
                            .append("]=").append(table[i][length].keySet());
                }
                lines.add(row.toString());
            }
            if (input.isEmpty()) {
                lines.add("Empty input: accepted iff the grammar has S -> eps.");
            }
            return Collections.unmodifiableList(lines);
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public ParseResult parse(Grammar grammar, String input) {
        validateGrammar(grammar);
        int n = input.length();
        Map<Character, CykLink>[][] table =
                (Map<Character, CykLink>[][]) new Map<?, ?>[n][n + 1];
        List<Rule> binaryRules = new ArrayList<Rule>();
        Map<Character, List<Rule>> terminalRules = new LinkedHashMap<Character, List<Rule>>();
        for (Rule rule : grammar.rules) {
            if (rule.right.length() == 2) {
                binaryRules.add(rule);
            } else if (rule.right.length() == 1) {
                char terminal = rule.right.charAt(0);
                List<Rule> matching = terminalRules.get(terminal);
                if (matching == null) {
                    matching = new ArrayList<Rule>();
                    terminalRules.put(terminal, matching);
                }
                matching.add(rule);
            } else if (n == 0 && rule.left == grammar.start) {
                return new CykResult(table,
                        ParseTree.variable(grammar.start, Collections.<ParseTree>emptyList()), input);
            }
        }
        for (int i = 0; i < n; i++) {
            for (int length = 1; i + length <= n; length++) {
                table[i][length] = new LinkedHashMap<Character, CykLink>();
            }
            List<Rule> matching = terminalRules.get(input.charAt(i));
            if (matching != null) {
                for (Rule rule : matching) {
                    table[i][1].put(rule.left, new CykLink(rule, 0));
                }
            }
        }
        // В T[i,length] помещаются все нетерминалы, выводящие данную подстроку.
        for (int length = 2; length <= n; length++) {
            for (int i = 0; i + length <= n; i++) {
                for (int split = 1; split < length; split++) {
                    for (Rule rule : binaryRules) {
                        if (table[i][split].containsKey(rule.right.charAt(0))
                                && table[i + split][length - split].containsKey(
                                        rule.right.charAt(1))
                                && !table[i][length].containsKey(rule.left)) {
                            table[i][length].put(rule.left, new CykLink(rule, split));
                        }
                    }
                }
            }
        }
        ParseTree tree = n > 0 && table[0][n].containsKey(grammar.start)
                ? cykTree(table, 0, n, grammar.start) : null;
        return new CykResult(table, tree, input);
    }

    /** REDUCE из лекции: восстановление дерева по правилу и разбиению ячейки. */
    private static ParseTree cykTree(Map<Character, CykLink>[][] table,
                                int i, int length, char variable) {
        CykLink link = table[i][length].get(variable);
        List<ParseTree> children;
        if (length == 1) {
            children = Collections.singletonList(ParseTree.terminal(link.rule.right.charAt(0)));
        } else {
            children = Arrays.asList(
                    cykTree(table, i, link.split, link.rule.right.charAt(0)),
                    cykTree(table, i + link.split, length - link.split,
                            link.rule.right.charAt(1)));
        }
        return ParseTree.variable(variable, children);
    }
}
