package com.bycd.user.support;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * @author Yuan
 * @desc   校验身份证工具类
 * @date 2026/11/11 15:28
 */
public final class IdCardUtils {
    private static final int[] WEIGHTS = {7,9,10,5,8,4,2,1,6,3,7,9,10,5,8,4,2};
    private static final char[] CHECK = "10X98765432".toCharArray();

    private IdCardUtils() {}

    public static boolean isValid(String id) {
        if (id == null || !id.matches("\\d{17}[\\dXx]")) return false;
        int sum = 0;
        for (int i = 0; i < 17; i++) sum += (id.charAt(i) - '0') * WEIGHTS[i];
        return CHECK[sum % 11] == Character.toUpperCase(id.charAt(17));
    }

    public static String mask(String id) {
        return id.substring(0, 6) + "********" + id.substring(14);
    }

    public static LocalDate birthDate(String id) {
        return LocalDate.parse(id.substring(6, 14), DateTimeFormatter.BASIC_ISO_DATE);
    }

    public static int gender(String id) {
        return (id.charAt(16) - '0') % 2 == 1 ? 1 : 2;
    }
}