package com.backend.innfrapulseapi.configuration;

import com.backend.innfrapulseapi.feature.userAuth.model.UserAuth;
import com.backend.innfrapulseapi.feature.userAuth.repository.UserAuthRepository;
import com.backend.innfrapulseapi.util.PasswordUtil;
import com.backend.innfrapulseapi.util.UUIDv7Util;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class AdminDataInitializer implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;
    private final UserAuthRepository userAuthRepository;
    private final PasswordUtil passwordUtil;

    @Value("${monitoring.admin.username:admin}")
    private String adminUsername;

    @Value("${monitoring.admin.password:Admin@123}")
    private String adminPassword;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        UUID adminUserId = ensureAdminUser();
        UUID sysModuleId = ensureSystemModule();
        UUID companySysModuleId = ensureCompanySystemModule(sysModuleId);
        ensureCoreAuthorities(sysModuleId, companySysModuleId);
        UUID superAdminRoleId = ensureSuperAdminRole();
        grantAllAuthoritiesToRole(superAdminRoleId);
        grantAllRolesToUser(adminUserId);
        log.info("Admin initialization complete for user '{}' (SUPER_ADMIN + all active roles/authorities)", adminUsername);
    }

    private UUID ensureAdminUser() {
        UserAuth existing = userAuthRepository.findByUsername(adminUsername);
        if (existing != null) {
            return existing.getUserAuthId();
        }
        UUID userId = UUIDv7Util.generate();
        String encodedPassword = passwordUtil.encode(adminPassword);
        jdbcTemplate.update(
                "INSERT INTO user_auth (" +
                        "user_auth_id, user_auth_code, account_number, staff_id, first_name, last_name, full_name, " +
                        "username, password, force_change_password, allow_change_password, " +
                        "active_at, operation_active_at, operation_status, visible_status, enable_status, deleted_status" +
                        ") VALUES (?, 'ADMIN', 'ADMIN-0001', 'ADMIN-0001', 'System', 'Administrator', 'System Administrator', " +
                        "?, ?, 0, 1, now(), now(), 1, 1, 1, 0)",
                userId, adminUsername, encodedPassword
        );
        return userId;
    }

    private UUID ensureSystemModule() {
        List<UUID> existing = jdbcTemplate.queryForList(
                "SELECT system_module_id FROM system_module WHERE system_module_code = 'SYS' AND deleted_status = 0 LIMIT 1",
                UUID.class
        );
        if (!existing.isEmpty()) {
            return existing.get(0);
        }
        UUID id = UUIDv7Util.generate();
        jdbcTemplate.update(
                "INSERT INTO system_module (system_module_id, system_module_code, module_title, active_at, operation_status, visible_status, enable_status, deleted_status) " +
                        "VALUES (?, 'SYS', 'System & Monitoring', now(), 1, 1, 1, 0)",
                id
        );
        return id;
    }

    private UUID ensureCompanySystemModule(UUID systemModuleId) {
        List<UUID> existing = jdbcTemplate.queryForList(
                "SELECT company_system_module_id FROM company_system_module WHERE system_module_id = ? AND deleted_status = 0 LIMIT 1",
                UUID.class, systemModuleId
        );
        if (!existing.isEmpty()) {
            return existing.get(0);
        }
        UUID id = UUIDv7Util.generate();
        jdbcTemplate.update(
                "INSERT INTO company_system_module (company_system_module_id, system_module_id, module_title, active_at, operation_status, visible_status, enable_status, deleted_status) " +
                        "VALUES (?, ?, 'System & Monitoring', now(), 1, 1, 1, 0)",
                id, systemModuleId
        );
        return id;
    }

    private void ensureCoreAuthorities(UUID systemModuleId, UUID companySystemModuleId) {
        List<String[]> authorities = List.of(
                new String[]{"LSTSSR", "List System Role"},
                new String[]{"VIWSSR", "View System Role"},
                new String[]{"DTLSSR", "Detail System Role"},
                new String[]{"SAVSSR", "Save System Role"},
                new String[]{"CRTSSR", "Create System Role"},
                new String[]{"UPDSSR", "Update System Role"},
                new String[]{"SRV_LIST", "List Servers"},
                new String[]{"SRV_CREATE", "Create Server"},
                new String[]{"SRV_UPDATE", "Update Server"},
                new String[]{"SRV_DELETE", "Decommission Server"},
                new String[]{"INC_MANAGE", "Manage Incidents"},
                new String[]{"ALR_MANAGE", "Manage Alert Rules"},
                new String[]{"MNT_MANAGE", "Manage Maintenance Windows"},
                new String[]{"AUD_VIEW", "View Audit Logs"}
        );

        for (String[] auth : authorities) {
            String code = auth[0];
            String title = auth[1];

            List<UUID> sysAuthIds = jdbcTemplate.queryForList(
                    "SELECT system_authority_id FROM system_authority WHERE system_authority_code = ? AND deleted_status = 0 LIMIT 1",
                    UUID.class, code
            );
            UUID sysAuthId;
            if (sysAuthIds.isEmpty()) {
                sysAuthId = UUIDv7Util.generate();
                jdbcTemplate.update(
                        "INSERT INTO system_authority (system_authority_id, system_module_id, system_authority_code, authority_title, active_at, operation_status, visible_status, enable_status, deleted_status) " +
                                "VALUES (?, ?, ?, ?, now(), 1, 1, 1, 0)",
                        sysAuthId, systemModuleId, code, title
                );
            } else {
                sysAuthId = sysAuthIds.get(0);
            }

            List<UUID> compAuthIds = jdbcTemplate.queryForList(
                    "SELECT company_system_authority_id FROM company_system_authority WHERE system_authority_id = ? AND deleted_status = 0 LIMIT 1",
                    UUID.class, sysAuthId
            );
            if (compAuthIds.isEmpty()) {
                jdbcTemplate.update(
                        "INSERT INTO company_system_authority (company_system_authority_id, company_system_module_id, system_authority_id, authority_title, active_at, operation_status, visible_status, enable_status, deleted_status) " +
                                "VALUES (?, ?, ?, ?, now(), 1, 1, 1, 0)",
                        UUIDv7Util.generate(), companySystemModuleId, sysAuthId, title
                );
            }
        }
    }

    private UUID ensureSuperAdminRole() {
        List<UUID> existing = jdbcTemplate.queryForList(
                "SELECT company_system_role_id FROM company_system_role WHERE company_system_role_code = 'SUPER_ADMIN' AND deleted_status = 0 LIMIT 1",
                UUID.class
        );
        if (!existing.isEmpty()) {
            return existing.get(0);
        }
        UUID roleId = UUIDv7Util.generate();
        jdbcTemplate.update(
                "INSERT INTO company_system_role (company_system_role_id, company_system_role_code, role_title, active_at, operation_status, visible_status, enable_status, deleted_status) " +
                        "VALUES (?, 'SUPER_ADMIN', 'Super Administrator', now(), 1, 1, 1, 0)",
                roleId
        );
        return roleId;
    }

    private void grantAllAuthoritiesToRole(UUID roleId) {
        List<UUID> allAuthorityIds = jdbcTemplate.queryForList(
                "SELECT company_system_authority_id FROM company_system_authority WHERE enable_status = 1 AND deleted_status = 0",
                UUID.class
        );
        for (UUID authId : allAuthorityIds) {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM company_system_role_authority WHERE company_system_role_id = ? AND company_system_authority_id = ? AND deleted_status = 0",
                    Integer.class, roleId, authId
            );
            if (count == null || count == 0) {
                jdbcTemplate.update(
                        "INSERT INTO company_system_role_authority (company_system_role_authority_id, company_system_role_id, company_system_authority_id, active_at, operation_status, visible_status, enable_status, deleted_status) " +
                                "VALUES (?, ?, ?, now(), 1, 1, 1, 0)",
                        UUIDv7Util.generate(), roleId, authId
                );
            }
        }
    }

    private void grantAllRolesToUser(UUID userId) {
        List<UUID> allRoleIds = jdbcTemplate.queryForList(
                "SELECT company_system_role_id FROM company_system_role WHERE enable_status = 1 AND deleted_status = 0",
                UUID.class
        );
        for (UUID roleId : allRoleIds) {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM user_auth_system_role WHERE user_auth_id = ? AND company_system_role_id = ? AND deleted_status = 0",
                    Integer.class, userId, roleId
            );
            if (count == null || count == 0) {
                jdbcTemplate.update(
                        "INSERT INTO user_auth_system_role (user_auth_system_role_id, user_auth_id, company_system_role_id, active_at, operation_status, visible_status, enable_status, deleted_status) " +
                                "VALUES (?, ?, ?, now(), 1, 1, 1, 0)",
                        UUIDv7Util.generate(), userId, roleId
                );
            }
        }
    }
}
