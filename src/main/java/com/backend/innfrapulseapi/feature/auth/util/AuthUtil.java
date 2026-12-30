package com.backend.innfrapulseapi.feature.auth.util;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.RequestBodyEncryption;
import com.backend.innfrapulseapi.feature.auth.model.ChangePasswordDto;
import com.backend.innfrapulseapi.feature.auth.model.LoginDto;
import com.backend.innfrapulseapi.feature.auth.model.UnlockScreenDto;
import com.backend.innfrapulseapi.feature.userAuth.model.UserAuth;
import com.backend.innfrapulseapi.feature.userAuth.repository.UserAuthRepository;
import com.backend.innfrapulseapi.util.AppUtil;
import com.backend.innfrapulseapi.util.JsonUtil;
import com.backend.innfrapulseapi.util.MsgLocaleUtil;
import com.backend.innfrapulseapi.util.PasswordUtil;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;

/**
 * Ported from monolith app/auth/util/AuthUtil.java (bean "auUtil").
 *
 * Adaptations:
 *  - org.json.JSONObject -> the identity-service JsonUtil (Jackson based)
 *  - org.apache.logging.log4j.util.Strings -> org.apache.commons.lang3.StringUtils
 *  - BCrypt.checkpw(...) -> the identity-service PasswordUtil.matches(...) (BCrypt)
 *  - the monolith "active user" repository query (findByUserAuthIdActive) is not part of the
 *    identity-service UserAuthRepository contract, so the status / expiry check is done on the
 *    entity returned by findUserAuthByUserAuthId.
 */
@Component("auUtil")
public class AuthUtil {

    private PasswordUtil passwordUtil;
    private MsgLocaleUtil msgLocaleUtil;
    private UserAuthRepository userAuthRepository;
    private AppUtil appUtil;
    private JsonUtil jsonUtil;

    @Autowired
    public void setPasswordUtil(PasswordUtil passwordUtil) {
        this.passwordUtil = passwordUtil;
    }

    @Autowired
    public void setMsgLocaleUtil(MsgLocaleUtil msgLocaleUtil) {
        this.msgLocaleUtil = msgLocaleUtil;
    }

    @Autowired
    public void setUserAuthRepository(UserAuthRepository userAuthRepository) {
        this.userAuthRepository = userAuthRepository;
    }

    @Autowired
    public void setAppUtil(AppUtil appUtil) {
        this.appUtil = appUtil;
    }

    @Autowired
    public void setJsonUtil(JsonUtil jsonUtil) {
        this.jsonUtil = jsonUtil;
    }

    public void unlockScreenValidation(Headers headers, UnlockScreenDto unlockScreenDto) {

        boolean errStatus = false;
        HttpStatusCode errCode = null;
        String errMessage = "";

        UserAuth userAuth = userAuthRepository.findUserAuthByUserAuthId(headers.getOperatedBy().getUserAuthId());

        String userPassword = userAuth != null && userAuth.getPassword() != null ? userAuth.getPassword() : null;
        Integer enableStatus = userAuth != null ? userAuth.getEnableStatus() : null;
        Integer deletedStatus = userAuth != null ? userAuth.getDeletedStatus() : null;

        if (!(enableStatus != null && enableStatus == 1
                && (deletedStatus == null || deletedStatus == 0)
                && StringUtils.isNotBlank(userPassword)
                && StringUtils.isNotBlank(unlockScreenDto.password())
                && passwordUtil.matches(unlockScreenDto.password(), userPassword))) {

            errStatus = true;
            errCode = HttpStatus.BAD_REQUEST;
            errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "PASSWORD_INVALID");
        }

