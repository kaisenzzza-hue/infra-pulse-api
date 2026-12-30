package com.backend.innfrapulseapi.feature.userAuth.util;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.extension.Extension;
import com.backend.innfrapulseapi.feature.appSystemAuthority.repository.AppSystemAuthorityRepository;
import com.backend.innfrapulseapi.feature.systemRole.repository.SystemRoleRepository;
import com.backend.innfrapulseapi.feature.userAuth.model.*;
import com.backend.innfrapulseapi.feature.userAuth.repository.UserAuthRepository;
import com.backend.innfrapulseapi.feature.userAuthSystemRole.model.UserAuthSystemRole;
import com.backend.innfrapulseapi.feature.userAuthSystemRole.model.UserAuthSystemRoleSaveDto;
import com.backend.innfrapulseapi.feature.userAuthSystemRole.repository.UserAuthSystemRoleRepository;
import com.backend.innfrapulseapi.feature.userAuthSystemRoleAuthorityExtend.model.UserAuthSystemRoleAuthorityExtend;
import com.backend.innfrapulseapi.feature.userAuthSystemRoleAuthorityExtend.model.UserAuthSystemRoleAuthorityExtendSaveDto;
import com.backend.innfrapulseapi.feature.userAuthSystemRoleAuthorityExtend.repository.UserAuthSystemRoleAuthorityExtendRepository;
import com.backend.innfrapulseapi.util.*;
import lombok.experimental.ExtensionMethod;
import org.apache.commons.lang3.StringUtils;
import org.apache.ibatis.jdbc.SQL;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Ported from monolith app/userAuth/util/UserAuthUtil.java.
 *
 * Adaptations:
 *  - org.apache.logging.log4j.util.Strings -> org.apache.commons.lang3.StringUtils
 *  - the monolith hashed the password with a Spring PasswordEncoder and kept a second
 *    "secretPassword" column; the identity-service uses util/PasswordUtil (BCrypt) for both
 *  - the monolith used app/userPosition/util/UserPositionUtil which does not exist
 *    in the identity-service; the small selection helper is implemented privately here
 *  - the monolith used sqlUtil.findRecordExistString which does not exist in the identity-service
 *    SqlUtil; the equivalent check is implemented privately here
 */
@Component
@ExtensionMethod(Extension.class)
public class UserAuthUtil {

    private MsgLocaleUtil msgLocaleUtil;
    private PasswordUtil passwordUtil;
    private AppUtil appUtil;
    private JdbcTemplate jdbcTemplate;
    private UserAuthMapStruct userAuthMapStruct;
    private UserAuthRepository userAuthRepository;
    private SystemRoleRepository systemRoleRepository;
    private AppSystemAuthorityRepository appSystemAuthorityRepository;
    private UserAuthSystemRoleRepository userAuthSystemRoleRepository;
    private UserAuthSystemRoleAuthorityExtendRepository userAuthSystemRoleAuthorityExtendRepository;
    private AuthorityUtil authorityUtil;

    @Autowired
    public void setPasswordUtil(PasswordUtil passwordUtil) {
        this.passwordUtil = passwordUtil;
    }

    @Autowired
    public void setMsgLocaleUtil(MsgLocaleUtil msgLocaleUtil) {
        this.msgLocaleUtil = msgLocaleUtil;
    }

