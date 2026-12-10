package cn.fish.cloud.classbuddy.spike.speech.provider;

import cn.fish.cloud.classbuddy.spike.speech.model.EvalResult;
import cn.fish.cloud.classbuddy.spike.speech.model.IssueType;
import cn.fish.cloud.classbuddy.spike.speech.model.PhoneResult;
import cn.fish.cloud.classbuddy.spike.speech.model.WordResult;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 讯飞 ISE 返回的 XML -> 统一 EvalResult。
 *
 * <p>分数与错误字段是 XML 属性；read_sentence 可能出现两层（含 rec_paper），
 * 因此按标签名 + total_score 非空定位评分节点，不按固定层级取。</p>
 */
public final class XfyunXmlParser {

    private XfyunXmlParser() {
    }

    public static EvalResult parse(String provider, String clipId, String xml, long elapsedMs) {
        Document document;
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            document = factory.newDocumentBuilder()
                    .parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            return EvalResult.failure(provider, clipId, "ISE_XML_PARSE_ERROR",
                    "无法解析讯飞 XML: " + e.getMessage(), elapsedMs);
        }

        Element task = findTask(document);
        if (task == null) {
            return EvalResult.failure(provider, clipId, "ISE_EMPTY_RESULT",
                    "讯飞 XML 中没有找到评分节点", elapsedMs);
        }

        String exceptInfo = task.getAttribute("except_info");
        boolean rejected = Boolean.parseBoolean(task.getAttribute("is_rejected"));
        boolean hasException = !exceptInfo.isBlank() && !"0".equals(exceptInfo.trim());
        if (rejected || hasException) {
            return new EvalResult(provider, clipId, false, "ISE_REJECTED",
                    "讯飞判定录音无效: is_rejected=" + rejected + ", except_info=" + exceptInfo,
                    elapsedMs, true, null, null, null, null, List.of(), xml);
        }

        Double total = attrDouble(task, "total_score");
        Double fluency = attrDouble(task, "fluency_score");
        Double accuracy = attrDouble(task, "accuracy_score");
        Double integrity = attrDouble(task, "integrity_score");

        List<WordResult> words = new ArrayList<>();
        NodeList wordNodes = task.getElementsByTagName("word");
        for (int i = 0; i < wordNodes.getLength(); i++) {
            Element word = (Element) wordNodes.item(i);
            String text = firstNonBlank(
                    word.getAttribute("content"),
                    word.getAttribute("word"),
                    word.getAttribute("text"));
            if (text.isBlank()) {
                continue;
            }
            String dp = word.getAttribute("dp_message");
            words.add(new WordResult(
                    text,
                    text,
                    attrDouble(word, "total_score"),
                    dp,
                    mapDp(dp),
                    null,
                    null,
                    mapPhones(word)));
        }
        if (words.isEmpty()) {
            return EvalResult.failure(provider, clipId, "ISE_EMPTY_WORDS",
                    "讯飞结果没有单词节点", elapsedMs);
        }

        return new EvalResult(provider, clipId, true, null, null, elapsedMs, false,
                total, accuracy, fluency, integrity, words, xml);
    }

    private static Element findTask(Document document) {
        Element fallback = null;
        for (String tag : List.of("read_word", "read_sentence", "read_chapter")) {
            NodeList nodes = document.getElementsByTagName(tag);
            for (int i = 0; i < nodes.getLength(); i++) {
                Element element = (Element) nodes.item(i);
                if (element.getAttribute("total_score").isBlank()) {
                    continue;
                }
                if (fallback == null) {
                    fallback = element;
                }
                if (element.getElementsByTagName("word").getLength() > 0) {
                    return element;
                }
            }
        }
        return fallback;
    }

    private static List<PhoneResult> mapPhones(Element word) {
        NodeList phoneNodes = word.getElementsByTagName("phone");
        if (phoneNodes.getLength() == 0) {
            return List.of();
        }
        List<PhoneResult> phones = new ArrayList<>(phoneNodes.getLength());
        for (int i = 0; i < phoneNodes.getLength(); i++) {
            Element phone = (Element) phoneNodes.item(i);
            String text = firstNonBlank(
                    phone.getAttribute("content"),
                    phone.getAttribute("phone"),
                    phone.getAttribute("text"));
            String dp = phone.getAttribute("dp_message");
            IssueType issue = mapDp(dp);
            String perr = phone.getAttribute("perr_msg");
            if (issue == IssueType.NONE && !perr.isBlank() && !"0".equals(perr.trim())) {
                issue = IssueType.PRONUNCIATION;
            }
            phones.add(new PhoneResult(text, text, attrDouble(phone, "total_score"), issue));
        }
        return phones;
    }

    /** 讯飞 dp_message: 16 漏读、32 增读、64 回读、128 替换。 */
    static IssueType mapDp(String dp) {
        if (dp == null || dp.isBlank()) {
            return IssueType.NONE;
        }
        return switch (dp.trim()) {
            case "16" -> IssueType.MISSING;
            case "32" -> IssueType.EXTRA;
            case "64" -> IssueType.UNKNOWN;
            case "128" -> IssueType.MISREAD;
            default -> IssueType.NONE;
        };
    }

    private static Double attrDouble(Element element, String name) {
        String value = element.getAttribute(name);
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return "";
    }
}
