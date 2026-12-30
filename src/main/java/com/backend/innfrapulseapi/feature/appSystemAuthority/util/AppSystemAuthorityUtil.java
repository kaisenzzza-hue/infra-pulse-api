package com.backend.innfrapulseapi.feature.appSystemAuthority.util;

import com.backend.innfrapulseapi.feature.appSystemAuthority.model.*;
import com.backend.innfrapulseapi.feature.appSystemAuthority.repository.AppSystemAuthorityRepository;
import com.backend.innfrapulseapi.feature.appSystemAuthorityPlatform.model.AppSystemAuthorityPlatform;
import com.backend.innfrapulseapi.feature.appSystemAuthorityPlatform.model.AppSystemAuthorityPlatformSaveDto;
import com.backend.innfrapulseapi.feature.appSystemAuthorityPlatform.repository.AppSystemAuthorityPlatformRepository;
import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.extension.Extension;
import com.backend.innfrapulseapi.util.AppUtil;
import com.backend.innfrapulseapi.util.MsgLocaleUtil;
import com.backend.innfrapulseapi.util.SqlUtil;
import lombok.experimental.ExtensionMethod;
import org.apache.ibatis.jdbc.SQL;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Component
@ExtensionMethod({Extension.class})
public class AppSystemAuthorityUtil {

    private AppUtil appUtil;
    private JdbcTemplate jdbcTemplate;
    private SqlUtil sqlUtil;
    private AppSystemAuthorityRepository appSystemAuthorityRepository;
    private AppSystemAuthorityPlatformRepository appSystemAuthorityPlatformRepository;
    private MsgLocaleUtil msgLocaleUtil;
    private AppSystemAuthorityMapStruct appSystemAuthorityMapStruct;

    @Autowired
    public void setAppUtil(AppUtil appUtil) {
        this.appUtil = appUtil;
    }

