package pr4.parsing;

import java.util.List;

/** Дерево принятой цепочки (или null) и диагностические строки алгоритма. */
public interface ParseResult {
    ParseTree tree();
    List<String> trace();

    default boolean accepted() {
        return tree() != null;
    }
}
