package cn.fish.cloud.classbuddy.spike.speech.io;

import java.util.ArrayList;
import java.util.List;

/**
 * 最小 quote-aware CSV 解析：
 *  - 支持双引号包裹字段；
 *  - 支持字段内逗号；
 *  - 支持双引号转义（"" -> "）；
 *  - 仅支持 \n / \r\n 行分隔（不支持引号内换行，manifest 场景不需要）。
 */
public final class CsvParser {

    private CsvParser() {
    }

    /** 解析一行 CSV，返回字段列表。 */
    public static List<String> parseLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        boolean fieldStarted = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else if (c == '"' && current.length() == 0) {
                inQuotes = true;
                fieldStarted = true;
            } else if (c == ',') {
                fields.add(current.toString());
                current.setLength(0);
                fieldStarted = false;
            } else {
                current.append(c);
                fieldStarted = true;
            }
        }
        fields.add(current.toString());

        // 整行为空且没有字段起始标记 -> 单个空字段（空行场景由调用方处理）
        if (fields.size() == 1 && fields.get(0).isEmpty() && !fieldStarted) {
            return List.of("");
        }
        return fields;
    }
}
