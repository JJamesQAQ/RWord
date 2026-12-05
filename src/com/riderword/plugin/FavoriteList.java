package com.riderword.plugin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Favorite rows keep an English word, its Chinese gloss, and a forget count.
 * A count of zero is stored as {@code english | chinese}. A larger count adds {@code | n}.
 * The trailing number counts only when the remainder still has its own separator, so
 * {@code apple | 3} is a gloss of {@code 3} and {@code apple | 苹果 | 3} is a count of 3.
 */
public final class FavoriteList {

    private static final Pattern TRAILING_COUNT = Pattern.compile("^(.*\\S)\\s*\\|\\s*(\\d+)\\s*$");

    private FavoriteList() {
    }

    public static final class Row {
        public final String word;
        public final String chinese;
        public final int count;

        public Row(String word, String chinese, int count) {
            this.word = word;
            this.chinese = chinese;
            this.count = count;
        }

        public String key() {
            return word.toLowerCase();
        }
    }

    public static List<Row> parse(String text) {
        Map<String, Row> kept = new LinkedHashMap<>();
        if (text == null) {
            return List.of();
        }
        for (String raw : text.split("\\R", -1)) {
            String line = raw.trim();
            if (line.isEmpty()) {
                continue;
            }
            int count = 0;
            String body = line;
            Matcher trailing = TRAILING_COUNT.matcher(line);
            if (trailing.matches() && splitAt(trailing.group(1)) >= 0) {
                body = trailing.group(1);
                count = parseCount(trailing.group(2));
                if (count < 0) {
                    body = line;
                    count = 0;
                }
            }
            int split = splitAt(body);
            if (split < 0) {
                continue;
            }
            String word = body.substring(0, split).trim();
            String chinese = body.substring(split + 1).trim();
            if (word.isEmpty() || chinese.isEmpty()) {
                continue;
            }
            kept.putIfAbsent(word.toLowerCase(), new Row(word, chinese, count));
        }
        return new ArrayList<>(kept.values());
    }

    public static String toggle(String text, Entry current) {
        if (current == null) {
            return text == null ? "" : text;
        }
        List<Row> rows = new ArrayList<>();
        boolean present = false;
        for (Row row : parse(text)) {
            if (row.key().equals(current.key())) {
                present = true;
            } else {
                rows.add(row);
            }
        }
        if (!present) {
            rows.add(new Row(current.word, current.chinese, 1));
        }
        return format(sorted(rows), true);
    }

    /** Adds one forget. A new word starts at 1. An existing row takes the current spelling and gloss. */
    public static String forget(String text, Entry current) {
        if (current == null) {
            return text == null ? "" : text;
        }
        List<Row> rows = new ArrayList<>();
        boolean present = false;
        for (Row row : parse(text)) {
            if (row.key().equals(current.key())) {
                rows.add(new Row(current.word, current.chinese, row.count + 1));
                present = true;
            } else {
                rows.add(row);
            }
        }
        if (!present) {
            rows.add(new Row(current.word, current.chinese, 1));
        }
        return format(sorted(rows), true);
    }

    public static boolean contains(String text, String key) {
        if (key == null) {
            return false;
        }
        for (Row row : parse(text)) {
            if (row.key().equals(key)) {
                return true;
            }
        }
        return false;
    }

    public static String display(String text, boolean showCounts) {
        return format(sorted(parse(text)), showCounts);
    }

    public static String copyText(String text) {
        return display(text, false);
    }

    private static List<Row> sorted(List<Row> rows) {
        List<Row> ordered = new ArrayList<>(rows);
        ordered.sort(Comparator.comparingInt((Row row) -> row.count).reversed());
        return ordered;
    }

    private static String format(List<Row> rows, boolean showCounts) {
        StringBuilder text = new StringBuilder();
        for (Row row : rows) {
            if (text.length() > 0) {
                text.append('\n');
            }
            text.append(row.word).append(" | ").append(row.chinese);
            if (showCounts && row.count > 0) {
                text.append(" | ").append(row.count);
            }
        }
        return text.toString();
    }

    private static int parseCount(String digits) {
        try {
            long value = Long.parseLong(digits);
            if (value > Integer.MAX_VALUE) {
                return -1;
            }
            return (int) value;
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    private static int splitAt(String line) {
        int tab = line.indexOf('\t');
        if (tab >= 0) {
            return tab;
        }
        return line.indexOf('|');
    }
}
