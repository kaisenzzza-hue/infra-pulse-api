package com.backend.innfrapulseapi.util;

import com.backend.innfrapulseapi.configuration.MyLocaleResolverConfig;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.context.NoSuchMessageException;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
@RequiredArgsConstructor
public class MsgLocaleUtil {

    private final MessageSource messageSource;
    private final MyLocaleResolverConfig myLocaleResolverUtil;

    public String setMessage(HttpServletRequest request, String message) {
        Locale locale = myLocaleResolverUtil.resolveLocale(request);
        try {
            return messageSource.getMessage(message, null, locale);
        } catch (NoSuchMessageException e) {
            return message;
        }
    }
}
