package pr4.earley;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import pr4.grammar.Grammar;
import pr4.grammar.Rule;
import pr4.parsing.ParseResult;
import pr4.parsing.Parser;
import pr4.parsing.ParseTree;

/** Нисходящий Эрли: предсказатель, считыватель и завершатель, без требования НФХ. */
public final class EarleyParser implements Parser {
    @Override
    public void validateGrammar(Grammar grammar) {
        if (grammar == null) {
            throw new IllegalArgumentException("Grammar is required.");
        }
        // Ограничения односимвольного представления проверены моделью Grammar.
    }

    /** Ситуация Эрли: номер продукции, положение точки, начало подстроки. */
    private static final class Item {
        final int rule;
        final int dot;
        final int origin;
        final List<ParseTree> children;

        Item(int rule, int dot, int origin, List<ParseTree> children) {
            this.rule = rule;
            this.dot = dot;
            this.origin = origin;
            this.children = Collections.unmodifiableList(new ArrayList<ParseTree>(children));
        }

        Item advance(ParseTree child) {
            List<ParseTree> nextChildren = new ArrayList<ParseTree>(children);
            nextChildren.add(child);
            return new Item(rule, dot + 1, origin, nextChildren);
        }

        @Override
        public boolean equals(Object object) {
            if (!(object instanceof Item)) {
                return false;
            }
            Item other = (Item) object;
            return rule == other.rule && dot == other.dot && origin == other.origin;
        }

        @Override
        public int hashCode() {
            return (31 * rule + dot) * 31 + origin;
        }
    }

    private static final class Column {
        final Set<Item> items = new LinkedHashSet<Item>();
        final List<Item> agenda = new ArrayList<Item>();
        final Map<Character, List<Item>> waiting = new LinkedHashMap<Character, List<Item>>();
        final Map<Character, ParseTree> emptyCompleted = new LinkedHashMap<Character, ParseTree>();

        void add(Item item) {
            if (items.add(item)) {
                agenda.add(item);
            }
        }
    }

    private static final class EarleyResult implements ParseResult {
        final List<Column> chart;
        final List<Rule> rules;
        final ParseTree tree;
        final String input;

        EarleyResult(List<Column> chart, List<Rule> rules, ParseTree tree, String input) {
            this.chart = chart;
            this.rules = rules;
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
            lines.add("Earley chart for #" + input + "#; S' -> "
                    + rules.get(0).right + ":");
            for (int i = 0; i < chart.size(); i++) {
                lines.add("M[" + i + "] (" + chart.get(i).items.size() + " items):");
                for (Item item : chart.get(i).items) {
                    Rule rule = rules.get(item.rule);
                    String left = item.rule == 0 ? "S'" : String.valueOf(rule.left);
                    lines.add("  [" + left + " -> "
                            + rule.right.substring(0, item.dot) + "."
                            + rule.right.substring(item.dot) + ", " + item.origin + "]");
                }
            }
            return Collections.unmodifiableList(lines);
        }
    }

    /** Бесконтекстный Эрли: предсказатель, считыватель, завершатель. */
    @Override
    public ParseResult parse(Grammar grammar, String input) {
        validateGrammar(grammar);
        String bounded = "#" + input + "#";
        List<Rule> rules = new ArrayList<Rule>();
        rules.add(new Rule('@', "#" + grammar.start + "#"));
        rules.addAll(grammar.rules);
        List<Column> chart = new ArrayList<Column>();
        for (int i = 0; i <= bounded.length(); i++) {
            chart.add(new Column());
        }
        chart.get(0).add(new Item(0, 0, 0, Collections.<ParseTree>emptyList()));
        for (int i = 0; i <= bounded.length(); i++) {
            Column current = chart.get(i);
            // Новые ситуации добавляются в конец списка; каждая обрабатывается один раз.
            for (int cursor = 0; cursor < current.agenda.size(); cursor++) {
                Item item = current.agenda.get(cursor);
                Rule rule = rules.get(item.rule);
                if (item.dot == rule.right.length()) {
                    // Завершатель: A выведен из подстроки [origin,i).
                    ParseTree completed = ParseTree.variable(rule.left, item.children);
                    if (item.origin == i && !current.emptyCompleted.containsKey(rule.left)) {
                        current.emptyCompleted.put(rule.left, completed);
                    }
                    List<Item> parents = chart.get(item.origin).waiting.get(rule.left);
                    if (parents != null) {
                        for (Item parent : new ArrayList<Item>(parents)) {
                            current.add(parent.advance(completed));
                        }
                    }
                } else {
                    char next = rule.right.charAt(item.dot);
                    if (grammar.variables.contains(next)) {
                        List<Item> parents = current.waiting.get(next);
                        if (parents == null) {
                            parents = new ArrayList<Item>();
                            current.waiting.put(next, parents);
                        }
                        parents.add(item);
                        // Предсказатель: все продукции ожидаемого нетерминала.
                        for (Integer index : grammar.byLeft.get(next)) {
                            current.add(new Item(index + 1, 0, i,
                                    Collections.<ParseTree>emptyList()));
                        }
                        // Если пустой вывод уже завершён, новый родитель тоже продвигается.
                        // Это устраняет зависимость обработки epsilon-правил от порядка.
                        ParseTree empty = current.emptyCompleted.get(next);
                        if (empty != null) {
                            current.add(item.advance(empty));
                        }
                    } else if (i < bounded.length() && next == bounded.charAt(i)) {
                        // Считыватель: совпавший терминал переносит ситуацию в M[i+1].
                        chart.get(i + 1).add(item.advance(ParseTree.terminal(next)));
                    }
                }
            }
        }
        ParseTree tree = null;
        for (Item item : chart.get(bounded.length()).items) {
            if (item.rule == 0 && item.dot == 3 && item.origin == 0) {
                // Средний ребёнок дополненного правила - дерево исходной грамматики.
                tree = item.children.get(1);
                break;
            }
        }
        return new EarleyResult(chart, rules, tree, input);
    }
}