    @Autowired
    public void setJdbcTemplate(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Autowired
    public void setAppUtil(AppUtil appUtil) {
        this.appUtil = appUtil;
    }

    @Autowired
    public void setUserAuthMapStruct(UserAuthMapStruct userAuthMapStruct) {
        this.userAuthMapStruct = userAuthMapStruct;
    }

    @Autowired
    public void setUserAuthRepository(UserAuthRepository userAuthRepository) {
        this.userAuthRepository = userAuthRepository;
    }

    @Autowired
    public void setUserAuthSystemRoleRepository(UserAuthSystemRoleRepository userAuthSystemRoleRepository) {
        this.userAuthSystemRoleRepository = userAuthSystemRoleRepository;
    }

    @Autowired
    public void setSystemRoleRepository(SystemRoleRepository systemRoleRepository) {
        this.systemRoleRepository = systemRoleRepository;
    }

    @Autowired
    public void setAppSystemAuthorityRepository(AppSystemAuthorityRepository appSystemAuthorityRepository) {
        this.appSystemAuthorityRepository = appSystemAuthorityRepository;
    }

    @Autowired
    public void setUserAuthSystemRoleAuthorityExtendRepository(UserAuthSystemRoleAuthorityExtendRepository userAuthSystemRoleAuthorityExtendRepository) {
        this.userAuthSystemRoleAuthorityExtendRepository = userAuthSystemRoleAuthorityExtendRepository;
    }

    @Autowired
    public void setAuthorityUtil(@Lazy AuthorityUtil authorityUtil) {
        this.authorityUtil = authorityUtil;
    }

    /**
     * Replacement for the monolith SqlUtil.findRecordExistString which is not part of the
     * identity-service SqlUtil.
     */
    private boolean findRecordExistString(String tableName, String fieldCondition, String conditionValue) {

        String sql = "select exists (select " + fieldCondition + " from " + tableName + " where " + fieldCondition + " = ?) as is_record_exist";

        Boolean result = jdbcTemplate.queryForObject(sql, Boolean.class, conditionValue);

        return Boolean.TRUE.equals(result);
    }

    private String generateAccountNumber() {

        int accountNumber;

        do {

            accountNumber = new Random().nextInt(100001, 999999);

        } while (findRecordExistString("user_auth", "account_number", Integer.toString(accountNumber)));

        return String.valueOf(accountNumber);
    }

    private List<String> listingDefaultFields(Headers headers) {

        List<String> fields = new ArrayList<>();

        // Default Field
        fields.add("uau.user_auth_id");
        fields.add("uau.account_number");
        fields.add("uau.username");

        return fields;
    }

    private List<String> listingAllFields(Headers headers) {

        List<String> fields = new ArrayList<>();

        fields = listingDefaultFields(headers);

        return fields;
    }

    public Map<String, Object> generateListingFilter(Headers headers, Integer pageNum, Integer pageSize, boolean isAllRecord, UserAuthFilterDto filterDto) {

        Map<String, Object> filter = new LinkedHashMap<>();
        filter.put("search", filterDto != null ? filterDto.search() : null);
        filter.put("userPositionIds", filterDto != null && filterDto.userPositionIds() != null ? filterDto.userPositionIds() : new ArrayList<>());
        filter.put("userDepartmentIds", filterDto != null && filterDto.userDepartmentIds() != null ? filterDto.userDepartmentIds() : new ArrayList<>());
        filter.put("accountNumbers", filterDto != null && filterDto.accountNumbers() != null ? filterDto.accountNumbers() : new ArrayList<>());
        filter.put("usernames", filterDto != null && filterDto.usernames() != null ? filterDto.usernames() : new ArrayList<>());

        filter.put("operationActiveStatus", filterDto != null ? filterDto.activeStatus() : null);
        filter.put("activeStatus", filterDto != null ? filterDto.activeStatus() : null);
        filter.put("enableStatus", filterDto != null ? filterDto.enableStatus() : null);

        filter.put("pageNum", pageNum != null && pageNum > 0 ? pageNum : 1);
        filter.put("pageSize", isAllRecord ? 0 : (pageSize != null && (pageSize > 0 && pageSize < 251) ? pageSize : 25));
        // 25, 50, 100, 250, 500

        return filter;
    }

    public List<String> generateListingFields(Headers headers, List<String> requestFields, List<Map<String, String>> sorting, Integer convertTimezoneStatus) {

        List<String> fields = new ArrayList<>();
        List<String> fieldGenerated = new ArrayList<>();

        // Default Field
        fields = listingDefaultFields(headers);

        if (requestFields != null) {

            if (requestFields.size() == 1 && requestFields.get(0).equals("*")) {

                fields = listingAllFields(headers);

            } else {

                if (sorting != null) {

                    // Merge requestFields + sortingField
                    for (Map<String, String> stringStringMap : sorting) {

                        requestFields.add(stringStringMap.get("field"));
                    }
                }

                // Add required fields
                for (String requestField : requestFields) {

                    switch (requestField) {

                        case "staffId":
                            fields.add("uau.staff_id");
                            break;

                        case "firstName":
                            fields.add("uau.first_name");
                            break;

                        case "lastName":
                            fields.add("uau.last_name");
                            break;

                        case "fullName":
                            fields.add("uau.full_name");
                            break;

                        case "gender":
                            fields.add("uau.gender");
                            break;

                        case "contactPhone":
                            fields.add("uau.contact_phone");
                            break;

                        case "tlChatSecretId":
                            fields.add("uau.tl_chat_secret_id");
                            break;

                        case "userPosition":
                            fields.add("cup.company_user_position_id");
                            fields.add("cup.company_user_position_code");
                            fields.add("(cup.user_position_title) as user_position_title_lang");
                            break;

                        case "userDepartment":
                            fields.add("cud.company_user_department_id");
                            fields.add("cud.company_user_department_code");
                            fields.add("(cud.user_department_title) as user_department_title_lang");
                            break;

                        case "operationActiveStatus":
                            fields.add("(" +
                                    "   case " +
                                    "       when uau.operation_active_at <= now() and (uau.operation_expire_at > now() or uau.operation_expire_at is null) " +
                                    "           then 1 " +
                                    "       else 0" +
                                    "   end" +
                                    ") as operation_active_status");
                            break;

                            case "activeStatus":
                            fields.add("(" +
                                    "   case " +
                                    "       when uau.active_at <= now() and (uau.expire_at > now() or uau.expire_at is null) " +
                                    "           then 1 " +
                                    "       else 0" +
                                    "   end" +
                                    ") as active_status");
                            break;

                        case "enableStatus":
                            fields.add("uau.enable_status");
                            break;

                        case "createdInfo":
                            fields.add("(uau.created_by) as uau_created_by");
                            fields.add("(uaucrb.username) as uau_created_by_username");
                            fields.add("(uaucrb.full_name) as uau_created_by_full_name");
                            if (convertTimezoneStatus == 1) {
                                fields.add("(to_char((uau.created_at at time zone 'utc' at time zone '" + headers.getTimezone() + "'), 'YYYY-MM-DD HH24:MI:SS')) as uau_created_at");
                            } else {
                                fields.add("(uau.created_at) as uau_created_at");
                            }
                            break;

                        case "createdBy":
                            fields.add("(uau.created_by) as uau_created_by");
                            fields.add("(uaucrb.username) as uau_created_by_username");
                            fields.add("(uaucrb.full_name) as uau_created_by_full_name");
                            break;

                        case "createdAt":

                            if (convertTimezoneStatus == 1) {
                                fields.add("(to_char((uau.created_at at time zone 'utc' at time zone '" + headers.getTimezone() + "'), 'YYYY-MM-DD HH24:MI:SS')) as uau_created_at");
                            } else {
                                fields.add("(uau.created_at) as uau_created_at");
                            }
                            break;

                        case "updatedInfo":
                            fields.add("(uau.updated_by) as uau_updated_by");
                            fields.add("(uauupb.username) as uau_updated_by_username");
                            fields.add("(uauupb.full_name) as uau_updated_by_full_name");
                            fields.add("(uau.updated_at) as uau_updated_at");
                            break;

                        case "updatedBy":
                            fields.add("(uau.updated_by) as uau_updated_by");
                            fields.add("(uauupb.username) as uau_updated_by_username");
                            fields.add("(uauupb.full_name) as uau_updated_by_full_name");
                            break;

                        case "updatedAt":
                            fields.add("(uau.updated_at) as uau_updated_at");
                            break;

                        default:
                            break;
                    }
                }
            }
        }

        // Unique fields
        HashSet<String> tableFields = new HashSet<>(fields);
        fieldGenerated = new ArrayList<>(new HashSet<>(tableFields));

        return fieldGenerated;
    }

    public List<Map<String, String>> generateListingSorting(List<Map<String, String>> sorting) {

        List<Map<String, String>> sortFields = new ArrayList<>();

        if (sorting != null) {

            for (Map<String, String> sort : sorting) {

                switch (sort.get("field")) {

                    case "accountNumber":
                        sort.put("field", "uau.account_number");
                        sortFields.add(sort);
                        break;

                    case "username":
                        sort.put("field", "uau.username");
                        sortFields.add(sort);
                        break;

                    case "firstName":
                        sort.put("field", "uau.first_name");
                        sortFields.add(sort);
                        break;

                    case "lastName":
                        sort.put("field", "uau.last_name");
                        sortFields.add(sort);
                        break;

                    case "fullName":
                        sort.put("field", "uau.full_name");
                        sortFields.add(sort);
                        break;

                    case "createdBy":
                        sort.put("field", "uau.created_by");
                        sortFields.add(sort);
                        break;

                    case "createdAt":
                        sort.put("field", "uau.created_at");
                        sortFields.add(sort);
                        break;

                    case "updatedBy":
                        sort.put("field", "uau.updated_by");
                        sortFields.add(sort);
                        break;

                    case "updatedAt":
                        sort.put("field", "uau.updated_at");
                        sortFields.add(sort);
                        break;

                    default:
                        break;
                }
            }
        }

        return sortFields;
    }

    public Map<String, Object> getSelectionByUserAuthId(Headers headers, UUID userAuthId, Boolean isCheckedExist) {

        SQL sql = new SQL();

        sql.FROM("user_auth as uau");

        sql.WHERE("uau.user_auth_id" + appUtil.uuidToStringWithQuote(userAuthId));
        sql.WHERE("uau.deleted_status = 0");

        sql.SELECT("uau.user_auth_id");
        sql.SELECT("uau.username");
        sql.SELECT("uau.full_name");


        RowMapper<Map<String, Object>> mapper = (rs, rowNum) -> {

            Map<String, Object> objMap = new LinkedHashMap<>();
            objMap.put("userAuthId", appUtil.hasColumn(rs, "user_auth_id"));
            objMap.put("username", appUtil.hasColumn(rs, "username"));
            objMap.put("fullName", appUtil.hasColumn(rs, "full_name"));
            return objMap;
        };
        try {

            return jdbcTemplate.queryForObject(sql.toString(), mapper);

        } catch (Exception e) {

            if (Boolean.TRUE.equals(isCheckedExist)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "USER_ID_NOT_FOUND");
            }

            return null;
        }
    }

