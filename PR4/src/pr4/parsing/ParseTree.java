package pr4.parsing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Неизменяемое дерево; его представление в консоли вынесено в ParseTreePrinter. */
public final class ParseTree {
    public final String label;
    public final boolean nonterminal;
    public final List<ParseTree> children;

    public ParseTree(String label, boolean nonterminal, List<ParseTree> children) {
        this.label = label;
        this.nonterminal = nonterminal;
        this.children = Collections.unmodifiableList(new ArrayList<ParseTree>(children));
    }

    public static ParseTree terminal(char symbol) {
        return new ParseTree(String.valueOf(symbol), false, Collections.<ParseTree>emptyList());
    }

    public static ParseTree variable(char symbol, List<ParseTree> children) {
        return new ParseTree(String.valueOf(symbol), true, children);
    }

}
