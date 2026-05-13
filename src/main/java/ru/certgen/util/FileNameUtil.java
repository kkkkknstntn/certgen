package ru.certgen.util;

import ru.certgen.model.Participant;

import java.text.Normalizer;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Утилита для построения имён файлов по бизнес-маске:
 * {@code <ТипДокумента>_<Фамилия_Имя>_<ГГГГ-ММ-ДД>[_vN].расширение}
 */
public final class FileNameUtil {

    private static final Pattern UNSAFE_CHARS = Pattern.compile("[^а-яёА-ЯЁa-zA-Z0-9_\\-]");

    private FileNameUtil() {}

    /**
     * Строит имя файла по маске.
     *
     * @param docTypeName   отображаемое имя типа документа (например «Грамота»)
     * @param participant   участник
     * @param date          дата в формате ГГГГ-ММ-ДД
     * @param version       версия (1 = без суффикса, 2+ = _v2 и т.д.)
     * @param extension     расширение (pdf / png)
     */
    public static String buildFileName(String docTypeName, Participant participant,
                                       String date, int version, String extension) {
        String docPart  = sanitize(docTypeName.replace(" ", "_"));
        String namePart = sanitize(participant.getLastName() + "_" + participant.getFirstName());
        String versionSuffix = version > 1 ? "_v" + version : "";

        return docPart + "_" + namePart + "_" + date + versionSuffix + "." + extension;
    }

    /** Убирает символы, недопустимые в именах файлов */
    public static String sanitize(String input) {
        if (input == null) return "unknown";
        return UNSAFE_CHARS.matcher(input.trim()).replaceAll("");
    }
}