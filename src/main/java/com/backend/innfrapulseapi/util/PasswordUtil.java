package com.backend.innfrapulseapi.util;

import org.apache.commons.lang3.StringUtils;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class PasswordUtil {

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public String encode(CharSequence rawPassword) {
        if (rawPassword == null) return null;
        return passwordEncoder.encode(rawPassword);
    }

    public boolean matches(CharSequence rawPassword, String encodedPassword) {
        if (rawPassword == null || encodedPassword == null) return false;
        return passwordEncoder.matches(rawPassword, encodedPassword);
    }

    public boolean isValidPassword(String password) {
        String regexNumber = "(?=.*[0-9])";
        String regexLowerCharacter = "(?=.*[a-z])";
        String regexUpperCharacter = "(?=.*[A-Z])";
        String regexSpecialCharacter = "(?=.*[@#$%^&+=!_\\-])";
        String regexLength = "(?=\\S+$).{6,64}$";

        Pattern p = Pattern.compile("^" + regexNumber + regexLowerCharacter + regexUpperCharacter + regexSpecialCharacter + regexLength);
        if (StringUtils.isNotBlank(password)) {
            Matcher m = p.matcher(password);
            return m.matches();
        }
        return false;
    }

    public boolean isValidLength(String password) {
        if (StringUtils.isBlank(password)) return false;
        return password.length() >= 6 && password.length() <= 64;
    }
}
