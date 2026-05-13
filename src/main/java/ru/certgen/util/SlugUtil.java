package ru.certgen.util;

import ru.certgen.model.Participant;

import java.text.Normalizer;
import java.util.Map;
import java.util.regex.Pattern;
class SlugUtil {

    private static final Map<Character, String> TRANSLIT_MAP = Map.ofEntries(
            Map.entry('а', "a"),  Map.entry('б', "b"),  Map.entry('в', "v"),
            Map.entry('г', "g"),  Map.entry('д', "d"),  Map.entry('е', "e"),
            Map.entry('ё', "yo"), Map.entry('ж', "zh"), Map.entry('з', "z"),
            Map.entry('и', "i"),  Map.entry('й', "j"),  Map.entry('к', "k"),
            Map.entry('л', "l"),  Map.entry('м', "m"),  Map.entry('н', "n"),
            Map.entry('о', "o"),  Map.entry('п', "p"),  Map.entry('р', "r"),
            Map.entry('с', "s"),  Map.entry('т', "t"),  Map.entry('у', "u"),
            Map.entry('ф', "f"),  Map.entry('х', "kh"), Map.entry('ц', "ts"),
            Map.entry('ч', "ch"), Map.entry('ш', "sh"), Map.entry('щ', "sch"),
            Map.entry('ъ', ""),   Map.entry('ы', "y"),  Map.entry('ь', ""),
            Map.entry('э', "e"),  Map.entry('ю', "yu"), Map.entry('я', "ya")
    );

    private static final Pattern NON_WORD = Pattern.compile("[^a-zA-Z0-9_]");

    public static String toSlug(String input) {
        if (input == null || input.isBlank()) return "untitled";
        StringBuilder sb = new StringBuilder();
        for (char c : input.toLowerCase().toCharArray()) {
            String translit = TRANSLIT_MAP.get(c);
            if (translit != null) sb.append(translit);
            else if (Character.isLetterOrDigit(c)) sb.append(c);
            else sb.append('_');
        }
        // Убрать повторные подчёркивания и обрезать
        return NON_WORD.matcher(sb.toString()).replaceAll("_")
                .replaceAll("_+", "_")
                .replaceAll("^_|_$", "");
    }
}