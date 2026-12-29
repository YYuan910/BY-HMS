package com.bycd.appointment.support;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * @author Yuan
 * @desc 8 位取号密码生成器。
 * 去掉 0/O/1/I 等易混字符，避免现场读错。
 * @date 2026/11/12 16:27
 */

@Component
public class PickupCodeGenerator {

    private static final char[] ALPHABET =
            "23456789ABCDEFGHJKLMNPQRSTUVWXYZ".toCharArray();

    private final SecureRandom random = new SecureRandom();

    public String next() {
        char[] code = new char[8];
        for (int i = 0; i < code.length; i++) {
            code[i] = ALPHABET[random.nextInt(ALPHABET.length)];
        }
        return new String(code);
    }
}
