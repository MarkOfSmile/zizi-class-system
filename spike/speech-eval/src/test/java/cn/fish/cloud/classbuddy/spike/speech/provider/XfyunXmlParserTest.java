package cn.fish.cloud.classbuddy.spike.speech.provider;

import cn.fish.cloud.classbuddy.spike.speech.model.EvalResult;
import cn.fish.cloud.classbuddy.spike.speech.model.IssueType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XfyunXmlParserTest {

    private static final String XML = """
            <xml_result>
              <read_sentence lan="en">
                <rec_paper>
                  <read_sentence total_score="85.5" fluency_score="88.0" accuracy_score="84.0"
                                 integrity_score="100" is_rejected="false" except_info="0">
                    <sentence total_score="85.5">
                      <word id="1" content="Good" total_score="90.0" dp_message="0">
                        <syll content="Good" total_score="90.0" dp_message="0">
                          <phone content="g" total_score="92.0" dp_message="0" perr_msg=""/>
                        </syll>
                      </word>
                      <word id="2" content="morning" total_score="40.0" dp_message="128">
                        <syll content="morning" total_score="40.0" dp_message="128">
                          <phone content="m" total_score="30.0" dp_message="0" perr_msg="1"/>
                        </syll>
                      </word>
                    </sentence>
                  </read_sentence>
                </rec_paper>
              </read_sentence>
            </xml_result>
            """;

    @Test
    void parsesScoresWordsAndDpMessage() {
        EvalResult result = XfyunXmlParser.parse("xfyun", "c1", XML, 12);

        assertTrue(result.success());
        assertFalse(result.rejected());
        assertEquals(85.5, result.totalScore(), 1e-9);
        assertEquals(84.0, result.accuracyScore(), 1e-9);
        assertEquals(88.0, result.fluencyScore(), 1e-9);
        assertEquals(100.0, result.integrityScore(), 1e-9);
        assertEquals(2, result.words().size());

        assertEquals("Good", result.words().get(0).word());
        assertEquals(90.0, result.words().get(0).score(), 1e-9);
        assertEquals(IssueType.NONE, result.words().get(0).issueType());
        assertEquals(1, result.words().get(0).phones().size());
        assertEquals(92.0, result.words().get(0).phones().get(0).score(), 1e-9);

        assertEquals("morning", result.words().get(1).word());
        assertEquals(IssueType.MISREAD, result.words().get(1).issueType());
        assertEquals(IssueType.PRONUNCIATION, result.words().get(1).phones().get(0).issueType());
    }

    @Test
    void rejectedIsFailure() {
        String rejected = XML.replace("is_rejected=\"false\"", "is_rejected=\"true\"");
        EvalResult result = XfyunXmlParser.parse("xfyun", "c1", rejected, 1);
        assertFalse(result.success());
        assertTrue(result.rejected());
        assertEquals("ISE_REJECTED", result.errorCode());
    }

    @Test
    void exceptInfoIsFailure() {
        String except = XML.replace("except_info=\"0\"", "except_info=\"28673\"");
        EvalResult result = XfyunXmlParser.parse("xfyun", "c1", except, 1);
        assertFalse(result.success());
        assertTrue(result.rejected());
    }

    @Test
    void dpMessageMapping() {
        assertEquals(IssueType.NONE, XfyunXmlParser.mapDp("0"));
        assertEquals(IssueType.MISSING, XfyunXmlParser.mapDp("16"));
        assertEquals(IssueType.EXTRA, XfyunXmlParser.mapDp("32"));
        assertEquals(IssueType.UNKNOWN, XfyunXmlParser.mapDp("64"));
        assertEquals(IssueType.MISREAD, XfyunXmlParser.mapDp("128"));
    }

    @Test
    void garbageXmlIsFailure() {
        EvalResult result = XfyunXmlParser.parse("xfyun", "c1", "<not-xml", 1);
        assertFalse(result.success());
        assertEquals("ISE_XML_PARSE_ERROR", result.errorCode());
    }
}