    public Map<String, Object> getByUserAuthId(Headers headers, UUID userAuthId, Boolean isCheckedExist) {

        SQL sql = new SQL();

        sql.FROM("user_auth as uau");

        sql.WHERE("uau.user_auth_id" + appUtil.uuidToStringWithQuote(userAuthId));
        sql.WHERE("uau.deleted_status = 0");

        sql.SELECT("uau.user_auth_id");
        sql.SELECT("uau.username");
        sql.SELECT("uau.full_name");
        sql.SELECT("uau.contact_phone");
        sql.SELECT("uau.company_user_position_id");


        RowMapper<Map<String, Object>> mapper = (rs, rowNum) -> {

            Map<String, Object> objMap = new LinkedHashMap<>();
            objMap.put("userAuthId", appUtil.hasColumn(rs, "user_auth_id"));
            objMap.put("username", appUtil.hasColumn(rs, "username"));
            objMap.put("fullName", appUtil.hasColumn(rs, "full_name"));
            objMap.put("contactPhone", appUtil.hasColumn(rs, "contact_phone"));
            objMap.put("userPosition", getSelectionByUserPositionId(headers, (UUID) appUtil.hasColumn(rs, "company_user_position_id"), false));

            return objMap;
        };
        try {

            return jdbcTemplate.queryForObject(sql.toString(), mapper);

        } catch (Exception e) {

            if (Boolean.TRUE.equals(isCheckedExist)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "USER_ID_NOT_FOUND");
            }

            return null;
        }
    }

    /**
     * Replacement for the monolith app/userPosition/util/UserPositionUtil which is
     * not part of the identity-service port.
     *
     * The same replacements are provided for the other light reference entities
     * (company / subCompany / branch / userDepartment / fileManager) because the
     * identity-service does not port those util classes. They are implemented here so that the
     * userAuth DAO can reuse them.
     */
    public Map<String, Object> getSelectionByUserPositionId(Headers headers, UUID userPositionId, Boolean isCheckedExist) {

        SQL sql = new SQL();

        sql.FROM("company_user_position as cup");

        sql.WHERE("cup.company_user_position_id" + appUtil.uuidToStringWithQuote(userPositionId));

        sql.WHERE("cup.deleted_status = 0");
        sql.SELECT("cup.company_user_position_id");
        sql.SELECT("cup.company_user_position_code");
        sql.SELECT("cup.user_position_title as user_position_title_lang");

        RowMapper<Map<String, Object>> mapper = (rs, rowNum) -> {

            Map<String, Object> objMap = new LinkedHashMap<>();

            objMap.put("userPositionId", appUtil.hasColumn(rs, "company_user_position_id"));
            objMap.put("userPositionCode", appUtil.hasColumn(rs, "company_user_position_code"));
            objMap.put("userPositionTitle", appUtil.hasColumn(rs, "user_position_title_lang"));

            return objMap;
        };

        try {

            return jdbcTemplate.queryForObject(sql.toString(), mapper);

        } catch (Exception e) {

            if (Boolean.TRUE.equals(isCheckedExist)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "COMPANY_USER_POSITION_ID_NOT_FOUND");
            }
        }

        return null;
    }

    /**
     * Replacement for the monolith app/userDepartment/util/UserDepartmentUtil.
     */
    public Map<String, Object> getSelectionByUserDepartmentId(Headers headers, UUID userDepartmentId, Boolean isCheckedExist) {

        SQL sql = new SQL();

        sql.FROM("company_user_department as cud");

        sql.WHERE("cud.company_user_department_id" + appUtil.uuidToStringWithQuote(userDepartmentId));
        sql.WHERE("cud.enable_status = 1", "cud.deleted_status = 0");

        sql.SELECT("cud.company_user_department_id");
        sql.SELECT("cud.company_user_department_code");
        sql.SELECT("cud.user_department_title as user_department_title_lang");

        RowMapper<Map<String, Object>> mapper = (rs, rowNum) -> {

            Map<String, Object> objMap = new LinkedHashMap<>();
            objMap.put("userDepartmentId", appUtil.hasColumn(rs, "company_user_department_id"));
            objMap.put("userDepartmentCode", appUtil.hasColumn(rs, "company_user_department_code"));
            objMap.put("userDepartmentTitle", appUtil.hasColumn(rs, "user_department_title_lang"));
            return objMap;
        };

        try {

            return jdbcTemplate.queryForObject(sql.toString(), mapper);

        } catch (Exception e) {

            if (Boolean.TRUE.equals(isCheckedExist)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "COMPANY_USER_DEPARTMENT_ID_NOT_FOUND");
            }
        }

        return null;
    }

    /**
     * Replacement for the monolith app/fileManager/util/FileManagerUtil.
     */
    public Map<String, Object> getSelectionByFileManagerId(Headers headers, UUID fileManagerId, Boolean isCheckedExist) {

        SQL sql = new SQL();

        sql.FROM("file_manager as fmg");

        sql.WHERE("fmg.file_manager_id" + appUtil.uuidToStringWithQuote(fileManagerId));
        sql.WHERE("fmg.deleted_status = 0");

        sql.SELECT("fmg.file_manager_id");
        sql.SELECT("fmg.file_title");
        sql.SELECT("fmg.file_url");
        sql.SELECT("fmg.thumbnail_url");
        sql.SELECT("fmg.file_type");
        sql.SELECT("fmg.file_extension");

        RowMapper<Map<String, Object>> mapper = (rs, rowNum) -> {

            Map<String, Object> objMap = new LinkedHashMap<>();
            objMap.put("fileManagerId", appUtil.hasColumn(rs, "file_manager_id"));
            objMap.put("fileTitle", appUtil.hasColumn(rs, "file_title"));
            objMap.put("fileUrl", appUtil.hasColumn(rs, "file_url"));
            objMap.put("thumbnailUrl", appUtil.hasColumn(rs, "thumbnail_url"));
            objMap.put("fileType", appUtil.hasColumn(rs, "file_type"));
            objMap.put("fileExtension", appUtil.hasColumn(rs, "file_extension"));
            return objMap;
        };

        try {

            return jdbcTemplate.queryForObject(sql.toString(), mapper);

        } catch (Exception e) {

            if (Boolean.TRUE.equals(isCheckedExist)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "FILE_MANAGER_ID_NOT_FOUND");
            }
        }

        return null;
    }

    public UserAuth userAuthCreateDtoToUserAuth(UserAuthCreateDto userAuthCreateDto) {

        UserAuth userAuth = userAuthMapStruct.userAuthCreateDtoToUserAuth(userAuthCreateDto);

        Integer expireInSeconds = userAuthCreateDto.passwordExpireInSecond() != null && userAuthCreateDto.passwordExpireInSecond() > 0 ? userAuthCreateDto.passwordExpireInSecond() : null;

        int passwordNeverExpire = userAuthCreateDto.passwordNeverExpire() != null ? userAuthCreateDto.passwordNeverExpire() : 0;

        if ((expireInSeconds != null) && passwordNeverExpire != 1) {

            // Convert minutes to Duration
            Duration duration = Duration.ofSeconds(expireInSeconds);

            // Add the duration to the current LocalDateTime
            LocalDateTime passwordExpiryTime = LocalDateTime.now().plus(duration);

            // Set the expiry time on the userAuth object
            userAuth.setPasswordExpireAt(passwordExpiryTime);
        } else {

            userAuth.setPasswordExpireAt(null);
            userAuth.setPasswordExpireInSecond(null);
        }

        if (userAuthCreateDto.profileImageId() == null) {
            userAuth.setProfileImage(null);
        }

        // SYSTEM
        userAuth.setUserAuthSystemRoles(userAuth.getUserAuthSystemRoles() != null ? userAuth.getUserAuthSystemRoles() : new ArrayList<>());
        userAuth.setDeletedUserAuthSystemRoleIds(new ArrayList<>());

        userAuth.setUserAuthSystemRoleAuthorityExtends(userAuth.getUserAuthSystemRoleAuthorityExtends() != null ? userAuth.getUserAuthSystemRoleAuthorityExtends() : new ArrayList<>());
        userAuth.setDeletedUserAuthSystemRoleExtendIds(new ArrayList<>());

        return userAuth;
    }

    public UserAuth userAuthUpdateDtoToUserAuth(UserAuthUpdateDto userAuthUpdateDto) {

        UserAuth userAuth = userAuthMapStruct.userAuthUpdateDtoToUserAuth(userAuthUpdateDto);

        Integer expireInSeconds = userAuthUpdateDto.passwordExpireInSecond() != null && userAuthUpdateDto.passwordExpireInSecond() > 0 ? userAuthUpdateDto.passwordExpireInSecond() : null;

        int passwordNeverExpire = userAuthUpdateDto.passwordNeverExpire() != null ? userAuthUpdateDto.passwordNeverExpire() : 0;

        if ((expireInSeconds != null) && passwordNeverExpire != 1) {

            // Convert minutes to Duration
            Duration duration = Duration.ofSeconds(expireInSeconds);

            // Add the duration to the current LocalDateTime
            LocalDateTime passwordExpiryTime = LocalDateTime.now().plus(duration);

            // Set the expiry time on the userAuth object
            userAuth.setPasswordExpireAt(passwordExpiryTime);
        } else {

            userAuth.setPasswordExpireAt(null);
            userAuth.setPasswordExpireInSecond(null);
        }

        if (userAuthUpdateDto.profileImageId() == null) {
            userAuth.setProfileImage(null);
        }

        // SYSTEM
        userAuth.setUserAuthSystemRoles(userAuth.getUserAuthSystemRoles() != null ? userAuth.getUserAuthSystemRoles() : new ArrayList<>());
        userAuth.setDeletedUserAuthSystemRoleIds(userAuth.getDeletedUserAuthSystemRoleIds() != null ? userAuth.getDeletedUserAuthSystemRoleIds() : new ArrayList<>());

        userAuth.setUserAuthSystemRoleAuthorityExtends(userAuth.getUserAuthSystemRoleAuthorityExtends() != null ? userAuth.getUserAuthSystemRoleAuthorityExtends() : new ArrayList<>());
        userAuth.setDeletedUserAuthSystemRoleExtendIds(userAuth.getDeletedUserAuthSystemRoleExtendIds() != null ? userAuth.getDeletedUserAuthSystemRoleExtendIds() : new ArrayList<>());

        return userAuth;
    }

    public void createValidation(Headers headers, UserAuthCreateDto createDto) {

        boolean errStatus = false;
        HttpStatusCode errCode = null;
        String errMessage = "";

        // CHECK USERNAME EXIST
        UserAuth userAuthExist = userAuthRepository.findByUsername(createDto.username().trim());
        if (!errStatus && userAuthExist != null) {

            errStatus = true;
            errCode = HttpStatus.BAD_REQUEST;
            errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "USERNAME_ALREADY_EXIST") + " :(" + createDto.username() + ").";
        }

        // PASSWORD POLICY
        if (!errStatus && (createDto.forceChangePassword() == 0 ? !passwordUtil.isValidPassword(createDto.password()) : !passwordUtil.isValidLength(createDto.password())) ) {

            errStatus = true;
            errCode = HttpStatus.BAD_REQUEST;
            errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "PASSWORD_INVALID");
        }

        //CHECK PASSWORD NEVER EXPIRE
        int passwordNeverExpire = createDto.passwordNeverExpire() != null ? createDto.passwordNeverExpire() : 0;

        if (passwordNeverExpire == 0) {

            Integer expireInMinutes = createDto.passwordExpireInSecond() != null ? createDto.passwordExpireInSecond() : null;
            if (expireInMinutes == null) {
                errStatus = true;
                errCode = HttpStatus.BAD_REQUEST;
                errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "PASSWORD_EXPIRE_IN_REQUIRED");
            }
            else if (createDto.passwordExpireInSecond() <= 0){
                errStatus = true;
                errCode = HttpStatus.BAD_REQUEST;
                errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "REQUIRE_PASSWORD_EXPIRE_IN_GREATER_THAN_0");
            }
        }

        // CHECK COMPANY SYSTEM ROLE ID VALID
        if (createDto.userAuthSystemRoles() != null && !createDto.userAuthSystemRoles().isEmpty()) {
            for (UserAuthSystemRoleSaveDto userAuthSystemRoleSaveDto : createDto.userAuthSystemRoles()) {

                if (!errStatus && userAuthSystemRoleSaveDto.systemRoleId() == null) {

                    errStatus = true;
                    errCode = HttpStatus.BAD_REQUEST;
                    errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "COMPANY_SYSTEM_ROLE_ID_REQUIRED");
                }

                if (!errStatus && !isSystemRoleActive(userAuthSystemRoleSaveDto.systemRoleId())) {

                    errStatus = true;
                    errCode = HttpStatus.BAD_REQUEST;
                    errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "COMPANY_SYSTEM_ROLE_ID_NOT_FOUND") + " :(" + userAuthSystemRoleSaveDto.systemRoleId() + ").";
                }


            }
        }

        // CHECK COMPANY SYSTEM AUTHORITY ID VALID
        if (createDto.userAuthSystemRoleAuthorityExtends() != null && !createDto.userAuthSystemRoleAuthorityExtends().isEmpty()) {
            for (UserAuthSystemRoleAuthorityExtendSaveDto userAuthSystemRoleAuthorityExtendSaveDto : createDto.userAuthSystemRoleAuthorityExtends()) {

                if (!errStatus && userAuthSystemRoleAuthorityExtendSaveDto.appSystemAuthorityId() == null) {

                    errStatus = true;
                    errCode = HttpStatus.BAD_REQUEST;
                    errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "COMPANY_SYSTEM_AUTHORITY_ID_REQUIRED");
                }

                if (!errStatus && !isAppSystemAuthorityActive(userAuthSystemRoleAuthorityExtendSaveDto.appSystemAuthorityId())) {

                    errStatus = true;
                    errCode = HttpStatus.BAD_REQUEST;
                    errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "COMPANY_AUTHORITY_ID_NOT_FOUND") + " :(" + userAuthSystemRoleAuthorityExtendSaveDto.appSystemAuthorityId() + ").";

                }

            }
        }

        if (errStatus) {

            throw new ResponseStatusException(errCode, errMessage);
        }
    }
    public void updateValidation(Headers headers, UserAuthUpdateDto updateDto) {

        boolean errStatus = false;
        HttpStatusCode errCode = null;
        String errMessage = "";

        UserAuth userAuth = userAuthRepository.findByUserAuthId(updateDto.userAuthId());

        // CHECK USER AUTH ID VALID
        if (userAuth == null) {

            errStatus = true;
            errCode = HttpStatus.NOT_FOUND;
            errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "USER_AUTH_ID_NOT_FOUND") + " :(" + updateDto.userAuthId() + ").";
        }

        if (!errStatus && Objects.equals(userAuth.getUsername(), "administrator") && !headers.getOperatedBy().getUsername().equals("administrator")) {
            errStatus = true;
            errCode = HttpStatus.FORBIDDEN;
            errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "PERMISSION_DENIED");
        }

        if (!errStatus && Objects.equals(userAuth.getUserAuthId(), headers.getOperatedBy().getUserAuthId())){

            if (!authorityUtil.verify(headers, List.of("OMDUAU"), 0)){
                errStatus = true;
                errCode = HttpStatus.FORBIDDEN;
                errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "CANNOT_DO_OWN_MODIFY");
            }
        }

        // PASSWORD POLICY
        if (!errStatus && (updateDto.forceChangePassword() == 0 ? !passwordUtil.isValidPassword(updateDto.password()) : !passwordUtil.isValidLength(updateDto.password())) ) {

            errStatus = true;
            errCode = HttpStatus.BAD_REQUEST;
            errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "PASSWORD_INVALID");
        }

        //CHECK PASSWORD NEVER EXPIRE
        int passwordNeverExpire = updateDto.passwordNeverExpire() != null ? updateDto.passwordNeverExpire() : 0;

        if (passwordNeverExpire == 0) {

            Integer expireInMinutes = updateDto.passwordExpireInSecond() != null ? updateDto.passwordExpireInSecond() : null;
            if (expireInMinutes == null) {
                errStatus = true;
                errCode = HttpStatus.BAD_REQUEST;
                errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "PASSWORD_EXPIRE_IN_REQUIRED");
            }
            else if (updateDto.passwordExpireInSecond() <= 0){
                errStatus = true;
                errCode = HttpStatus.BAD_REQUEST;
                errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "REQUIRE_PASSWORD_EXPIRE_IN_GREATER_THAN_0");
            }
        }

        // CHECK USERNAME EXIST
        UserAuth usernameExist = userAuthRepository.findByUsername(updateDto.username().trim(), updateDto.userAuthId());

        if (!errStatus && usernameExist != null) {

            errStatus = true;
            errCode = HttpStatus.BAD_REQUEST;
            errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "USERNAME_ALREADY_EXIST") + " :(" + updateDto.username() + ").";
        }

        // CHECK COMPANY SYSTEM ROLE ID VALID
        if (updateDto.userAuthSystemRoles() != null && !updateDto.userAuthSystemRoles().isEmpty()) {
            for (UserAuthSystemRoleSaveDto userAuthSystemRoleSaveDto : updateDto.userAuthSystemRoles()) {

                if (!errStatus && userAuthSystemRoleSaveDto.systemRoleId() == null) {

                    errStatus = true;
                    errCode = HttpStatus.BAD_REQUEST;
                    errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "COMPANY_SYSTEM_ROLE_ID_REQUIRED");
                }

                if (!errStatus && !isSystemRoleActive(userAuthSystemRoleSaveDto.systemRoleId())) {

                    errStatus = true;
                    errCode = HttpStatus.BAD_REQUEST;
                    errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "COMPANY_SYSTEM_ROLE_ID_NOT_FOUND") + " :(" + userAuthSystemRoleSaveDto.systemRoleId() + ").";
                }

                // VERIFY USER AUTH AND USER AUTH SYSTEM ROLE
                if (userAuthSystemRoleSaveDto.userAuthSystemRoleId() != null) {

                    UserAuthSystemRole userAuthSystemRole = userAuthSystemRoleRepository.findByUserAuthSystemRoleId(userAuthSystemRoleSaveDto.userAuthSystemRoleId());

                    if (userAuthSystemRole != null) {

                        if (!errStatus && userAuth.getUserAuthId() != userAuthSystemRole.getUserAuth().getUserAuthId()) {

                            errStatus = true;
                            errCode = HttpStatus.BAD_REQUEST;
                            errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "USER_AUTH_SYSTEM_ROLE_ID_IS_NOT_UNDER_THIS_USER_AUTH") + " :(" + userAuthSystemRoleSaveDto.userAuthSystemRoleId() + ").";

                        }

                    }
                }
            }
        }

        // VERIFY DELETE USER AUTH COMPANY SYSTEM ROLE
        if (updateDto.deletedUserAuthSystemRoleIds() != null && !updateDto.deletedUserAuthSystemRoleIds().isEmpty()) {

            for (UUID deletedUserAuthSystemRoleId : updateDto.deletedUserAuthSystemRoleIds()) {

                UserAuthSystemRole userAuthSystemRole = userAuthSystemRoleRepository.findByUserAuthSystemRoleId(deletedUserAuthSystemRoleId);

                if (userAuthSystemRole != null) {

                    if (!errStatus && userAuth.getUserAuthId() != userAuthSystemRole.getUserAuth().getUserAuthId()) {

                        errStatus = true;
                        errCode = HttpStatus.BAD_REQUEST;
                        errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "DELETED_USER_AUTH_SYSTEM_ROLE_ID_IS_NOT_UNDER_THIS_USER_AUTH") + " :(" + deletedUserAuthSystemRoleId + ").";

                    }

                }

            }
        }

        // CHECK COMPANY SYSTEM AUTHORITY ID VALID
        if (updateDto.userAuthSystemRoleAuthorityExtends() != null && !updateDto.userAuthSystemRoleAuthorityExtends().isEmpty()) {
            for (UserAuthSystemRoleAuthorityExtendSaveDto userAuthSystemRoleAuthorityExtendSaveDto : updateDto.userAuthSystemRoleAuthorityExtends()) {

                if (!errStatus && userAuthSystemRoleAuthorityExtendSaveDto.appSystemAuthorityId() == null) {

                    errStatus = true;
                    errCode = HttpStatus.BAD_REQUEST;
                    errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "COMPANY_SYSTEM_AUTHORITY_ID_REQUIRED");
                }

                if (!errStatus && !isAppSystemAuthorityActive(userAuthSystemRoleAuthorityExtendSaveDto.appSystemAuthorityId())) {

                    errStatus = true;
                    errCode = HttpStatus.BAD_REQUEST;
                    errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "COMPANY_AUTHORITY_ID_NOT_FOUND") + " :(" + userAuthSystemRoleAuthorityExtendSaveDto.appSystemAuthorityId() + ").";

                }

                // VERIFY USER AUTH AND COMPANY SYSTEM AUTHORITY
                if (userAuthSystemRoleAuthorityExtendSaveDto.appSystemAuthorityId() != null) {

                    UserAuthSystemRoleAuthorityExtend userAuthSystemRoleAuthorityExtend = userAuthSystemRoleAuthorityExtendRepository.findByUserAuthSystemRoleExtendId(userAuthSystemRoleAuthorityExtendSaveDto.userAuthSystemRoleExtendId());

                    if (userAuthSystemRoleAuthorityExtend != null) {

                        if (!errStatus && userAuth.getUserAuthId() != userAuthSystemRoleAuthorityExtend.getUserAuth().getUserAuthId()) {

                            errStatus = true;
                            errCode = HttpStatus.BAD_REQUEST;
                            errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "USER_AUTH_SYSTEM_ROLE_AUTHORITY_EXTEND_ID_IS_NOT_UNDER_THIS_USER_AUTH") + " :(" + userAuthSystemRoleAuthorityExtendSaveDto.userAuthSystemRoleExtendId() + ").";

                        }

                    }
                }

            }
        }

        // VERIFY DELETE USER AUTH SYSTEM ROLE EXTEND ID
        if (updateDto.deletedUserAuthSystemRoleExtendIds() != null && !updateDto.deletedUserAuthSystemRoleExtendIds().isEmpty()) {

            for (UUID deletedUserAuthSystemRoleExtendIds : updateDto.deletedUserAuthSystemRoleExtendIds()) {

                UserAuthSystemRoleAuthorityExtend userAuthSystemRoleAuthorityExtend = userAuthSystemRoleAuthorityExtendRepository.findByUserAuthSystemRoleExtendId(deletedUserAuthSystemRoleExtendIds);

                if (userAuthSystemRoleAuthorityExtend != null) {

                    if (!errStatus && userAuth.getUserAuthId() != userAuthSystemRoleAuthorityExtend.getUserAuth().getUserAuthId()) {

                        errStatus = true;
                        errCode = HttpStatus.BAD_REQUEST;
                        errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "DELETED_USER_AUTH_SYSTEM_ROLE_AUTHORITY_EXTEND_ID_IS_NOT_UNDER_THIS_USER_AUTH") + " :(" + deletedUserAuthSystemRoleExtendIds + ").";

                    }

                }

            }

        }

        if (errStatus) {

            throw new ResponseStatusException(errCode, errMessage);

        }
    }

    /**
     * The monolith used SystemRoleRepository /
     * AppSystemAuthorityRepository to validate the referenced ids.
     */
    private boolean isSystemRoleActive(UUID systemRoleId) {

        if (systemRoleId == null) {
            return false;
        }

        return systemRoleRepository.findBySystemRoleIdActive(systemRoleId) != null;
    }

    private boolean isAppSystemAuthorityActive(UUID appSystemAuthorityId) {

        if (appSystemAuthorityId == null) {
            return false;
        }

        return appSystemAuthorityRepository.findByAppSystemAuthorityIdActive(appSystemAuthorityId) != null;
    }

    public UserAuth data(Headers headers, UserAuth userAuth, Integer updateStatus) {

        UserAuth data;

        if (updateStatus == 0) {

            data = new UserAuth();

            data.setAccountNumber(generateAccountNumber());
            data.setUsername(userAuth.getUsername().strAccept(36).replace(" ", "").toLowerCase());

            data.setCreatedBy(headers.getOperatedBy());
            data.setCreatedAt(headers.getOperatedAt());
        } else {

            data = userAuthRepository.findByUserAuthId(userAuth.getUserAuthId());
            data.setUpdatedBy(headers.getOperatedBy());
            data.setUpdatedAt(headers.getOperatedAt());
        }


        if (!userAuth.getPassword().equals(userAuth.getAuthPassword())) {
            String encodedPassword = passwordUtil.encode(userAuth.getPassword().strAccept(250));
            data.setPassword(encodedPassword);
            data.setSecretPassword(encodedPassword);

            if (updateStatus == 1) {
                data.setLastChangePasswordAt(headers.getOperatedAt());
            }
        }
        data.setForceChangePassword(userAuth.getForceChangePassword() != null ? userAuth.getForceChangePassword() : 0);
        data.setAllowChangePassword(userAuth.getAllowChangePassword() != null ? userAuth.getAllowChangePassword() : 0 );

        if (updateStatus == 0) {
            data.setPasswordExpireInSecond(userAuth.getPasswordExpireInSecond());
            data.setPasswordExpireAt(userAuth.getPasswordExpireAt());
        }
        else {
            if (userAuth.getPasswordExpireInSecond() != null && userAuth.getPasswordExpireInSecond() > 0) {
                if (!userAuth.getPasswordExpireInSecond().equals(data.getPasswordExpireInSecond())) {
                    data.setPasswordExpireInSecond(userAuth.getPasswordExpireInSecond());
                    data.setPasswordExpireAt(LocalDateTime.now().plusSeconds(userAuth.getPasswordExpireInSecond()));
                }

            }
            else {
                data.setPasswordExpireInSecond(null);
                data.setPasswordExpireAt(null);
            }
        }


        data.setStaffId(userAuth.getStaffId().strAccept(36));
        data.setFullName(userAuth.getFullName().strAccept(200));
        data.setFirstName(userAuth.getFirstName().strAccept(100));
        data.setLastName(userAuth.getLastName().strAccept(100));
        data.setGender(userAuth.getGender());
        data.setContactPhone(StringUtils.isNotBlank(userAuth.getContactPhone()) ? userAuth.getContactPhone().replace(" ", "").strAccept(100) : null);
        data.setTlChatSecretId(userAuth.getTlChatSecretId() != null ? userAuth.getTlChatSecretId().strAccept(255) : (updateStatus == 0 ? null : data.getTlChatSecretId()));
        data.setProfileImage(userAuth.getProfileImage());

        data.setUserPosition(userAuth.getUserPosition());
        data.setUserDepartment(userAuth.getUserDepartment());

        data.setOperationActiveAt(userAuth.getOperationActiveAt() != null ? appUtil.localDateTimeToUTC(headers.getTimezone(), userAuth.getOperationActiveAt()) : data.getOperationActiveAt());
        data.setOperationExpireAt(userAuth.getOperationExpireAt() != null ? appUtil.localDateTimeToUTC(headers.getTimezone(), userAuth.getOperationExpireAt()) : null);

        data.setActiveAt(userAuth.getActiveAt() != null ? appUtil.localDateTimeToUTC(headers.getTimezone(), userAuth.getActiveAt()) : data.getActiveAt());
        data.setExpireAt(userAuth.getExpireAt() != null ? appUtil.localDateTimeToUTC(headers.getTimezone(), userAuth.getExpireAt()) : null);

        data.setOperationStatus(1);
        data.setVisibleStatus(1);
        data.setEnableStatus(userAuth.getEnableStatus() != null ? userAuth.getEnableStatus() : 0);
        data.setDeletedStatus(0);

        // SYSTEM ROLE
        List<UUID> deletedUserAuthSystemRoleIds = userAuth.getDeletedUserAuthSystemRoleIds() != null ? appUtil.excludeUUIDBlank(userAuth.getDeletedUserAuthSystemRoleIds()) : new ArrayList<>();

        List<UserAuthSystemRole> userAuthSystemRoles = userAuth.getUserAuthSystemRoles() != null ? userAuth.getUserAuthSystemRoles() : new ArrayList<>();

        // REMOVE USER AUTH SYSTEM ROLE DUPLICATE VALUE
        List<UserAuthSystemRole> newUserAuthSystemRoles = new ArrayList<>();

        for (UserAuthSystemRole userAuthSystemRole : userAuthSystemRoles) {

            boolean isExist = false;

            for (int j = 0; j <= newUserAuthSystemRoles.size() - 1; j++) {

                if (newUserAuthSystemRoles.get(j).getSystemRole().getSystemRoleId().equals(userAuthSystemRole.getSystemRole().getSystemRoleId())) {
                    isExist = true;
                    break;
                }
            }
            if (!isExist) {

                newUserAuthSystemRoles.add(userAuthSystemRole);

            }
        }

        userAuthSystemRoles = newUserAuthSystemRoles;


        for (UserAuthSystemRole userAuthSystemRole : userAuthSystemRoles) {

            if (userAuth.getUserAuthId() != null) {

                UserAuthSystemRole systemRoleExist = userAuthSystemRoleRepository.findSystemRoleExistInUserAuth(userAuth.getUserAuthId(), userAuthSystemRole.getSystemRole().getSystemRoleId());

                // REPLACE USER AUTH SYSTEM ROLE ID IF COMPANY SYSTEM ROLE ID ALREADY EXIST
                if (systemRoleExist != null) {

                    if (userAuthSystemRole.getUserAuthSystemRoleId() == null) {

                        userAuthSystemRole.setUserAuthSystemRoleId(systemRoleExist.getUserAuthSystemRoleId());

                    }

                }
                // REMOVE DELETED USER AUTH SYSTEM ROLE ID ARRAY IF IT EXIST IN USER AUTH SYSTEM ROLE LIST
                boolean deleteExist = false;
                for (UUID deletedUserAuthSystemRoleId : deletedUserAuthSystemRoleIds) {

                    if (deletedUserAuthSystemRoleId.equals(userAuthSystemRole.getUserAuthSystemRoleId())) {

                        deleteExist = true;
                        break;

                    }
                }

                if (deleteExist) {

                    deletedUserAuthSystemRoleIds = appUtil.removeArrayElement(deletedUserAuthSystemRoleIds, userAuthSystemRole.getUserAuthSystemRoleId());

                }

            } else {

                userAuthSystemRole.setUserAuthSystemRoleId(null);

            }
        }

        // USER AUTH COMPANY SYSTEM ROLE AUTHORITY EXTEND DATA
        List<UUID> deletedUserAuthSystemRoleExtendIds = userAuth.getDeletedUserAuthSystemRoleExtendIds() != null ? appUtil.excludeUUIDBlank(userAuth.getDeletedUserAuthSystemRoleExtendIds()) : new ArrayList<>();

        List<UserAuthSystemRoleAuthorityExtend> userAuthSystemRoleAuthorityExtends = userAuth.getUserAuthSystemRoleAuthorityExtends() != null ? userAuth.getUserAuthSystemRoleAuthorityExtends() : new ArrayList<>();

        // REMOVE USER AUTH SYSTEM AUTHORITY EXTEND DUPLICATE VALUE
        List<UserAuthSystemRoleAuthorityExtend> newUserAuthSystemRoleAuthorityExtends = new ArrayList<>();

        for (UserAuthSystemRoleAuthorityExtend userAuthSystemRoleAuthorityExtend : userAuthSystemRoleAuthorityExtends) {

            boolean isExist = false;

            for (int j = 0; j <= newUserAuthSystemRoleAuthorityExtends.size() - 1; j++) {

                if (newUserAuthSystemRoleAuthorityExtends.get(j).getAppSystemAuthority().getAppSystemAuthorityId().equals(userAuthSystemRoleAuthorityExtend.getAppSystemAuthority().getAppSystemAuthorityId())) {
                    isExist = true;
                    break;
                }
            }
            if (!isExist) {

                userAuthSystemRoleAuthorityExtend.setActiveAt(userAuthSystemRoleAuthorityExtend.getActiveAt() != null ? appUtil.localDateTimeToUTC(headers.getTimezone(), userAuthSystemRoleAuthorityExtend.getActiveAt()) : null);
                userAuthSystemRoleAuthorityExtend.setExpireAt(userAuthSystemRoleAuthorityExtend.getExpireAt() != null ? appUtil.localDateTimeToUTC(headers.getTimezone(), userAuthSystemRoleAuthorityExtend.getExpireAt()) : null);

                newUserAuthSystemRoleAuthorityExtends.add(userAuthSystemRoleAuthorityExtend);

            }
        }

        userAuthSystemRoleAuthorityExtends = newUserAuthSystemRoleAuthorityExtends;


        for (UserAuthSystemRoleAuthorityExtend userAuthSystemRoleAuthorityExtend : userAuthSystemRoleAuthorityExtends) {

            if (userAuth.getUserAuthId() != null) {

                UserAuthSystemRoleAuthorityExtend userAuthSystemRoleAuthorityExtendExist = userAuthSystemRoleAuthorityExtendRepository.findAppSystemAuthorityExistInUserAuth(userAuth.getUserAuthId(), userAuthSystemRoleAuthorityExtend.getAppSystemAuthority().getAppSystemAuthorityId());

                // REPLACE USER AUTH SYSTEM AUTHORITY EXTEND ID IF COMPANY SYSTEM AUTHORITY ID ALREADY EXIST
                if (userAuthSystemRoleAuthorityExtendExist != null) {

                    if (userAuthSystemRoleAuthorityExtend.getUserAuthSystemRoleExtendId() == null) {

                        userAuthSystemRoleAuthorityExtend.setUserAuthSystemRoleExtendId(userAuthSystemRoleAuthorityExtendExist.getUserAuthSystemRoleExtendId());

                    }

                }

                // REMOVE DELETED USER AUTH SYSTEM AUTHORITY EXTEND ID ARRAY IF IT EXIST IN USER AUTH SYSTEM AUTHORITY LIST
                boolean deleteExist = false;
                for (UUID deletedUserAuthSystemRoleExtendId : deletedUserAuthSystemRoleExtendIds) {

                    if (deletedUserAuthSystemRoleExtendId.equals(userAuthSystemRoleAuthorityExtend.getUserAuthSystemRoleExtendId())) {

                        deleteExist = true;
                        break;

                    }
                }

                if (deleteExist) {

                    deletedUserAuthSystemRoleExtendIds = appUtil.removeArrayElement(deletedUserAuthSystemRoleExtendIds, userAuthSystemRoleAuthorityExtend.getUserAuthSystemRoleExtendId());

                }

            } else {

                userAuthSystemRoleAuthorityExtend.setUserAuthSystemRoleExtendId(null);

            }
        }

        data.setUserAuthSystemRoles(userAuthSystemRoles);
        data.setDeletedUserAuthSystemRoleIds(userAuth.getUserAuthId() != null ? deletedUserAuthSystemRoleIds : new ArrayList<>());

        data.setUserAuthSystemRoleAuthorityExtends(userAuthSystemRoleAuthorityExtends);
        data.setDeletedUserAuthSystemRoleExtendIds(userAuth.getUserAuthId() != null ? deletedUserAuthSystemRoleExtendIds : new ArrayList<>());

        return data;
    }
}
