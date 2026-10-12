package pr4.parsing;

import pr4.grammar.Grammar;

/**
 * Контракт анализатора. Допустимый класс грамматик определяется реализацией.
 * Неподдерживаемая грамматика вызывает IllegalArgumentException;
 * цепочка, не принадлежащая языку, даёт результат accepted() == false.
 * Реализации не читают файлы и не обращаются к консоли.
 */
public interface Parser {
    void validateGrammar(Grammar grammar);
    ParseResult parse(Grammar grammar, String input);
}
