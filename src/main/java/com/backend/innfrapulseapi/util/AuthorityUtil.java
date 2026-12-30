package com.backend.innfrapulseapi.util;

import com.backend.innfrapulseapi.base.Headers;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

/**
 * Ported from monolith util/AuthorityUtil.
 *
 * The monolith delegated the lookup to app/appSystemAuthority/repository/AppSystemAuthorityDao.
 * That DAO belongs to a feature package that is not part of this port's ownership, so the
 * equivalent lookup is executed here directly against the same Postgres tables. The SQL mirrors
 * the monolith's "SYS" authority resolution (role authorities UNION role authority extends,
 * resolved through company_system_authority / company_system_module / system_module / system_authority).
 */
@Component
@RequiredArgsConstructor
public class AuthorityUtil {

    private final MsgLocaleUtil msgLocaleUtil;
    private final JdbcTemplate jdbcTemplate;
    private final JwtUtil jwtUtil;

    public Boolean verify(Headers headers, List<String> authorityCodes, Integer showMsgStatus) {

        boolean hasAuthority = hasAuthority(headers, authorityCodes);

        if (!hasAuthority) {

            if (showMsgStatus != null && showMsgStatus == 1) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, msgLocaleUtil.setMessage(headers.getRequest(), "PERMISSION_DENIED"));
            } else {
                return false;
            }
        }

        return true;
    }

    private boolean hasAuthority(Headers headers, List<String> authorityCodes) {

        if (headers == null) {
            return false;
        }

        java.util.UUID userAuthId = resolveUserAuthId(headers);

        if (userAuthId == null) {
            return false;
        }

        List<String> codes = authorityCodes != null ? authorityCodes : new ArrayList<>();

        // The monolith only applied the authority code filter when at least one code was given,
        // otherwise every authority of the user was returned.
        StringBuilder codeFilter = new StringBuilder();
        if (!codes.isEmpty()) {
            codeFilter.append(" and syau.system_authority_code in (");
            for (int i = 0; i < codes.size(); i++) {
                if (i > 0) {
                    codeFilter.append(",");
                }
                String code = codes.get(i) == null ? "" : codes.get(i).trim();
                codeFilter.append("'").append(code.replace("'", "''")).append("'");
            }
            codeFilter.append(")");
        }

        String sql =
                "select exists (" +
                "  select 1" +
                "  from (" +
                "    select csra.company_system_authority_id" +
                "    from user_auth_system_role as uasr" +
                "    join user_auth as usra on uasr.user_auth_id = usra.user_auth_id" +
                "    join company_system_role as csr on uasr.company_system_role_id = csr.company_system_role_id" +
                "    join company_system_role_authority as csra on uasr.company_system_role_id = csra.company_system_role_id" +
                "    where usra.user_auth_id = ?" +
                "      and uasr.enable_status = 1 and uasr.deleted_status = 0" +
                "      and usra.enable_status = 1 and usra.deleted_status = 0" +
                "      and csr.enable_status = 1 and csr.deleted_status = 0" +
                "      and csra.enable_status = 1 and csra.deleted_status = 0" +
                "      and (uasr.active_at <= now() and (uasr.expire_at > now() or uasr.expire_at is null))" +
                "      and (usra.active_at <= now() and (usra.expire_at > now() or usra.expire_at is null))" +
                "      and (csr.active_at <= now() and (csr.expire_at > now() or csr.expire_at is null))" +
                "      and (csra.active_at <= now() and (csra.expire_at > now() or csra.expire_at is null))" +
                "    union" +
                "    select uasrae.company_system_authority_id" +
                "    from user_auth as usra" +
                "    join user_auth_system_role_authority_extend as uasrae on usra.user_auth_id = uasrae.user_auth_id" +
                "    where usra.user_auth_id = ?" +
                "      and usra.enable_status = 1 and usra.deleted_status = 0" +
                "      and uasrae.enable_status = 1 and uasrae.deleted_status = 0" +
                "      and (usra.active_at <= now() and (usra.expire_at > now() or usra.expire_at is null))" +
                "      and (uasrae.active_at <= now() and (uasrae.expire_at > now() or uasrae.expire_at is null))" +
                "  ) as authority" +
                "  join company_system_authority as csa on authority.company_system_authority_id = csa.company_system_authority_id" +
                "  join company_system_module as csmd on csa.company_system_module_id = csmd.company_system_module_id" +
                "  join system_module as symd on csmd.system_module_id = symd.system_module_id" +
                "  join system_authority as syau on csa.system_authority_id = syau.system_authority_id and symd.system_module_id = syau.system_module_id" +
                "  where 1 = 1" + codeFilter +
                "    and csa.enable_status = 1 and csa.deleted_status = 0" +
                "    and csmd.enable_status = 1 and csmd.deleted_status = 0" +
                "    and symd.enable_status = 1 and symd.deleted_status = 0" +
                "    and syau.enable_status = 1 and syau.deleted_status = 0" +
                "    and (csa.active_at <= now() and (csa.expire_at > now() or csa.expire_at is null))" +
                "    and (csmd.active_at <= now() and (csmd.expire_at > now() or csmd.expire_at is null))" +
                "    and (symd.active_at <= now() and (symd.expire_at > now() or symd.expire_at is null))" +
                "    and (syau.active_at <= now() and (syau.expire_at > now() or syau.expire_at is null))" +
                ") as is_record_exist";

        try {
            Boolean result = jdbcTemplate.queryForObject(sql, Boolean.class, userAuthId, userAuthId);
            return Boolean.TRUE.equals(result);
        } catch (Exception e) {
            return false;
        }
    }

    private java.util.UUID resolveUserAuthId(Headers headers) {

        if (headers.getAccessToken() == null || headers.getAccessToken().isBlank()) {
            return null;
        }

        try {
            return jwtUtil.extractUserAuthId(headers.getAccessToken());
        } catch (Exception e) {
            return null;
        }
    }
}
