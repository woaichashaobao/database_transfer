package com.wwc.dbtransfer.parser;

import com.wwc.dbtransfer.model.SqlSegment;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.File;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * MyBatis mapper.xml 解析与回写。
 * @author wangwenchang
 */
public final class MapperXmlParser {

    private static final List<String> SQL_TAGS = Arrays.asList("select", "insert", "update", "delete", "sql");

    private MapperXmlParser() {
    }

    public static List<SqlSegment> parse(File xml) throws Exception {
        Document doc = parseDoc(xml);
        List<SqlSegment> segs = new ArrayList<>();
        NodeList nodes = doc.getDocumentElement().getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            Node n = nodes.item(i);
            if (n.getNodeType() == Node.ELEMENT_NODE && SQL_TAGS.contains(n.getNodeName())) {
                Element el = (Element) n;
                String id = el.getAttribute("id");
                segs.add(new SqlSegment(id, el.getNodeName(), collectText(el)));
            }
        }
        return segs;
    }

    /**
     * 收集元素下所有文本（含动态标签内嵌文本，按原顺序拼接）。
     */
    private static String collectText(Element el) {
        StringBuilder sb = new StringBuilder();
        collectTextRec(el, sb);
        return sb.toString().trim();
    }

    private static void collectTextRec(Node node, StringBuilder sb) {
        NodeList children = node.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node c = children.item(i);
            if (c.getNodeType() == Node.TEXT_NODE) {
                sb.append(c.getTextContent());
            } else if (c.getNodeType() == Node.ELEMENT_NODE) {
                sb.append("\n<").append(c.getNodeName()).append(">");
                collectTextRec(c, sb);
                sb.append("</").append(c.getNodeName()).append(">\n");
            }
        }
    }

    public static String rewrite(File xml, List<SqlSegment> converted) throws Exception {
        Document doc = parseDoc(xml);
        Element mapper = doc.getDocumentElement();
        for (SqlSegment segment : converted) {
            Element target = findSqlElement(mapper, segment);
            if (target != null) {
                while (target.hasChildNodes()) {
                    target.removeChild(target.getFirstChild());
                }
                String sql = segment.getConvertedSql() == null ? segment.getOriginalSql() : segment.getConvertedSql();
                target.appendChild(doc.createTextNode(sql));
            }
        }
        return toXmlString(doc);
    }

    private static Element findSqlElement(Element mapper, SqlSegment segment) {
        NodeList nodes = mapper.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            Node n = nodes.item(i);
            if (n.getNodeType() == Node.ELEMENT_NODE
                    && segment.getTag().equals(n.getNodeName())
                    && segment.getId().equals(((Element) n).getAttribute("id"))) {
                return (Element) n;
            }
        }
        return null;
    }

    private static Document parseDoc(File xml) throws Exception {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setNamespaceAware(false);
        f.setFeature("http://xml.org/sax/features/external-general-entities", false);
        f.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        f.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        f.setExpandEntityReferences(false);
        DocumentBuilder b = f.newDocumentBuilder();
        return b.parse(xml);
    }

    private static String toXmlString(Document doc) throws Exception {
        TransformerFactory tf = TransformerFactory.newInstance();
        Transformer t = tf.newTransformer();
        t.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        t.setOutputProperty(OutputKeys.INDENT, "yes");
        StringWriter sw = new StringWriter();
        t.transform(new DOMSource(doc), new StreamResult(sw));
        return sw.toString();
    }
}
