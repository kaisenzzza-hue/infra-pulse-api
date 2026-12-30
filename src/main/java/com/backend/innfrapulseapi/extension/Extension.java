package com.backend.innfrapulseapi.extension;

import org.apache.commons.lang3.StringUtils;

public class Extension {
    public static String strAccept(String str, int length) {
        String newStr = null;
        if (StringUtils.isNotBlank(str)) {
            if (str.length() > length) {
                newStr = str.substring(0, length);
            } else {
                newStr = str;
            }
        }
        return StringUtils.isNotBlank(newStr) ? newStr.trim() : null;
    }
}