        if (errStatus) {

            throw new ResponseStatusException(errCode, errMessage);

        }

    }

    public void changePasswordValidation(Headers headers, ChangePasswordDto changePasswordDto) {

        boolean errStatus = false;
        HttpStatusCode errCode = null;
        String errMessage = "";

        UserAuth userAuth = userAuthRepository.findUserAuthByUserAuthId(headers.getOperatedBy().getUserAuthId());

        String password = userAuth != null && userAuth.getPassword() != null ? userAuth.getPassword() : null;
        Integer enableStatus = userAuth != null ? userAuth.getEnableStatus() : null;
        Integer deletedStatus = userAuth != null ? userAuth.getDeletedStatus() : null;

        // 1. Check new password valid password format (6, a-z, A-Z, number, special character )
        if (!passwordUtil.isValidPassword(changePasswordDto.newPassword())) {

            errStatus = true;
            errCode = HttpStatus.BAD_REQUEST;
            errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "PASSWORD_POLICY");
        }

        // 2. Check new password and current password and new password must be different
        if (!errStatus
                && StringUtils.isNotBlank(changePasswordDto.currentPassword())
                && StringUtils.isNotBlank(changePasswordDto.newPassword())
                && changePasswordDto.newPassword().trim().equals(changePasswordDto.currentPassword().trim())) {

            errStatus = true;
            errCode = HttpStatus.BAD_REQUEST;
            errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "PASSWORD_MUST_BE_DEFERENCE");
        }

        if (!errStatus && !(enableStatus != null && enableStatus == 1
                && (deletedStatus == null || deletedStatus == 0)
                && StringUtils.isNotBlank(password)
                && StringUtils.isNotBlank(changePasswordDto.currentPassword())
                && passwordUtil.matches(changePasswordDto.currentPassword(), password))) {

            errStatus = true;
            errCode = HttpStatus.BAD_REQUEST;
            errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "PASSWORD_INVALID");
        }

        if (errStatus) {
            throw new ResponseStatusException(errCode, errMessage);
        }
    }

    public void loginValidation(Headers headers, LoginDto loginDto) {

        boolean errStatus = false;
        HttpStatusCode errCode = null;
        String errMessage = "";

        if (StringUtils.isBlank(loginDto.username())) {

            errStatus = true;
            errCode = HttpStatus.BAD_REQUEST;
            errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "USERNAME_REQUIRED");
        }
        if (!errStatus && StringUtils.isBlank(loginDto.password())) {

            errStatus = true;
            errCode = HttpStatus.BAD_REQUEST;
            errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "PASSWORD_REQUIRED");
        }

        if (errStatus) {
            throw new ResponseStatusException(errCode, errMessage);
        }
    }

    public LoginDto decryptLoginData(Headers headers, RequestBodyEncryption bodyEncryption) {

        String dataEncryption = bodyEncryption.data();

        Map<String, Object> jsonObj = jsonUtil.toMap(appUtil.aesDecrypt(dataEncryption));

        if (jsonObj == null) {
            jsonObj = Map.of();
        }

        return LoginDto.builder()
                .username(stringValue(jsonObj.get("username")))
                .password(stringValue(jsonObj.get("password")))
                .sysCode(stringValue(jsonObj.get("sysCode")))
                .roleCode(stringValue(jsonObj.get("roleCode")))
                .onlyExtend(booleanValue(jsonObj.get("onlyExtend")))
                .latitude(doubleValue(jsonObj.get("latitude")))
                .longitude(doubleValue(jsonObj.get("longitude")))
                .build();

    }

    /**
     * Checks that the account of the authenticated user is active and that the password is not
     * expired. The monolith performed the same check inside the /v1/auth/authenticated endpoint
     * (findUserAuthActive), the login flow of the identity-service performs it upfront.
     */
    public void checkAccountActive(Headers headers, UserAuth userAuth) {

        if (userAuth == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, msgLocaleUtil.setMessage(headers.getRequest(), "UNAUTHORIZED"));
        }

        Integer enableStatus = userAuth.getEnableStatus();
        Integer deletedStatus = userAuth.getDeletedStatus();
        LocalDateTime activeAt = userAuth.getActiveAt();
        LocalDateTime expireAt = userAuth.getExpireAt();

        LocalDateTime now = LocalDateTime.now();

        boolean notActive = (enableStatus == null || enableStatus != 1)
                || (deletedStatus != null && deletedStatus != 0)
                || (activeAt != null && activeAt.isAfter(now))
                || (expireAt != null && expireAt.isBefore(now));

        if (notActive) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, msgLocaleUtil.setMessage(headers.getRequest(), "ACCOUNT_IS_DISABLED"));
        }
    }

    private String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private Boolean booleanValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Boolean booleanValue) {
            return booleanValue;
        }
        return Boolean.parseBoolean(String.valueOf(value));
    }

    private Double doubleValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        try {
            return Double.valueOf(String.valueOf(value));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
