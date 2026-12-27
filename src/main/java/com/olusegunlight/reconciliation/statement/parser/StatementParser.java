package com.olusegunlight.reconciliation.statement.parser;

import java.util.List;

public interface StatementParser {

    boolean supports(byte[] content);

    List<ParsedLine> parse(byte[] content);

    static boolean looksLikeXml(byte[] content) {
        int i = startsWithByteOrderMark(content) ? 3 : 0;
        while (i < content.length && Character.isWhitespace(content[i])) {
            i++;
        }
        return i < content.length && content[i] == '<';
    }

    private static boolean startsWithByteOrderMark(byte[] content) {
        return content.length >= 3
                && content[0] == (byte) 0xEF
                && content[1] == (byte) 0xBB
                && content[2] == (byte) 0xBF;
    }
}
