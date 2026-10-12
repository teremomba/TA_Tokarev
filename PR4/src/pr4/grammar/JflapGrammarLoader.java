package pr4.grammar;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/** Чтение XML-модели JFLAP; не выполняет синтаксический анализ входной цепочки. */
public final class JflapGrammarLoader implements GrammarLoader {
    @Override
    public Grammar load(String path) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        Document document = factory.newDocumentBuilder().parse(Paths.get(path).toFile());
        Element root = document.getDocumentElement();
        NodeList types = root.getElementsByTagName("type");
        if (!"structure".equals(root.getTagName()) || types.getLength() != 1
                || !"grammar".equals(types.item(0).getTextContent().trim())) {
            throw new IllegalArgumentException("Expected a JFLAP grammar (.jff).");
        }
        List<Rule> rules = new ArrayList<Rule>();
        NodeList productions = root.getElementsByTagName("production");
        for (int i = 0; i < productions.getLength(); i++) {
            Element production = (Element) productions.item(i);
            NodeList leftNodes = production.getElementsByTagName("left");
            NodeList rightNodes = production.getElementsByTagName("right");
            if (leftNodes.getLength() != 1 || rightNodes.getLength() != 1) {
                throw new IllegalArgumentException("Invalid production element.");
            }
            String left = leftNodes.item(0).getTextContent();
            String right = rightNodes.item(0).getTextContent();
            if (left.length() != 1 || !Grammar.isUpperVariable(left.charAt(0))) {
                throw new IllegalArgumentException(
                        "Left sides must be single uppercase letters A-Z.");
            }
            rules.add(new Rule(left.charAt(0), right));
        }
        return new Grammar(rules);
    }
}