    @Autowired
    public void setJdbcTemplate(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Autowired
    public void setSqlUtil(SqlUtil sqlUtil) {
        this.sqlUtil = sqlUtil;
    }

    @Autowired
    public void setAppSystemAuthorityRepository(AppSystemAuthorityRepository appSystemAuthorityRepository) {
        this.appSystemAuthorityRepository = appSystemAuthorityRepository;
    }

    @Autowired
    public void setAppSystemAuthorityPlatformRepository(AppSystemAuthorityPlatformRepository appSystemAuthorityPlatformRepository) {
        this.appSystemAuthorityPlatformRepository = appSystemAuthorityPlatformRepository;
    }

    @Autowired
    public void setMsgLocaleUtil(MsgLocaleUtil msgLocaleUtil) {
        this.msgLocaleUtil = msgLocaleUtil;
    }

    @Autowired
    public void setAppSystemAuthorityMapStruct(AppSystemAuthorityMapStruct appSystemAuthorityMapStruct) {
        this.appSystemAuthorityMapStruct = appSystemAuthorityMapStruct;
    }

    private List<String> listingDefaultFields(Headers headers){

        List<String> fields = new ArrayList<>();

        // Default Field
        fields.add("csa.company_system_authority_id");
        fields.add("sau.system_authority_code");
        fields.add("COALESCE(csat.authority_title, csa.authority_title) as authority_title_lang");

        return fields;
    }

    private List<String> validAuthorityPlatformCodes(){
        return Arrays.asList("WEB", "IOS", "ANDROID");
    }

    private List<String> listingAllFields(Headers headers){

        List<String> fields = new ArrayList<>();

        fields = listingDefaultFields(headers);

        return fields;
    }

    public Map<String, Object> generateListingFilter(Headers headers, Integer pageNum, Integer pageSize, boolean isAllRecord, AppSystemAuthorityFilterDto filterDto){

        Map<String, Object> filter = new LinkedHashMap<>();
        filter.put("search", filterDto != null ? filterDto.search() : null);
        filter.put("excludeAppSystemAuthorityIds", filterDto != null && filterDto.excludeAppSystemAuthorityIds() != null ? filterDto.excludeAppSystemAuthorityIds() : new ArrayList<>());
        filter.put("appSystemModuleIds", filterDto != null && filterDto.appSystemModuleIds() != null ? filterDto.appSystemModuleIds() : new ArrayList<>());
        filter.put("systemAuthorityCodes", filterDto != null && filterDto.systemAuthorityCodes() != null ? filterDto.systemAuthorityCodes() : new ArrayList<>());
        filter.put("authorityTitle", filterDto != null && filterDto.authorityTitle() != null ? filterDto.authorityTitle() : null);
        filter.put("activeStatus", filterDto != null ? filterDto.activeStatus() : null);
        filter.put("enableStatus", filterDto != null ? filterDto.enableStatus() : null);

        filter.put("pageNum", pageNum != null && pageNum > 0 ? pageNum : 1);
        filter.put("pageSize", isAllRecord ? 0 : (pageSize != null && (pageSize > 0 && pageSize < 251) ? pageSize : 25));
        // 25, 50, 100, 250, 500

        return filter;
    }

    public List<String> generateListingFields(Headers headers, List<String> requestFields, List<Map<String, String>> sorting, Integer convertTimezoneStatus){

        List<String> fields = new ArrayList<>();
        List<String> fieldGenerated = new ArrayList<>();

        // Default Field
        fields = listingDefaultFields(headers);

        if(requestFields != null) {

            if (requestFields.size() == 1 && requestFields.get(0).equals("*")) {

                fields = listingAllFields(headers);

            } else {

                if(sorting != null) {

                    // Merge requestFields + sortingField
                    for (Map<String, String> stringStringMap : sorting) {

                        requestFields.add(stringStringMap.get("field"));
                    }
                }

                // Add required fields
                for (String requestField : requestFields) {

                    switch (requestField) {
                        case "appSystemModule":
                            fields.add("cpnsm.company_system_module_id");
                            fields.add("COALESCE(cpnsmt.module_title, cpnsm.module_title) as module_title_lang");
                            break;

                        case "activeStatus":
                            fields.add("(" +
                                    "   case " +
                                    "       when csa.active_at <= now() and (csa.expire_at > now() or csa.expire_at is null) " +
                                    "           then 1 " +
                                    "       else 0" +
                                    "   end" +
                                    ") as active_status");
                            break;

                        case "enableStatus":
                            fields.add("csa.enable_status");
                            break;

                        case "activeAt":
                            fields.add("csa.active_at");
                            break;

                        case "expireAt":
                            fields.add("csa.expire_at");
                            break;

                        case "createdInfo":
                            fields.add("(csa.created_by) as csa_created_by");
                            fields.add("(csacrb.username) as csa_created_by_username");
                            fields.add("(csacrb.full_name) as csa_created_by_full_name");
                            if (convertTimezoneStatus == 1) {
                                fields.add("(to_char((csa.created_at at time zone 'utc' at time zone '" + headers.getTimezone() + "'), 'YYYY-MM-DD HH24:MI:SS')) as csa_created_at");
                            }
                            else {
                                fields.add("(csa.created_at) as csa_created_at");
                            }
                            break;

                        case "createdBy":
                            fields.add("(csa.created_by) as csa_created_by");
                            fields.add("(csacrb.username) as csa_created_by_username");
                            fields.add("(csacrb.full_name) as csa_created_by_full_name");
                            break;

                        case "createdAt":

                            if (convertTimezoneStatus == 1) {
                                fields.add("(to_char((csa.created_at at time zone 'utc' at time zone '" + headers.getTimezone() + "'), 'YYYY-MM-DD HH24:MI:SS')) as csa_created_at");
                            }
                            else {
                                fields.add("(csa.created_at) as csa_created_at");
                            }
                            break;

                        case "updatedInfo":
                            fields.add("(csa.updated_by) as csa_updated_by");
                            fields.add("(csapb.username) as csa_updated_by_username");
                            fields.add("(csapb.full_name) as csa_updated_by_full_name");
                            fields.add("(csa.updated_at) as csa_updated_at");
                            break;

                        case "updatedBy":
                            fields.add("(csa.updated_by) as csa_updated_by");
                            fields.add("(csapb.username) as csa_updated_by_username");
                            fields.add("(csapb.full_name) as csa_updated_by_full_name");
                            break;

                        case "updatedAt":
                            fields.add("(csa.updated_at) as csa_updated_at");
                            break;

                        default:
                            break;
                    }
                }
            }
        }

        // Unique fields
        return new ArrayList<>(new HashSet<>(fields));
    }

    public List<Map<String, String>> generateListingSorting(List<Map<String, String>> sorting){

        List<Map<String, String>> sortFields = new ArrayList<>();

        if(sorting != null) {

            for (Map<String, String> sort : sorting) {

                switch (sort.get("field")) {

                    case "appSystemModule":
                        sort.put("field", "module_title_lang");
                        sortFields.add(sort);
                        break;

                    case "systemAuthorityCode":
                        sort.put("field", "sau.system_authority_code");
                        sortFields.add(sort);
                        break;

                    case "authorityTitle":
                        sort.put("field", "authority_title_lang");
                        sortFields.add(sort);
                        break;

                    case "createdBy":
                        sort.put("field", "csa.created_by");
                        sortFields.add(sort);
                        break;

                    case "createdAt":
                        sort.put("field", "csa.created_at");
                        sortFields.add(sort);
                        break;

                    case "updatedBy":
                        sort.put("field", "csa.updated_by");
                        sortFields.add(sort);
                        break;

                    case "updatedAt":
                        sort.put("field", "csa.updated_at");
                        sortFields.add(sort);
                        break;

                    default:
                        break;
                }
            }
        }

        return sortFields;
    }

    public AppSystemAuthority appSystemAuthorityCreateDtoToAppSystemAuthority(AppSystemAuthorityCreateDto createDto){

        return appSystemAuthorityMapStruct.appSystemAuthorityCreateDtoToAppSystemAuthority(createDto);
    }

    public AppSystemAuthority appSystemAuthorityUpdateDtoToAppSystemAuthority(AppSystemAuthorityUpdateDto updateDto){

        AppSystemAuthority appSystemAuthority = appSystemAuthorityMapStruct.appSystemAuthorityUpdateDtoToAppSystemAuthority(updateDto);
        appSystemAuthority.setAppSystemAuthorityPlatforms(appSystemAuthority.getAppSystemAuthorityPlatforms() != null ? appSystemAuthority.getAppSystemAuthorityPlatforms() : new ArrayList<>());
        appSystemAuthority.setDeletedAppSystemAuthorityPlatformIds(appSystemAuthority.getDeletedAppSystemAuthorityPlatformIds() != null ? appSystemAuthority.getDeletedAppSystemAuthorityPlatformIds() : new ArrayList<>());
        return appSystemAuthority;
    }

    public SQL userAuthSystemRoleAuthoritySql(Headers headers){

        SQL authoritySql = new SQL();

        authoritySql.FROM("user_auth_system_role as uasr");

        authoritySql.JOIN("company_system_role_authority as csra on csra.company_system_role_id = uasr.company_system_role_id");

        authoritySql.WHERE("uasr.user_auth_id" + appUtil.uuidToStringWithQuote(headers.getOperatedBy().getUserAuthId()));

        authoritySql.AND();
        authoritySql.WHERE("uasr.enable_status = 1", "uasr.deleted_status = 0");

        authoritySql.AND();
        authoritySql.WHERE("(uasr.active_at <= now() and (uasr.expire_at > now() or uasr.expire_at is null))");

        authoritySql.AND();
        authoritySql.WHERE("csra.enable_status = 1", "csra.deleted_status = 0");

        authoritySql.AND();
        authoritySql.WHERE("(csra.active_at <= now() and (csra.expire_at > now() or csra.expire_at is null))");

        authoritySql.SELECT("csra.company_system_authority_id");



        SQL extendSql = new SQL();

        extendSql.FROM("user_auth_system_role_authority_extend as uasrae");

        extendSql.WHERE("uasrae.user_auth_id" + appUtil.uuidToStringWithQuote(headers.getOperatedBy().getUserAuthId()));

        extendSql.AND();
        extendSql.WHERE("uasrae.enable_status = 1", "uasrae.deleted_status = 0");

        extendSql.AND();
        extendSql.WHERE("(uasrae.active_at <= now() and (uasrae.expire_at > now() or uasrae.expire_at is null))");

        extendSql.SELECT("uasrae.company_system_authority_id");

        SQL sql = new SQL();

        sql.FROM("((" + authoritySql + ") UNION (" + extendSql + ")) as authority");

        sql.SELECT("authority.company_system_authority_id");

        sql.GROUP_BY("authority.company_system_authority_id");

        return sql;
    }

//    public void createValidation(Headers headers, CompanyMobileRoleCreateDto createDto){
//
//        boolean errStatus = false;
//        HttpStatusCode errCode = null;
//        String errMessage = "";
//
//        // CHECK COMPANY MOBILE ROLE CODE FORMAT
//
//        // CHECK COMPANY MOBILE ROLE CODE EXIST
//        CompanyMobileRole companyMobileRole = companyMobileRoleRepository.findByCompanyMobileRoleCode(createDto.companyMobileRoleCode().trim());
//
//        if(!errStatus && companyMobileRole != null){
//
//            errStatus = true;
//            errCode = HttpStatus.BAD_REQUEST;
//            errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "ROLE_CODE_ALREADY_EXIST") + " :(" + createDto.companyMobileRoleCode() + ").";
//        }
//
//        if (createDto.companyMobileRoleSections() != null && !createDto.companyMobileRoleSections().isEmpty()) {
//
//            List<String> companyMobileRoleCodes = new ArrayList<>();
//
//            for (CompanyMobileRoleSectionSaveDto companyMobileRoleSectionDto : createDto.companyMobileRoleSections()) {
//
//                // VERIFY COMPANY MOBILE ROLE SECTION CODE
//                if (companyMobileRoleSectionDto.companyMobileRoleSectionCode() != null) {
//
//                    CompanyMobileRoleSection companyMobileRoleSection = companyMobileRoleSectionRepository.findByCompanyMobileRoleSectionCode(companyMobileRoleSectionDto.companyMobileRoleSectionCode());
//
//                    if (!errStatus && companyMobileRoleSection != null) {
//
//                        errStatus = true;
//                        errCode = HttpStatus.BAD_REQUEST;
//                        errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "COMPANY_MOBILE_ROLE_SECTION_CODE_ALREADY_EXIST") + " :(" + companyMobileRoleSectionDto.companyMobileRoleSectionCode() + ").";
//                    }
//                }
//                else {
//
//                    errStatus = true;
//                    errCode = HttpStatus.BAD_REQUEST;
//                    errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "COMPANY_MOBILE_ROLE_SECTION_CODE_REQUIRED");
//                }
//
//                // CHECK COMPANY SYSTEM AUTHORITY EXIST OR NOT
//                if (!errStatus && companyMobileRoleSectionDto.companyMobileRoleAuthorities() != null) {
//
//                    for (CompanyMobileRoleAuthoritySaveDto authority : companyMobileRoleSectionDto.companyMobileRoleAuthorities()) {
//
//                        if (!errStatus && authority.appSystemAuthorityId() != null ) {
//
//                            AppSystemAuthority appSystemAuthorityDB = appSystemAuthorityRepository.findByAppSystemAuthorityId(authority.appSystemAuthorityId());
//
//                            if (!errStatus && appSystemAuthorityDB == null) {
//
//                                errStatus = true;
//                                errCode = HttpStatus.BAD_REQUEST;
//                                errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "COMPANY_SYSTEM_AUTHORITY_ID_NOT_FOUND") + " :(" + authority.appSystemAuthorityId() + ").";
//                            }
//                        }
//                    }
//                }
//            }
//        }
//
//        if(errStatus){
//
//            throw new ResponseStatusException(errCode, errMessage);
//        }
//    }
//
    public void updateValidation(Headers headers, AppSystemAuthorityUpdateDto updateDto){

        boolean errStatus = false;
        HttpStatusCode errCode = null;
        String errMessage = "";

        AppSystemAuthority appSystemAuthority = appSystemAuthorityRepository.findByAppSystemAuthorityId(updateDto.appSystemAuthorityId());

        // CHECK COMPANY SYSTEM AUTHORITY PLATFORM ID EXIST OR NOT
        if(!errStatus && appSystemAuthority == null) {

            errStatus = true;
            errCode = HttpStatus.NOT_FOUND;
            errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "COMPANY_SYSTEM_AUTHORITY_ID_NOT_FOUND") + " :(" + updateDto.appSystemAuthorityId() + ").";
        }

        // CHECK COMPANY SYSTEM AUTHORITY PLATFORM ID IS VALID
        if (updateDto.appSystemAuthorityPlatforms() != null && !updateDto.appSystemAuthorityPlatforms().isEmpty()) {

            List<String> authorityPlatformCodes = new ArrayList<>();

            for (AppSystemAuthorityPlatformSaveDto appSystemAuthorityPlatformSaveDto : updateDto.appSystemAuthorityPlatforms()) {

                if (!errStatus && appSystemAuthorityPlatformSaveDto.appSystemAuthorityPlatformId() != null) {

                    // CHECK COMPANY SYSTEM AUTHORITY PLATFORM ID EXIST OR NOT
                    AppSystemAuthorityPlatform appSystemAuthorityPlatform = appSystemAuthorityPlatformRepository.findByAppSystemAuthorityPlatformId(appSystemAuthorityPlatformSaveDto.appSystemAuthorityPlatformId());

                    if (!errStatus && appSystemAuthorityPlatform == null) {
                        errStatus = true;
                        errCode = HttpStatus.BAD_REQUEST;
                        errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "COMPANY_SYSTEM_AUTHORITY_PLATFORM_ID_NOT_FOUND") + " :(" + appSystemAuthorityPlatformSaveDto.appSystemAuthorityPlatformId() + ").";
                    }
                }

                // REQUIRED AUTHORITY PLATFORM CODE REQUIRE
                if (!errStatus && appSystemAuthorityPlatformSaveDto.authorityPlatformCode().isBlank()){

                    errStatus = true;
                    errCode = HttpStatus.BAD_REQUEST;
                    errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "AUTHORITY_PLATFORM_CODE_REQUIRED");
                }

                // CHECK DUPLICATE AUTHORITY PLATFORM CODE
                if (!errStatus && authorityPlatformCodes.contains(appSystemAuthorityPlatformSaveDto.authorityPlatformCode())){

                    errStatus = true;
                    errCode = HttpStatus.BAD_REQUEST;
                    errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "DUPLICATE_AUTHORITY_PLATFORM_CODE") + ":(" + appSystemAuthorityPlatformSaveDto.authorityPlatformCode() + "). ";
                }
                authorityPlatformCodes.add(appSystemAuthorityPlatformSaveDto.authorityPlatformCode());

