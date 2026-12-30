package com.backend.innfrapulseapi.configuration;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;

import java.util.Locale;

@Configuration
public class MyLocaleResolverConfig implements LocaleResolver {
    @Override
    public Locale resolveLocale(HttpServletRequest request) {
        String language = "en";
        String acceptLanguage = request.getHeader("Accept-Language");
        if (StringUtils.isNotBlank(acceptLanguage)) {
            language = acceptLanguage.toLowerCase();
            if (language.equals("km")) {
                language = "kh";
            } else if (language.equals("zh")) {
                language = "cn";
            }
            Locale locale = Locale.forLanguageTag(language);
            if (!LanguageConfig.locales.contains(locale)) {
                language = "en";
            }
        }
        return Locale.forLanguageTag(language);
    }

    @Override
    public void setLocale(HttpServletRequest request, HttpServletResponse response, Locale locale) {
    }
}
