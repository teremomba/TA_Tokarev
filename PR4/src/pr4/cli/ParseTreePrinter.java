package pr4.cli;

import java.io.PrintStream;
import pr4.parsing.ParseTree;

/** Только текстовое представление дерева; алгоритмов распознавания здесь нет. */
public final class ParseTreePrinter {
    public void print(ParseTree tree, PrintStream output) {
        print(tree, output, "", true);
    }

    private void print(ParseTree tree, PrintStream output, String prefix, boolean last) {
        output.println(prefix + (last ? "`-- " : "+-- ") + tree.label);
        String childPrefix = prefix + (last ? "    " : "|   ");
        if (tree.nonterminal && tree.children.isEmpty()) {
            output.println(childPrefix + "`-- eps");
        }
        for (int i = 0; i < tree.children.size(); i++) {
            print(tree.children.get(i), output, childPrefix, i == tree.children.size() - 1);
        }
    }
}
