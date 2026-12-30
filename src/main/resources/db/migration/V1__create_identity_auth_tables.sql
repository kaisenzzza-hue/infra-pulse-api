-- =====================================================================================
-- V1__create_identity_auth_tables.sql
-- -------------------------------------------------------------------------------------
-- Creates the Postgres schema of the identity-service auth domain, cloned from the
-- monolith `tl1system_fwf_logistics_spring`.
--
-- The column list is taken from the monolith's LIVE Postgres schema (its `public` schema
-- dump), NOT from its JPA entities. The monolith entities are stale for several tables
-- and omit columns that the monolith's own raw SQL selects, e.g.:
--   * company_system_module.company_id / .system_module_id
--   * system_authority.system_authority_status
--   * the legacy surrogate `id int4` column that the authority queries use for
--     MAX(id) tie-breaking (a sequence is created for each of them)
--
-- Every statement is guarded with IF NOT EXISTS, so the migration is a no-op against a
-- database that already holds the monolith tables.
-- =====================================================================================

-- Legacy surrogate sequences for the int4 `id` column kept by the monolith tables
-- -------------------------------------------------------------------------------------
CREATE SEQUENCE IF NOT EXISTS user_auth_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS user_auth_login_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS user_auth_device_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS user_auth_login_history_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS user_auth_system_role_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS user_auth_system_role_authority_extend_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS user_auth_mobile_role_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS user_auth_mobile_role_authority_extend_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS user_auth_mobile_authority_favorite_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS system_authority_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS system_module_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS company_system_module_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS company_system_role_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS company_system_role_authority_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS company_system_authority_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS company_system_authority_platform_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS company_mobile_role_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS app_authorize_version_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS company_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS sub_company_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS branch_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS company_user_position_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS company_user_department_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS file_manager_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS device_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS company_system_module_title_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS company_system_role_title_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS company_system_authority_title_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS company_system_authority_platform_title_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS company_system_authority_platform_subtitle_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS company_mobile_role_title_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS company_title_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS sub_company_title_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS company_mobile_role_section_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS company_mobile_role_authority_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE IF NOT EXISTS language_id_seq START WITH 1 INCREMENT BY 1;

