package com.backend.innfrapulseapi.feature.systemRole.util;

import com.backend.innfrapulseapi.feature.appSystemAuthority.model.AppSystemAuthority;
import com.backend.innfrapulseapi.feature.appSystemAuthority.repository.AppSystemAuthorityRepository;
import com.backend.innfrapulseapi.feature.systemRole.model.*;
import com.backend.innfrapulseapi.feature.systemRole.repository.SystemRoleRepository;
import com.backend.innfrapulseapi.feature.systemRoleAuthority.model.SystemRoleAuthority;
import com.backend.innfrapulseapi.feature.systemRoleAuthority.model.SystemRoleAuthoritySaveDto;
import com.backend.innfrapulseapi.feature.systemRoleAuthority.repository.SystemRoleAuthorityRepository;
import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.extension.Extension;
import com.backend.innfrapulseapi.util.AppUtil;
import com.backend.innfrapulseapi.util.MsgLocaleUtil;
import lombok.RequiredArgsConstructor;
import lombok.experimental.ExtensionMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Component
@RequiredArgsConstructor
@ExtensionMethod({Extension.class})
public class SystemRoleUtil {

    private final AppUtil appUtil;
    private final MsgLocaleUtil msgLocaleUtil;
    private final SystemRoleRepository systemRoleRepository;
    private final SystemRoleAuthorityRepository systemRoleAuthorityRepository;
    private final AppSystemAuthorityRepository appSystemAuthorityRepository;
    private final SystemRoleMapStruct systemRoleMapStruct;

//    <<<<<< LISTING_DEFAULT_FIELDS >>>>>>
    private List<String> listingDefaultFields(Headers headers) {

        List<String> fields = new ArrayList<>();

        // Listing Default Fields
        fields.add("csr.company_system_role_id");
        fields.add("csr.company_system_role_code");
        fields.add("COALESCE(csrt.role_title, csr.role_title) as role_title_lang");

        return fields;
    }

//    <<<<<< LISTING_ALL_FIELDS >>>>>>
    private List<String> listingAllFields(Headers headers) {

        List<String> fields = listingDefaultFields(headers);

        fields.add("(" +
                "   case " +
                "       when csr.active_at <= now() and (csr.expire_at > now() or csr.expire_at is null) " +
                "           then 1 " +
                "       else 0" +
                "   end" +
                ") as active_status");

        fields.add("csr.enable_status");
        fields.add("csr.active_at");
        fields.add("csr.expire_at");

        fields.add("(csr.created_by) as csr_created_by");
        fields.add("(csr.created_at) as csr_created_at");

        fields.add("(csr.updated_by) as csr_updated_by");
        fields.add("(csr.updated_at) as csr_updated_at");

        return fields;
    }

//    <<<<<< GENERATE_LISTING_FILTER >>>>>>
    public Map<String, Object> generateListingFilter(Headers headers, Integer pageNum, Integer pageSize,
                                                     boolean isAllRecord, SystemRoleFilterDto filterDto) {

        Map<String, Object> filter = new LinkedHashMap<>();
        filter.put("search", filterDto != null ? filterDto.search() : null);
        filter.put("excludeSystemRoleIds", filterDto != null && filterDto.excludeSystemRoleIds() != null ? filterDto.excludeSystemRoleIds() : new ArrayList<>());
        filter.put("roleTitle", filterDto != null ? filterDto.roleTitle() : null);
        filter.put("systemRoleCodes", filterDto != null ? filterDto.systemRoleCodes() : new ArrayList<>());
        filter.put("activeStatus", filterDto != null ? filterDto.activeStatus() : null);
        filter.put("enableStatus", filterDto != null ? filterDto.enableStatus() : null);

        filter.put("pageNum", pageNum != null && pageNum > 0 ? pageNum : 1);
        filter.put("pageSize",
                isAllRecord ? 0 : (pageSize != null && (pageSize > 0 && pageSize < 501) ? pageSize : 25));
        // 25, 50, 100, 250, 500

        return filter;
    }

//    <<<<<< GENERATE_LISTING_FIELDS >>>>>>
    public List<String> generateListingFields(Headers headers, List<String> requestFields,
                                              List<Map<String, String>> sorting) {


//        <<<<<< DEFAULT_FIELDS >>>>>>
        List<String> fields = listingDefaultFields(headers);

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

                // <<<<<< ADD_REQUIRED_FIELDS >>>>>>
                for (String requestField : requestFields) {

                    switch (requestField) {

                        case "activeStatus":
                            fields.add("(" +
                                    "   case " +
                                    "       when csr.active_at <= now() and (csr.expire_at > now() or csr.expire_at is null) " +
                                    "           then 1 " +
                                    "       else 0" +
                                    "   end" +
                                    ") as active_status");
                            break;

                        case "enableStatus":
                            fields.add("csr.enable_status");
                            break;

                        case "activeAt":
                            fields.add("csr.active_at");
                            break;

                        case "expireAt":
                            fields.add("csr.expire_at");
                            break;

                        case "createdInfo":
                            fields.add("(csr.created_by) as csr_created_by");
                            fields.add("(csr.created_at) as csr_created_at");

                        case "createdBy":
                            fields.add("(csr.created_by) as csr_created_by");
                            break;

                        case "createdAt":
                            fields.add("(csr.created_at)  as csr_created_at");
                            break;

                        case "updatedInfo":
                            fields.add("(csr.updated_by) as csr_updated_by");
                            fields.add("(csr.updated_at) as csr_updated_at");
                            break;

                        case "updatedBy":
                            fields.add("(csr.updated_by) as csr_updated_by");
                            break;

                        case "updatedAt":
                            fields.add("(csr.updated_at) as csr_updated_at");
                            break;

                        default:
                            break;
                    }
                }
            }
        }
