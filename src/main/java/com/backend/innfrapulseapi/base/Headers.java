package com.backend.innfrapulseapi.base;

import com.backend.innfrapulseapi.feature.userAuth.model.UserAuth;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.servlet.http.HttpServletRequest;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Setter
@Getter
@JsonIgnoreProperties(ignoreUnknown = true)
public class Headers {
    private HttpServletRequest request;
    private String accessToken;
    private String language;
    private String timezone;
    private String deviceToken;
    private String notificationPlatform;
    private String devicePlatform;
    private String deviceName;
    private String deviceOS;
    private String deviceVersion;
    private String appVersion;
    private Long buildNumber;

    private UserAuth operatedBy;
    private LocalDateTime operatedAt;

    private Long requestTime;
    private String clientIp;

    private List<String> requestFields;
    private String signature;
    private String clientRequestId;
}
