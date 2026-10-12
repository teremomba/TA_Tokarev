package pr4.grammar;

/** Неизменяемая продукция КСГ. */
public final class Rule {
    public final char left;
    public final String right;

    public Rule(char left, String right) {
        this.left = left;
        this.right = right;
    }
}