//        <<<<<< UNIQUE_FIELDS >>>>>>
        return new ArrayList<>(new HashSet<>(fields));
    }

//    <<<<<< GENERATE_SORTING_FIELDS >>>>>>
    public List<Map<String, String>> generateListingSorting(List<Map<String, String>> sorting) {

        List<Map<String, String>> sortFields = new ArrayList<>();

        if (sorting != null) {

            for (Map<String, String> sort : sorting) {

                switch (sort.get("field")) {

                    case "systemRoleCode":
                        sort.put("field", "csr.company_system_role_code");
                        sortFields.add(sort);
                        break;

                    case "roleTitle":
                        sort.put("field", "csr.role_title");
                        sortFields.add(sort);
                        break;

                    case "createdBy":
                        sort.put("field", "csr.created_by");
                        sortFields.add(sort);
                        break;

                    case "createdAt":
                        sort.put("field", "csr.created_at");
                        sortFields.add(sort);
                        break;

                    case "updatedBy":
                        sort.put("field", "csr.updated_by");
                        sortFields.add(sort);
                        break;

                    case "updatedAt":
                        sort.put("field", "csr.updated_at");
                        sortFields.add(sort);
                        break;

                    default:
                        break;
                }
            }
        }

        return sortFields;
    }

//    <<<<<< CREATE_VALIDATION >>>>>>
    public void createValidation(Headers headers, SystemRoleCreateDto createDto) {

        boolean errStatus = false;
        HttpStatusCode errCode = null;
        String errMessage = "";

        // ROLE CODE FORMAT

        // CHECK ROLE CODE EXIST
        SystemRole systemRole = systemRoleRepository.findBySystemRoleCode(createDto.systemRoleCode().trim());

        if(!errStatus && systemRole != null){

            errStatus = true;
            errCode = HttpStatus.BAD_REQUEST;
            errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "ROLE_CODE_ALREADY_EXIST") + " :(" + createDto.systemRoleCode() + ").";
        }

        // CHECK COMPANY SYSTEM AUTHORITY ID VALID
        if (createDto.systemRoleAuthorities() != null && !createDto.systemRoleAuthorities().isEmpty()) {
            for (SystemRoleAuthoritySaveDto appSystemAuthorityDto : createDto.systemRoleAuthorities()) {

                if (!errStatus && appSystemAuthorityDto.appSystemAuthorityId() == null) {

                    errStatus = true;
                    errCode = HttpStatus.BAD_REQUEST;
                    errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "COMPANY_SYSTEM_AUTHORITY_ID_REQUIRED");
                }

                AppSystemAuthority appSystemAuthority = appSystemAuthorityRepository.findByAppSystemAuthorityIdActive(appSystemAuthorityDto.appSystemAuthorityId());

                if (!errStatus && appSystemAuthority == null) {

                    errStatus = true;
                    errCode = HttpStatus.BAD_REQUEST;
                    errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "AUTHORITY_ID_NOT_FOUND") + " :(" + appSystemAuthorityDto.appSystemAuthorityId() + ").";

                }
            }
        }

        if(errStatus){

            throw new ResponseStatusException(errCode, errMessage);
        }

    }

    public void updateValidation(Headers headers, SystemRoleUpdateDto updateDto) {

        boolean errStatus = false;
        HttpStatusCode errCode = null;
        String errMessage = "";

        SystemRole systemRole = systemRoleRepository.findBySystemRoleId(updateDto.systemRoleId());

        // CHECK COMPANY SYSTEM ROLE ID
        if(!errStatus && systemRole == null){

            errStatus = true;
            errCode = HttpStatus.NOT_FOUND;
            errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "COMPANY_SYSTEM_ROLE_ID_NOT_FOUND") + " :(" + updateDto.systemRoleId() + ").";
        }

        // CHECK COMPANY SYSTEM ROLE CODE EXIST
        SystemRole systemRoleExist = systemRoleRepository.findBySystemRoleCode(updateDto.systemRoleCode(), updateDto.systemRoleId());

        if(!errStatus && systemRoleExist != null){

            errStatus = true;
            errCode = HttpStatus.BAD_REQUEST;
            errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "COMPANY_SYSTEM_ROLE_CODE_ALREADY_EXIST") + " :(" + updateDto.systemRoleCode() + ").";
        }

        // CHECK COMPANY SYSTEM AUTHORITY ID VALID
        if (updateDto.systemRoleAuthorities() != null && !updateDto.systemRoleAuthorities().isEmpty()) {

            for (SystemRoleAuthoritySaveDto systemRoleAuthorityDto : updateDto.systemRoleAuthorities()) {

                if (!errStatus && systemRoleAuthorityDto.appSystemAuthorityId() == null) {

                    errStatus = true;
                    errCode = HttpStatus.BAD_REQUEST;
                    errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "COMPANY_SYSTEM_AUTHORITY_ID_REQUIRED");
                }

                AppSystemAuthority appSystemAuthority = appSystemAuthorityRepository.findByAppSystemAuthorityIdActive(systemRoleAuthorityDto.appSystemAuthorityId());

                if (!errStatus && appSystemAuthority == null) {

                    errStatus = true;
                    errCode = HttpStatus.BAD_REQUEST;
                    errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "AUTHORITY_ID_NOT_FOUND") + " :(" + systemRoleAuthorityDto.appSystemAuthorityId() + ").";

                }

                // VERIFY COMPANY SYSTEM ROLE AND COMPANY SYSTEM ROLE AUTHORITY
                if (systemRoleAuthorityDto.systemRoleAuthorityId() != null) {

                    SystemRoleAuthority systemRoleAuthority = systemRoleAuthorityRepository.findBySystemRoleAuthorityId(systemRoleAuthorityDto.systemRoleAuthorityId());

                    if (systemRoleAuthority != null) {

                        if (!errStatus && systemRole.getSystemRoleId() != systemRoleAuthority.getSystemRole().getSystemRoleId()) {

                            errStatus = true;
                            errCode = HttpStatus.BAD_REQUEST;
                            errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "COMPANY_SYSTEM_ROLE_AUTHORITY_ID_IS_NOT_UNDER_THIS_COMPANY_SYSTEM_ROLE") + " :(" + systemRoleAuthorityDto.systemRoleAuthorityId() + ").";

                        }

                    }
                    else {

                        errStatus = true;
                        errCode = HttpStatus.BAD_REQUEST;
                        errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "COMPANY_SYSTEM_ROLE_AUTHORITY_ID_IS_NOT_FOUND") + " :(" + systemRoleAuthorityDto.systemRoleAuthorityId() + ").";
                    }

                }
            }
        }

        // VERIFY COMPANY SYSTEM ROLE AUTHORITY DELETE
        if (updateDto.deletedSystemRoleAuthorityIds() != null && !updateDto.deletedSystemRoleAuthorityIds().isEmpty()){

            for (UUID deletedSystemRoleAuthorityId : updateDto.deletedSystemRoleAuthorityIds()){

                SystemRoleAuthority systemRoleAuthority = systemRoleAuthorityRepository.findBySystemRoleAuthorityId(deletedSystemRoleAuthorityId);

                if (systemRoleAuthority != null) {

                    if (!errStatus && systemRole.getSystemRoleId() != systemRoleAuthority.getSystemRole().getSystemRoleId()) {

                        errStatus = true;
                        errCode = HttpStatus.BAD_REQUEST;
                        errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "DELETED_COMPANY_SYSTEM_ROLE_AUTHORITY_ID_IS_NOT_UNDER_THIS_COMPANY_SYSTEM_ROLE") + " :(" + deletedSystemRoleAuthorityId + ").";

                    }

                }

            }

        }

        if (errStatus){
            throw new ResponseStatusException(errCode, errMessage);
        }
    }

    public SystemRole systemRoleCreateDtoToSystemRole(SystemRoleCreateDto createDto){

        SystemRole systemRole = systemRoleMapStruct.systemRoleCreateDtoToSystemRole(createDto);
        systemRole.setSystemRoleAuthorities(systemRole.getSystemRoleAuthorities() != null ? systemRole.getSystemRoleAuthorities() : new ArrayList<>());
        systemRole.setDeletedSystemRoleAuthorityIds(systemRole.getDeletedSystemRoleAuthorityIds() != null ? systemRole.getDeletedSystemRoleAuthorityIds() : new ArrayList<>());
        return systemRole;
    }
    public SystemRole systemRoleUpdateDtoToSystemRole(SystemRoleUpdateDto updateDto){

        SystemRole systemRole = systemRoleMapStruct.systemRoleUpdateDtoToSystemRole(updateDto);
        systemRole.setSystemRoleAuthorities(systemRole.getSystemRoleAuthorities() != null ? systemRole.getSystemRoleAuthorities() : new ArrayList<>());
        systemRole.setDeletedSystemRoleAuthorityIds(systemRole.getDeletedSystemRoleAuthorityIds() != null ? systemRole.getDeletedSystemRoleAuthorityIds() : new ArrayList<>());
        return systemRole;
    }

    public SystemRole data(Headers headers, SystemRole systemRole, Integer updateStatus) {

        SystemRole data;
        if (updateStatus == 0) {

            data = new SystemRole();
            data.setSystemRoleCode(systemRole.getSystemRoleCode().strAccept(36));
            data.setCreatedBy(headers.getOperatedBy());
            data.setCreatedAt(headers.getOperatedAt());
        } else {

            data = systemRoleRepository.findBySystemRoleId(systemRole.getSystemRoleId());
            data.setUpdatedBy(headers.getOperatedBy());
            data.setUpdatedAt(headers.getOperatedAt());
        }

        data.setRoleTitle(systemRole.getRoleTitle().strAccept(100));

        data.setActiveAt(systemRole.getActiveAt() != null ? appUtil.localDateTimeToUTC(headers.getTimezone(), systemRole.getActiveAt()) : data.getActiveAt());
        data.setExpireAt(systemRole.getExpireAt() != null ? appUtil.localDateTimeToUTC(headers.getTimezone(), systemRole.getExpireAt()) : null);

        data.setOperationStatus(1);
        data.setVisibleStatus(1);
        data.setEnableStatus(systemRole.getEnableStatus() != null ? systemRole.getEnableStatus() : 0);
        data.setDeletedStatus(0);


        // COMPANY SYSTEM ROLE AUTHORITY DATA
        List<UUID> deletedSystemRoleAuthorityIds = systemRole.getDeletedSystemRoleAuthorityIds() != null ? appUtil.excludeUUIDBlank(systemRole.getDeletedSystemRoleAuthorityIds()) : new ArrayList<>();

        List<SystemRoleAuthority> systemRoleAuthorities = systemRole.getSystemRoleAuthorities() != null ? systemRole.getSystemRoleAuthorities() : new ArrayList<>();

        // REMOVE COMPANY SYSTEM ROLE AUTHORITY DUPLICATE VALUE
        List<SystemRoleAuthority> newSystemRoleAuthorities = new ArrayList<>();

        for (SystemRoleAuthority systemRoleAuthority : systemRoleAuthorities) {

            boolean isExist = false;

            for (int j = 0; j <= newSystemRoleAuthorities.size() - 1; j++) {

                if (newSystemRoleAuthorities.get(j).getAppSystemAuthority().getAppSystemAuthorityId().equals(systemRoleAuthority.getAppSystemAuthority().getAppSystemAuthorityId())) {
                    isExist = true;
                    break;
                }
            }
            if (!isExist) {
                newSystemRoleAuthorities.add(systemRoleAuthority);
            }
        }
        systemRoleAuthorities = newSystemRoleAuthorities;


        for (SystemRoleAuthority systemRoleAuthority : systemRoleAuthorities){

            if (systemRole.getSystemRoleId() != null){

                SystemRoleAuthority appSystemAuthorityExist = systemRoleAuthorityRepository.findAppSystemAuthorityExistInSystemRole(systemRole.getSystemRoleId(), systemRoleAuthority.getAppSystemAuthority().getAppSystemAuthorityId());

                // REPLACE COMPANY SYSTEM ROLE AUTHORITY ID IF COMPANY SYSTEM AUTHORITY ID ALREADY EXIST
                if (appSystemAuthorityExist != null){

                    if (systemRoleAuthority.getSystemRoleAuthorityId() == null){

                        systemRoleAuthority.setSystemRoleAuthorityId(appSystemAuthorityExist.getSystemRoleAuthorityId());

                    }

                    // REMOVE COMPANY SYSTEM ROLE AUTHORITY DELETED ARRAY IF IT EXIST IN COMPANY SYSTEM ROLE AUTHORITY LIST
                    boolean deleteExist = false;
                    for (UUID deletedSystemRoleAuthorityId : deletedSystemRoleAuthorityIds){

                        if (deletedSystemRoleAuthorityId.equals(systemRoleAuthority.getSystemRoleAuthorityId())){

                            deleteExist = true;
                            break;

                        }
                    }

                    if (deleteExist){

                        deletedSystemRoleAuthorityIds = appUtil.removeArrayElement(deletedSystemRoleAuthorityIds, systemRoleAuthority.getSystemRoleAuthorityId());

                    }

                }
            }
            else {

                systemRoleAuthority.setSystemRoleAuthorityId(null);

            }

            systemRoleAuthority.setActiveAt(appUtil.localDateTimeToUTC(headers.getTimezone(), systemRoleAuthority.getActiveAt()));
            systemRoleAuthority.setExpireAt( systemRoleAuthority.getExpireAt() != null ? appUtil.localDateTimeToUTC(headers.getTimezone(), systemRoleAuthority.getExpireAt()) : null);

        }

        data.setSystemRoleAuthorities(systemRoleAuthorities);
        data.setDeletedSystemRoleAuthorityIds(systemRole.getSystemRoleId() != null ? deletedSystemRoleAuthorityIds : new ArrayList<>());

        return data;
    }
}