-- -------------------------------------------------------------------------------------
-- user_auth
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS user_auth (
    id                                       integer NOT NULL DEFAULT nextval('user_auth_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    user_auth_id                             uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_auth_code                           varchar(255),
    company_id                               uuid,
    sub_company_id                           uuid,
    branch_id                                uuid,
    operation_branch_id                      uuid,
    company_user_position_id                 uuid,
    company_user_department_id               uuid,
    account_number                           varchar(255),
    staff_id                                 varchar(255),
    username                                 varchar(255),
    password                                 varchar(255),
    secret_password                          varchar(255),
    force_change_password                    smallint DEFAULT 0,
    allow_change_password                    smallint DEFAULT 0,
    password_expire_in_second                integer,
    password_expire_at                       timestamp,
    last_change_password_at                  timestamp,
    last_login_at                            timestamp,
    activated_login_at                       timestamp DEFAULT now(),
    first_name                               varchar(255),
    last_name                                varchar(255),
    full_name                                varchar(255),
    gender                                   varchar(255),
    contact_phone                            varchar(255),
    tl_chat_secret_id                        varchar(255),
    profile_image_id                         uuid,
    operation_active_at                      timestamp,
    operation_expire_at                      timestamp,
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- user_auth_login
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS user_auth_login (
    id                                       integer NOT NULL DEFAULT nextval('user_auth_login_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    user_auth_login_id                       uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_auth_login_code                     varchar(255),
    user_auth_id                             uuid,
    user_auth_device_id                      uuid,
    auth_token_type                          varchar(255),
    auth_token                               varchar(255),
    auth_active_at                           timestamp DEFAULT now(),
    log_in_at                                timestamp DEFAULT now(),
    ip_address                               varchar(255),
    latitude                                 double precision,
    longitude                                double precision,
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now(),
    refresh_token                            varchar(255),
    family_id                                uuid,
    replaced_by                              uuid,
    expires_at                               timestamp,
    revoked_at                               timestamp
);

-- -------------------------------------------------------------------------------------
-- user_auth_device
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS user_auth_device (
    id                                       integer NOT NULL DEFAULT nextval('user_auth_device_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    user_auth_device_id                      uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_auth_device_code                    varchar(255),
    user_auth_id                             uuid,
    device_id                                uuid,
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- user_auth_login_history
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS user_auth_login_history (
    id                                       integer NOT NULL DEFAULT nextval('user_auth_login_history_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    user_auth_login_history_id               uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_auth_login_history_code             varchar(255),
    user_auth_id                             uuid,
    user_auth_device_id                      uuid,
    auth_token_type                          varchar(255),
    auth_token                               varchar(255),
    auth_active_at                           timestamp DEFAULT now(),
    log_in_at                                timestamp DEFAULT now(),
    log_out_at                               timestamp,
    ip_address                               varchar(255),
    latitude                                 double precision,
    longitude                                double precision,
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- user_auth_system_role
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS user_auth_system_role (
    id                                       integer NOT NULL DEFAULT nextval('user_auth_system_role_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    user_auth_system_role_id                 uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_auth_id                             uuid,
    company_system_role_id                   uuid,
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- user_auth_system_role_authority_extend
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS user_auth_system_role_authority_extend (
    id                                       integer NOT NULL DEFAULT nextval('user_auth_system_role_authority_extend_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    user_auth_system_role_extend_id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_auth_id                             uuid,
    company_system_authority_id              uuid,
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- user_auth_mobile_role
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS user_auth_mobile_role (
    id                                       integer NOT NULL DEFAULT nextval('user_auth_mobile_role_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    user_auth_mobile_role_id                 uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_auth_id                             uuid,
    company_mobile_role_id                   uuid,
    primary_status                           integer DEFAULT 0,
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- user_auth_mobile_role_authority_extend
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS user_auth_mobile_role_authority_extend (
    id                                       integer NOT NULL DEFAULT nextval('user_auth_mobile_role_authority_extend_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    user_auth_mobile_role_extend_id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_auth_id                             uuid,
    company_system_authority_id              uuid,
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- user_auth_mobile_authority_favorite
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS user_auth_mobile_authority_favorite (
    id                                       integer NOT NULL DEFAULT nextval('user_auth_mobile_authority_favorite_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    user_auth_mobile_authority_favorite_id   uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_auth_mobile_authority_favorite_code varchar(255),
    user_auth_id                             uuid NOT NULL,
    company_system_authority_id              uuid NOT NULL,
    favorite_order                           integer,
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- system_authority
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS system_authority (
    id                                       integer NOT NULL DEFAULT nextval('system_authority_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    system_authority_id                      uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    system_authority_code                    varchar(255),
    system_module_id                         uuid,
    system_authority_status                  varchar(255),
    authority_title                          varchar(255),
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- system_module
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS system_module (
    id                                       integer NOT NULL DEFAULT nextval('system_module_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    system_module_id                         uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    system_module_code                       varchar(255),
    module_title                             varchar(255),
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- company_system_module
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS company_system_module (
    id                                       integer NOT NULL DEFAULT nextval('company_system_module_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    company_system_module_id                 uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id                               uuid,
    system_module_id                         uuid,
    module_title                             varchar(255),
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- company_system_role
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS company_system_role (
    id                                       integer NOT NULL DEFAULT nextval('company_system_role_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    company_system_role_id                   uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    company_system_role_code                 varchar(255),
    company_id                               uuid,
    role_title                               varchar(255),
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- company_system_role_authority
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS company_system_role_authority (
    id                                       integer NOT NULL DEFAULT nextval('company_system_role_authority_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    company_system_role_authority_id         uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    company_system_role_id                   uuid,
    company_system_authority_id              uuid,
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- company_system_authority
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS company_system_authority (
    id                                       integer NOT NULL DEFAULT nextval('company_system_authority_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    company_system_authority_id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    company_system_module_id                 uuid,
    system_authority_id                      uuid,
    authority_title                          varchar(255),
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- company_system_authority_platform
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS company_system_authority_platform (
    id                                       integer NOT NULL DEFAULT nextval('company_system_authority_platform_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    company_system_authority_platform_id     uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    company_system_authority_id              uuid,
    authority_platform_code                  varchar(255),
    icon                                     varchar(255),
    icon_url                                 varchar(255),
    image                                    varchar(255),
    image_url                                varchar(255),
    title                                    varchar(255),
    subtitle                                 varchar(255),
    function_code                            varchar(255),
    function_data                            text,
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- company_mobile_role
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS company_mobile_role (
    id                                       integer NOT NULL DEFAULT nextval('company_mobile_role_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    company_mobile_role_id                   uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    company_mobile_role_code                 varchar(255),
    company_id                               uuid,
    role_title                               varchar(255),
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- app_authorize_version
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS app_authorize_version (
    id                                       integer NOT NULL DEFAULT nextval('app_authorize_version_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    app_authorize_version_id                 uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    app_authorize_version_code               varchar(255),
    device_platform                          varchar(255),
    app_version                              varchar(255),
    build_number                             bigint,
    description                              varchar(255),
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- company
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS company (
    id                                       integer NOT NULL DEFAULT nextval('company_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    company_id                               uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    company_code                             varchar(255),
    company_domain_name                      varchar(255),
    secure_code                              varchar(255),
    system_company_type_id                   uuid,
    system_business_type_id                  uuid,
    company_title                            varchar(255),
    company_subtitle                         varchar(255),
    logo_file_manager_id                     uuid,
    description                              text,
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- sub_company
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sub_company (
    id                                       integer NOT NULL DEFAULT nextval('sub_company_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    sub_company_id                           uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    sub_company_code                         varchar(255),
    company_id                               uuid,
    sub_company_title                        varchar(255),
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- branch
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS branch (
    id                                       integer NOT NULL DEFAULT nextval('branch_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    branch_id                                uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    branch_code                              varchar(255),
    company_id                               uuid,
    sub_company_id                           uuid,
    company_branch_type_id                   uuid,
    branch_title                             varchar(255),
    country_id                               uuid,
    province_id                              uuid,
    district_id                              uuid,
    commune_id                               uuid,
    village_id                               uuid,
    postal_code                              varchar(255),
    contact_person                           varchar(255),
    contact_phone                            varchar(255),
    contact_email                            varchar(255),
    check_point_contact_person               varchar(255),
    check_point_contact_phone                varchar(255),
    branch_address                           varchar(255),
    branch_image_id                          uuid,
    latitude                                 double precision,
    longitude                                double precision,
    timezone                                 varchar(255),
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- company_user_position
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS company_user_position (
    id                                       integer NOT NULL DEFAULT nextval('company_user_position_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    company_user_position_id                 uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    company_user_position_code               varchar(255),
    company_id                               uuid,
    system_user_position_id                  uuid,
    user_position_title                      varchar(255),
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- company_user_department
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS company_user_department (
    id                                       integer NOT NULL DEFAULT nextval('company_user_department_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    company_user_department_id               uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    company_user_department_code             varchar(255),
    company_id                               uuid,
    system_user_department_id                uuid,
    user_department_title                    varchar(255),
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- file_manager
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS file_manager (
    id                                       integer NOT NULL DEFAULT nextval('file_manager_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    file_manager_id                          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    file_manager_code                        varchar(255),
    company_id                               uuid,
    file_title                               varchar(255),
    file_path                                varchar(255),
    file_url                                 varchar(255),
    thumbnail_path                           varchar(255),
    thumbnail_url                            varchar(255),
    file_type                                varchar(255),
    file_extension                           varchar(255),
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- device
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS device (
    id                                       integer NOT NULL DEFAULT nextval('device_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    device_id                                uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    device_code                              varchar(255),
    company_id                               uuid,
    device_title                             varchar(255),
    device_os_title                          varchar(255),
    device_os_version                        varchar(255),
    device_platform                          varchar(255),
    notification_platform                    varchar(255),
    notification_device_token                varchar(255),
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- company_system_module_title
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS company_system_module_title (
    id                                       integer NOT NULL DEFAULT nextval('company_system_module_title_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    company_system_module_id                 uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    module_title                             varchar(255),
    lang                                     varchar(255),
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- company_system_role_title
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS company_system_role_title (
    id                                       integer NOT NULL DEFAULT nextval('company_system_role_title_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    company_system_role_id                   uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    role_title                               varchar(255),
    lang                                     varchar(255),
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- company_system_authority_title
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS company_system_authority_title (
    id                                       integer NOT NULL DEFAULT nextval('company_system_authority_title_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    company_system_authority_id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    authority_title                          varchar(255),
    lang                                     varchar(255),
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- company_system_authority_platform_title
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS company_system_authority_platform_title (
    id                                       integer NOT NULL DEFAULT nextval('company_system_authority_platform_title_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    company_system_authority_platform_id     uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    title                                    varchar(255),
    lang                                     varchar(255),
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- company_system_authority_platform_subtitle
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS company_system_authority_platform_subtitle (
    id                                       integer NOT NULL DEFAULT nextval('company_system_authority_platform_subtitle_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    company_system_authority_platform_id     uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    subtitle                                 varchar(255),
    lang                                     varchar(255),
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- company_mobile_role_title
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS company_mobile_role_title (
    id                                       integer NOT NULL DEFAULT nextval('company_mobile_role_title_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    company_mobile_role_id                   uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    role_title                               varchar(255),
    lang                                     varchar(255),
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- company_title
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS company_title (
    id                                       integer NOT NULL DEFAULT nextval('company_title_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    company_id                               uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    company_title                            varchar(255),
    lang                                     varchar(255),
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- sub_company_title
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sub_company_title (
    id                                       integer NOT NULL DEFAULT nextval('sub_company_title_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    sub_company_id                           uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    sub_company_title                        varchar(255),
    lang                                     varchar(255),
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- company_mobile_role_section
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS company_mobile_role_section (
    id                                       integer NOT NULL DEFAULT nextval('company_mobile_role_section_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    company_mobile_role_section_id           uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    company_mobile_role_section_code         varchar(255),
    company_mobile_role_id                   uuid,
    section_title                            varchar(255),
    section_order                            integer,
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- company_mobile_role_authority
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS company_mobile_role_authority (
    id                                       integer NOT NULL DEFAULT nextval('company_mobile_role_authority_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    company_mobile_role_authority_id         uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    company_mobile_role_section_id           uuid,
    company_system_authority_id              uuid,
    main_authority_status                    integer,
    authority_order                          integer,
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- language
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS language (
    id                                       integer NOT NULL DEFAULT nextval('language_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    language_id                              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    language_code                            varchar(255),
    language_title                           varchar(255),
    flag_icon_url                            varchar(255),
    order_level                              smallint,
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- Composite primary keys of the translation tables
-- -------------------------------------------------------------------------------------
ALTER TABLE company_system_module_title DROP CONSTRAINT IF EXISTS company_system_module_title_pkey;
ALTER TABLE company_system_module_title ADD CONSTRAINT company_system_module_title_pkey PRIMARY KEY (company_system_module_id, lang);
ALTER TABLE company_system_role_title DROP CONSTRAINT IF EXISTS company_system_role_title_pkey;
ALTER TABLE company_system_role_title ADD CONSTRAINT company_system_role_title_pkey PRIMARY KEY (company_system_role_id, lang);
ALTER TABLE company_system_authority_title DROP CONSTRAINT IF EXISTS company_system_authority_title_pkey;
ALTER TABLE company_system_authority_title ADD CONSTRAINT company_system_authority_title_pkey PRIMARY KEY (company_system_authority_id, lang);
ALTER TABLE company_system_authority_platform_title DROP CONSTRAINT IF EXISTS company_system_authority_platform_title_pkey;
ALTER TABLE company_system_authority_platform_title ADD CONSTRAINT company_system_authority_platform_title_pkey PRIMARY KEY (company_system_authority_platform_id, lang);
ALTER TABLE company_system_authority_platform_subtitle DROP CONSTRAINT IF EXISTS company_system_authority_platform_subtitle_pkey;
ALTER TABLE company_system_authority_platform_subtitle ADD CONSTRAINT company_system_authority_platform_subtitle_pkey PRIMARY KEY (company_system_authority_platform_id, lang);
ALTER TABLE company_mobile_role_title DROP CONSTRAINT IF EXISTS company_mobile_role_title_pkey;
ALTER TABLE company_mobile_role_title ADD CONSTRAINT company_mobile_role_title_pkey PRIMARY KEY (company_mobile_role_id, lang);
ALTER TABLE company_title DROP CONSTRAINT IF EXISTS company_title_pkey;
ALTER TABLE company_title ADD CONSTRAINT company_title_pkey PRIMARY KEY (company_id, lang);
ALTER TABLE sub_company_title DROP CONSTRAINT IF EXISTS sub_company_title_pkey;
ALTER TABLE sub_company_title ADD CONSTRAINT sub_company_title_pkey PRIMARY KEY (sub_company_id, lang);

-- -------------------------------------------------------------------------------------
-- company_mobile_role_section_title
-- -------------------------------------------------------------------------------------
CREATE SEQUENCE IF NOT EXISTS company_mobile_role_section_title_id_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE IF NOT EXISTS company_mobile_role_section_title (
    id                                       integer NOT NULL DEFAULT nextval('company_mobile_role_section_title_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    company_mobile_role_section_id           uuid NOT NULL,
    section_title                            varchar(255),
    lang                                     varchar(255) NOT NULL,
    active_at                                timestamp DEFAULT now(),
    expire_at                                timestamp,
    operation_status                         integer NOT NULL DEFAULT 1,
    visible_status                           integer NOT NULL DEFAULT 1,
    enable_status                            integer NOT NULL DEFAULT 1,
    deleted_status                           integer NOT NULL DEFAULT 0,
    deleted_remark                           varchar(255),
    deleted_by                               uuid,
    deleted_at                               timestamp,
    created_by                               uuid,
    created_at                               timestamp DEFAULT now(),
    updated_by                               uuid,
    updated_at                               timestamp,
    group_reference_number                   varchar(255),
    row_created_at                           timestamp NOT NULL DEFAULT now()
);

-- -------------------------------------------------------------------------------------
-- auth_device
-- -------------------------------------------------------------------------------------
-- The monolith declares this entity but the table does not exist in its live schema
-- (it is unused legacy). It is created here so that the ported AuthDevice entity has
-- a table to map.
CREATE TABLE IF NOT EXISTS auth_device (
    auth_device_id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    device_name               varchar(255),
    device_os                 varchar(255),
    device_os_version         varchar(255),
    device_notification_code  varchar(255),
    device_token              varchar(255),
    activated_at              timestamp DEFAULT now(),
    visible_status            integer DEFAULT 1,
    enable_status             integer DEFAULT 1,
    deleted_status            integer DEFAULT 0,
    created_by                uuid,
    created_at                timestamp DEFAULT now(),
    updated_by                uuid,
    updated_at                timestamp,
    row_created_at            timestamp DEFAULT now()
);

-- =====================================================================================
-- 7. INDEXES
-- --------------------------------------------------------------------------------------
-- The monolith database carries no explicit indexes (it relies on the planner + the
-- primary key), but the identity-service serves the same hot lookup paths, so the
-- indexes below are added for the columns the ported DAO queries filter, join and
-- sort on. They are all IF NOT EXISTS, so re-running the migration is safe.
-- =====================================================================================

-- user_auth
CREATE INDEX IF NOT EXISTS idx_user_auth_username ON user_auth (username);
CREATE INDEX IF NOT EXISTS idx_user_auth_account_number ON user_auth (account_number);
CREATE INDEX IF NOT EXISTS idx_user_auth_company_id ON user_auth (company_id);
CREATE INDEX IF NOT EXISTS idx_user_auth_branch_id ON user_auth (branch_id);
CREATE INDEX IF NOT EXISTS idx_user_auth_operation_branch_id ON user_auth (operation_branch_id);
CREATE INDEX IF NOT EXISTS idx_user_auth_sub_company_id ON user_auth (sub_company_id);
CREATE INDEX IF NOT EXISTS idx_user_auth_deleted_status ON user_auth (deleted_status);
CREATE INDEX IF NOT EXISTS idx_user_auth_enable_status ON user_auth (enable_status);

-- user_auth_login
CREATE INDEX IF NOT EXISTS idx_user_auth_login_auth_token ON user_auth_login (auth_token);
CREATE INDEX IF NOT EXISTS idx_user_auth_login_refresh_token ON user_auth_login (refresh_token);
CREATE INDEX IF NOT EXISTS idx_user_auth_login_user_auth_id ON user_auth_login (user_auth_id);
CREATE INDEX IF NOT EXISTS idx_user_auth_login_user_auth_device_id ON user_auth_login (user_auth_device_id);
CREATE INDEX IF NOT EXISTS idx_user_auth_login_family_id ON user_auth_login (family_id);

-- user_auth_device
CREATE INDEX IF NOT EXISTS idx_user_auth_device_user_auth_id ON user_auth_device (user_auth_id);
CREATE INDEX IF NOT EXISTS idx_user_auth_device_device_id ON user_auth_device (device_id);

-- user_auth_login_history
CREATE INDEX IF NOT EXISTS idx_user_auth_login_history_auth_token ON user_auth_login_history (auth_token);
CREATE INDEX IF NOT EXISTS idx_user_auth_login_history_user_auth_id ON user_auth_login_history (user_auth_id);
CREATE INDEX IF NOT EXISTS idx_user_auth_login_history_user_auth_device_id ON user_auth_login_history (user_auth_device_id);

-- role bindings
CREATE INDEX IF NOT EXISTS idx_user_auth_system_role_user_auth_id ON user_auth_system_role (user_auth_id);
CREATE INDEX IF NOT EXISTS idx_user_auth_system_role_company_system_role_id ON user_auth_system_role (company_system_role_id);
CREATE INDEX IF NOT EXISTS idx_user_auth_system_role_extend_user_auth_id ON user_auth_system_role_authority_extend (user_auth_id);
CREATE INDEX IF NOT EXISTS idx_user_auth_system_role_extend_authority_id ON user_auth_system_role_authority_extend (company_system_authority_id);
CREATE INDEX IF NOT EXISTS idx_user_auth_mobile_role_user_auth_id ON user_auth_mobile_role (user_auth_id);
CREATE INDEX IF NOT EXISTS idx_user_auth_mobile_role_company_mobile_role_id ON user_auth_mobile_role (company_mobile_role_id);
CREATE INDEX IF NOT EXISTS idx_user_auth_mobile_role_extend_user_auth_id ON user_auth_mobile_role_authority_extend (user_auth_id);
CREATE INDEX IF NOT EXISTS idx_user_auth_mobile_role_extend_authority_id ON user_auth_mobile_role_authority_extend (company_system_authority_id);
CREATE INDEX IF NOT EXISTS idx_user_auth_mobile_authority_favorite_user_auth_id ON user_auth_mobile_authority_favorite (user_auth_id);
CREATE INDEX IF NOT EXISTS idx_user_auth_mobile_authority_favorite_authority_id ON user_auth_mobile_authority_favorite (company_system_authority_id);

-- authority / role master data
CREATE INDEX IF NOT EXISTS idx_system_authority_system_module_id ON system_authority (system_module_id);
CREATE INDEX IF NOT EXISTS idx_system_module_code ON system_module (system_module_code);
CREATE INDEX IF NOT EXISTS idx_company_system_module_company_id ON company_system_module (company_id);
CREATE INDEX IF NOT EXISTS idx_company_system_module_system_module_id ON company_system_module (system_module_id);
CREATE INDEX IF NOT EXISTS idx_company_system_role_company_id ON company_system_role (company_id);
CREATE INDEX IF NOT EXISTS idx_company_system_role_authority_role_id ON company_system_role_authority (company_system_role_id);
CREATE INDEX IF NOT EXISTS idx_company_system_role_authority_authority_id ON company_system_role_authority (company_system_authority_id);
CREATE INDEX IF NOT EXISTS idx_company_system_authority_module_id ON company_system_authority (company_system_module_id);
CREATE INDEX IF NOT EXISTS idx_company_system_authority_system_authority_id ON company_system_authority (system_authority_id);
CREATE INDEX IF NOT EXISTS idx_company_system_authority_platform_authority_id ON company_system_authority_platform (company_system_authority_id);
CREATE INDEX IF NOT EXISTS idx_company_mobile_role_company_id ON company_mobile_role (company_id);
CREATE INDEX IF NOT EXISTS idx_company_mobile_role_section_role_id ON company_mobile_role_section (company_mobile_role_id);
CREATE INDEX IF NOT EXISTS idx_company_mobile_role_authority_section_id ON company_mobile_role_authority (company_mobile_role_section_id);
CREATE INDEX IF NOT EXISTS idx_app_authorize_version_platform ON app_authorize_version (device_platform, app_version);

-- reference tables
CREATE INDEX IF NOT EXISTS idx_company_code ON company (company_code);
CREATE INDEX IF NOT EXISTS idx_sub_company_company_id ON sub_company (company_id);
CREATE INDEX IF NOT EXISTS idx_branch_company_id ON branch (company_id);
CREATE INDEX IF NOT EXISTS idx_branch_sub_company_id ON branch (sub_company_id);
CREATE INDEX IF NOT EXISTS idx_company_user_position_company_id ON company_user_position (company_id);
CREATE INDEX IF NOT EXISTS idx_company_user_department_company_id ON company_user_department (company_id);
CREATE INDEX IF NOT EXISTS idx_file_manager_company_id ON file_manager (company_id);
CREATE INDEX IF NOT EXISTS idx_device_company_id ON device (company_id);
CREATE INDEX IF NOT EXISTS idx_device_notification_device_token ON device (notification_device_token);

-- translation tables
CREATE INDEX IF NOT EXISTS idx_company_title_lang ON company_title (lang);
CREATE INDEX IF NOT EXISTS idx_sub_company_title_lang ON sub_company_title (lang);
CREATE INDEX IF NOT EXISTS idx_company_system_module_title_lang ON company_system_module_title (lang);
CREATE INDEX IF NOT EXISTS idx_company_system_role_title_lang ON company_system_role_title (lang);
CREATE INDEX IF NOT EXISTS idx_company_system_authority_title_lang ON company_system_authority_title (lang);
CREATE INDEX IF NOT EXISTS idx_company_system_authority_platform_title_lang ON company_system_authority_platform_title (lang);
CREATE INDEX IF NOT EXISTS idx_company_system_authority_platform_subtitle_lang ON company_system_authority_platform_subtitle (lang);
CREATE INDEX IF NOT EXISTS idx_company_mobile_role_title_lang ON company_mobile_role_title (lang);
CREATE INDEX IF NOT EXISTS idx_company_mobile_role_section_title_lang ON company_mobile_role_section_title (lang);

-- =====================================================================================
-- 8. ADDITIVE COLUMNS
-- --------------------------------------------------------------------------------------
-- The ported JPA entities declare a few columns that the monolith's live schema does not
-- carry. Hibernate includes every mapped column in its INSERT statements, so these
-- columns must exist or persisting the entity fails at runtime. They are added with
-- ADD COLUMN IF NOT EXISTS, which is a no-op on a fresh database (the CREATE TABLE
-- above does not include them) and a safe additive change on an existing one.
-- =====================================================================================

-- The monolith comments this field out on its UserAuthLogin entity because its table
-- has no such column; the ported entity keeps it (the session needs to record when a
-- session was closed).
ALTER TABLE user_auth_login ADD COLUMN IF NOT EXISTS log_out_at timestamp;

-- The monolith's CompanySystemModule entity declares a code column that its live table
-- does not have; the ported entity keeps the same field.
ALTER TABLE company_system_module ADD COLUMN IF NOT EXISTS company_system_module_code varchar(255);