                // CHECK AUTHORITY PLATFORM CODE VALID
                if (!errStatus && !validAuthorityPlatformCodes().contains(appSystemAuthorityPlatformSaveDto.authorityPlatformCode())){
                    errStatus = true;
                    errCode = HttpStatus.BAD_REQUEST;
                    errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "INVALID_AUTHORITY_PLATFORM_CODE") + ":(" + appSystemAuthorityPlatformSaveDto.authorityPlatformCode() + "). ";
                }
            }
        }

        // VERIFY DELETED COMPANY SYSTEM AUTHORITY PLATFORM ID
        if (!errStatus && updateDto.deletedAppSystemAuthorityPlatformIds() != null && !updateDto.deletedAppSystemAuthorityPlatformIds().isEmpty()){

            for (UUID deletedAppSystemAuthorityPlatformId : updateDto.deletedAppSystemAuthorityPlatformIds()) {

                AppSystemAuthorityPlatform appSystemAuthorityPlatform = appSystemAuthorityPlatformRepository.findByAppSystemAuthorityPlatformId(deletedAppSystemAuthorityPlatformId);

                if (appSystemAuthorityPlatform != null) {

                    if (!errStatus && appSystemAuthority.getAppSystemAuthorityId() != appSystemAuthorityPlatform.getAppSystemAuthority().getAppSystemAuthorityId()) {

                        errStatus = true;
                        errCode = HttpStatus.BAD_REQUEST;
                        errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "DELETED_COMPANY_SYSTEM_AUTHORITY_PLATFORM_ID_IS_NOT_UNDER_THIS_COMPANY_SYSTEM_AUTHORITY") + " :(" + deletedAppSystemAuthorityPlatformId + ").";
                    }
                }
            }
        }

        if (errStatus){
            throw new ResponseStatusException(errCode, errMessage);
        }
    }

    public AppSystemAuthority data(Headers headers, AppSystemAuthority appSystemAuthority, Integer updateStatus){

        AppSystemAuthority data = null;

        if (updateStatus == 1) {

            data = appSystemAuthorityRepository.findByAppSystemAuthorityId(appSystemAuthority.getAppSystemAuthorityId());

            data.setAuthorityTitle(appSystemAuthority.getAuthorityTitle().strAccept(100));

            data.setActiveAt(appSystemAuthority.getActiveAt() != null ? appUtil.localDateTimeToUTC(headers.getTimezone(), appSystemAuthority.getActiveAt()) : data.getActiveAt());
            data.setExpireAt(appSystemAuthority.getExpireAt() != null ? appUtil.localDateTimeToUTC(headers.getTimezone(), appSystemAuthority.getExpireAt()) : null);

            data.setOperationStatus(1);
            data.setVisibleStatus(1);
            data.setEnableStatus(appSystemAuthority.getEnableStatus() != null ? appSystemAuthority.getEnableStatus() : 0);
            data.setDeletedStatus(0);

            // COMPANY SYSTEM AUTHORITY PLATFORM DATA
            List<UUID> deletedAppSystemAuthorityPlatformIds = appSystemAuthority.getDeletedAppSystemAuthorityPlatformIds() != null ? appUtil.excludeUUIDBlank(appSystemAuthority.getDeletedAppSystemAuthorityPlatformIds()) : new ArrayList<>();

            List<AppSystemAuthorityPlatform> appSystemAuthorityPlatforms = appSystemAuthority.getAppSystemAuthorityPlatforms() != null ? appSystemAuthority.getAppSystemAuthorityPlatforms() : new ArrayList<>();

            for (AppSystemAuthorityPlatform appSystemAuthorityPlatform : appSystemAuthorityPlatforms){

                if (appSystemAuthority.getAppSystemAuthorityId() != null) {

                    AppSystemAuthorityPlatform appSystemAuthorityPlatformExist = appSystemAuthorityPlatformRepository.findAppSystemAuthorityExist(appSystemAuthority.getAppSystemAuthorityId(), appSystemAuthorityPlatform.getAuthorityPlatformCode());

                    // REPLACE COMPANY SYSTEM AUTHORITY PLATFORM ID IF ALREADY EXIST
                    if (appSystemAuthorityPlatformExist != null){
                        if (appSystemAuthorityPlatform.getAppSystemAuthorityPlatformId() == null){
                            appSystemAuthorityPlatform.setAppSystemAuthorityPlatformId(appSystemAuthorityPlatformExist.getAppSystemAuthorityPlatformId());
                        }
                    }

                    // REMOVE DELETED COMPANY SYSTEM AUTHORITY PLATFORM ID IF EXIST IN COMPANY SYSTEM AUTHORITY PLATFORMS
                    boolean deleteExist = false;
                    for (UUID deletedAppSystemAuthorityPlatformId : deletedAppSystemAuthorityPlatformIds) {

                        if (deletedAppSystemAuthorityPlatformId.equals(appSystemAuthorityPlatform.getAppSystemAuthorityPlatformId())) {

                            deleteExist = true;
                            break;

                        }
                    }

                    if (deleteExist) {

                        deletedAppSystemAuthorityPlatformIds = appUtil.removeArrayElement(deletedAppSystemAuthorityPlatformIds, appSystemAuthorityPlatform.getAppSystemAuthorityPlatformId());
                    }
                }
                else {
                    appSystemAuthorityPlatform.setAppSystemAuthorityPlatformId(null);
                }

                appSystemAuthorityPlatform.setAuthorityPlatformCode(appSystemAuthorityPlatform.getAuthorityPlatformCode().strAccept(36));
                appSystemAuthorityPlatform.setIcon(appSystemAuthorityPlatform.getIcon());
                appSystemAuthorityPlatform.setIconUrl(appSystemAuthorityPlatform.getIconUrl());
                appSystemAuthorityPlatform.setImage(appSystemAuthorityPlatform.getImage());
                appSystemAuthorityPlatform.setImageUrl(appSystemAuthorityPlatform.getImageUrl());
                appSystemAuthorityPlatform.setTitle(appSystemAuthorityPlatform.getTitle().strAccept(100));
                appSystemAuthorityPlatform.setSubtitle(appSystemAuthorityPlatform.getSubtitle().strAccept(100));
                appSystemAuthorityPlatform.setFunctionCode(appSystemAuthorityPlatform.getFunctionCode().strAccept(36));
                appSystemAuthorityPlatform.setFunctionData(appSystemAuthorityPlatform.getFunctionData());

                appSystemAuthorityPlatform.setActiveAt(appUtil.localDateTimeToUTC(headers.getTimezone(), appSystemAuthorityPlatform.getActiveAt()));
                appSystemAuthorityPlatform.setExpireAt(appSystemAuthorityPlatform.getExpireAt() != null ? appUtil.localDateTimeToUTC(headers.getTimezone(), appSystemAuthorityPlatform.getExpireAt()) : null);

            }

            data.setAppSystemAuthorityPlatforms(appSystemAuthorityPlatforms);
            data.setDeletedAppSystemAuthorityPlatformIds(deletedAppSystemAuthorityPlatformIds);

            data.setUpdatedBy(headers.getOperatedBy());
            data.setUpdatedAt(headers.getOperatedAt());

        }

        return data;
    }
}
