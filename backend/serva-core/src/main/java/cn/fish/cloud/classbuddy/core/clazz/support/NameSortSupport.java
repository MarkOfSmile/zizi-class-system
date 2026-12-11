package cn.fish.cloud.classbuddy.core.clazz.support;

import net.sourceforge.pinyin4j.PinyinHelper;
import net.sourceforge.pinyin4j.format.HanyuPinyinCaseType;
import net.sourceforge.pinyin4j.format.HanyuPinyinOutputFormat;
import net.sourceforge.pinyin4j.format.HanyuPinyinToneType;
import net.sourceforge.pinyin4j.format.HanyuPinyinVCharType;

import java.util.Locale;

/**
 * 姓名排序键生成：中文转拼音、英文转小写、去空格与标点。
 *
 * <p>多音字取 pinyin4j 返回的第一个读音；无法转换的字符按小写原样保留。
 * 排序键最多 64 字符，用于班级名单与周汇总按姓名拼音/字母稳定排序。</p>
 */
public final class NameSortSupport {

    /** 排序键最大长度 */
    private static final int MAX_LENGTH = 64;

    private static final HanyuPinyinOutputFormat FORMAT = new HanyuPinyinOutputFormat();

    static {
        FORMAT.setCaseType(HanyuPinyinCaseType.LOWERCASE);
        FORMAT.setToneType(HanyuPinyinToneType.WITHOUT_TONE);
        FORMAT.setVCharType(HanyuPinyinVCharType.WITH_V);
    }

    private NameSortSupport() {
    }

    /**
     * 生成姓名排序键。
     *
     * @param name 显示姓名
     * @return 排序键；空姓名返回空串
     */
    public static String sortKey(String name) {
        String text = name == null ? "" : name.trim();
        if (text.isEmpty()) {
            return "";
        }
        StringBuilder builder = new StringBuilder(text.length() * 4);
        for (int i = 0; i < text.length() && builder.length() < MAX_LENGTH; i++) {
            char ch = text.charAt(i);
            if (Character.isWhitespace(ch)) {
                continue;
            }
            append(builder, ch);
        }
        if (builder.length() > MAX_LENGTH) {
            return builder.substring(0, MAX_LENGTH);
        }
        return builder.toString();
    }

    private static void append(StringBuilder builder, char ch) {
        try {
            String[] pinyin = PinyinHelper.toHanyuPinyinStringArray(ch, FORMAT);
            if (pinyin != null && pinyin.length > 0 && pinyin[0] != null && !pinyin[0].isBlank()) {
                builder.append(pinyin[0].toLowerCase(Locale.ROOT));
                return;
            }
        }
        catch (Exception ignored) {
            // 拼音转换失败时退回原字符，避免影响建班/改名
        }
        if (Character.isLetterOrDigit(ch)) {
            builder.append(Character.toLowerCase(ch));
        }
    }
}
