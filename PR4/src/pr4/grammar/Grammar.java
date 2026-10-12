package pr4.grammar;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Неизменяемая КСГ: односимвольные нетерминалы A-Z, начальный символ первой продукции. */
public final class Grammar {
    public final char start;
    public final List<Rule> rules;
    public final Set<Character> variables;
    public final Map<Character, List<Integer>> byLeft;

    public Grammar(List<Rule> rules) {
        if (rules.isEmpty()) {
            throw new IllegalArgumentException("Grammar has no productions.");
        }
        this.rules = Collections.unmodifiableList(new ArrayList<Rule>(rules));
        start = this.rules.get(0).left;
        Set<Character> symbols = new LinkedHashSet<Character>();
        Map<Character, List<Integer>> indexesByLeft = new LinkedHashMap<Character, List<Integer>>();
        for (int i = 0; i < this.rules.size(); i++) {
            Rule rule = this.rules.get(i);
            if (!isUpperVariable(rule.left)) {
                throw new IllegalArgumentException("Left sides must be single uppercase letters A-Z.");
            }
            symbols.add(rule.left);
            List<Integer> indexes = indexesByLeft.get(rule.left);
            if (indexes == null) {
                indexes = new ArrayList<Integer>();
                indexesByLeft.put(rule.left, indexes);
            }
            indexes.add(i);
        }
        for (Rule rule : this.rules) {
            for (int i = 0; i < rule.right.length(); i++) {
                char symbol = rule.right.charAt(i);
                if (isUpperVariable(symbol) && !symbols.contains(symbol)) {
                    throw new IllegalArgumentException("Undefined variable: " + symbol);
                }
            }
        }
        for (Map.Entry<Character, List<Integer>> entry : indexesByLeft.entrySet()) {
            entry.setValue(Collections.unmodifiableList(entry.getValue()));
        }
        variables = Collections.unmodifiableSet(symbols);
        byLeft = Collections.unmodifiableMap(indexesByLeft);
    }

    static boolean isUpperVariable(char symbol) {
        return symbol >= 'A' && symbol <= 'Z';
    }
}
