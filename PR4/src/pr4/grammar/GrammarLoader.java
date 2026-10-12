package pr4.grammar;

/** Источник грамматики, независимый от алгоритма распознавания. */
public interface GrammarLoader {
    Grammar load(String path) throws Exception;
}
