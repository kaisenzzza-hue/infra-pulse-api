-- Add SQL-required columns omitted by the earlier Hibernate-created schema.
-- The pre-V1 callback executes this same additive script before V1 builds indexes.
-- V4 records the reconciliation for databases that have already applied V1.
-- Existing columns, UUID assignments and record values are preserved. Missing
-- relationship UUIDs remain NULL; this migration does not invent assignments.

-- user_auth
CREATE SEQUENCE IF NOT EXISTS user_auth_id_seq START WITH 1 INCREMENT BY 1;
ALTER TABLE IF EXISTS user_auth ADD COLUMN IF NOT EXISTS id integer NOT NULL DEFAULT nextval('user_auth_id_seq'::regclass);
ALTER TABLE IF EXISTS user_auth ADD COLUMN IF NOT EXISTS tl_chat_secret_id varchar(255);

-- user_auth_login
CREATE SEQUENCE IF NOT EXISTS user_auth_login_id_seq START WITH 1 INCREMENT BY 1;
ALTER TABLE IF EXISTS user_auth_login ADD COLUMN IF NOT EXISTS id integer NOT NULL DEFAULT nextval('user_auth_login_id_seq'::regclass);

-- user_auth_device
CREATE SEQUENCE IF NOT EXISTS user_auth_device_id_seq START WITH 1 INCREMENT BY 1;
ALTER TABLE IF EXISTS user_auth_device ADD COLUMN IF NOT EXISTS id integer NOT NULL DEFAULT nextval('user_auth_device_id_seq'::regclass);

-- user_auth_login_history
CREATE SEQUENCE IF NOT EXISTS user_auth_login_history_id_seq START WITH 1 INCREMENT BY 1;
ALTER TABLE IF EXISTS user_auth_login_history ADD COLUMN IF NOT EXISTS id integer NOT NULL DEFAULT nextval('user_auth_login_history_id_seq'::regclass);

-- user_auth_system_role
CREATE SEQUENCE IF NOT EXISTS user_auth_system_role_id_seq START WITH 1 INCREMENT BY 1;
ALTER TABLE IF EXISTS user_auth_system_role ADD COLUMN IF NOT EXISTS id integer NOT NULL DEFAULT nextval('user_auth_system_role_id_seq'::regclass);
ALTER TABLE IF EXISTS user_auth_system_role ADD COLUMN IF NOT EXISTS group_reference_number varchar(255);

-- user_auth_system_role_authority_extend
CREATE SEQUENCE IF NOT EXISTS user_auth_system_role_authority_extend_id_seq START WITH 1 INCREMENT BY 1;
ALTER TABLE IF EXISTS user_auth_system_role_authority_extend ADD COLUMN IF NOT EXISTS id integer NOT NULL DEFAULT nextval('user_auth_system_role_authority_extend_id_seq'::regclass);

-- user_auth_mobile_role
CREATE SEQUENCE IF NOT EXISTS user_auth_mobile_role_id_seq START WITH 1 INCREMENT BY 1;
ALTER TABLE IF EXISTS user_auth_mobile_role ADD COLUMN IF NOT EXISTS id integer NOT NULL DEFAULT nextval('user_auth_mobile_role_id_seq'::regclass);
ALTER TABLE IF EXISTS user_auth_mobile_role ADD COLUMN IF NOT EXISTS group_reference_number varchar(255);

-- user_auth_mobile_role_authority_extend
CREATE SEQUENCE IF NOT EXISTS user_auth_mobile_role_authority_extend_id_seq START WITH 1 INCREMENT BY 1;
ALTER TABLE IF EXISTS user_auth_mobile_role_authority_extend ADD COLUMN IF NOT EXISTS id integer NOT NULL DEFAULT nextval('user_auth_mobile_role_authority_extend_id_seq'::regclass);

-- user_auth_mobile_authority_favorite
CREATE SEQUENCE IF NOT EXISTS user_auth_mobile_authority_favorite_id_seq START WITH 1 INCREMENT BY 1;
ALTER TABLE IF EXISTS user_auth_mobile_authority_favorite ADD COLUMN IF NOT EXISTS id integer NOT NULL DEFAULT nextval('user_auth_mobile_authority_favorite_id_seq'::regclass);

-- system_authority
CREATE SEQUENCE IF NOT EXISTS system_authority_id_seq START WITH 1 INCREMENT BY 1;
ALTER TABLE IF EXISTS system_authority ADD COLUMN IF NOT EXISTS id integer NOT NULL DEFAULT nextval('system_authority_id_seq'::regclass);
ALTER TABLE IF EXISTS system_authority ADD COLUMN IF NOT EXISTS system_authority_status varchar(255);

-- system_module
CREATE SEQUENCE IF NOT EXISTS system_module_id_seq START WITH 1 INCREMENT BY 1;
ALTER TABLE IF EXISTS system_module ADD COLUMN IF NOT EXISTS id integer NOT NULL DEFAULT nextval('system_module_id_seq'::regclass);

-- company_system_module
CREATE SEQUENCE IF NOT EXISTS company_system_module_id_seq START WITH 1 INCREMENT BY 1;
ALTER TABLE IF EXISTS company_system_module ADD COLUMN IF NOT EXISTS id integer NOT NULL DEFAULT nextval('company_system_module_id_seq'::regclass);
ALTER TABLE IF EXISTS company_system_module ADD COLUMN IF NOT EXISTS reference_id varchar(255);
ALTER TABLE IF EXISTS company_system_module ADD COLUMN IF NOT EXISTS reference_code varchar(255);
ALTER TABLE IF EXISTS company_system_module ADD COLUMN IF NOT EXISTS company_id uuid;
ALTER TABLE IF EXISTS company_system_module ADD COLUMN IF NOT EXISTS system_module_id uuid;
ALTER TABLE IF EXISTS company_system_module ADD COLUMN IF NOT EXISTS deleted_remark varchar(255);
ALTER TABLE IF EXISTS company_system_module ADD COLUMN IF NOT EXISTS deleted_by uuid;
ALTER TABLE IF EXISTS company_system_module ADD COLUMN IF NOT EXISTS deleted_at timestamp;
ALTER TABLE IF EXISTS company_system_module ADD COLUMN IF NOT EXISTS group_reference_number varchar(255);

-- company_system_role
CREATE SEQUENCE IF NOT EXISTS company_system_role_id_seq START WITH 1 INCREMENT BY 1;
ALTER TABLE IF EXISTS company_system_role ADD COLUMN IF NOT EXISTS id integer NOT NULL DEFAULT nextval('company_system_role_id_seq'::regclass);
ALTER TABLE IF EXISTS company_system_role ADD COLUMN IF NOT EXISTS group_reference_number varchar(255);

-- company_system_role_authority
CREATE SEQUENCE IF NOT EXISTS company_system_role_authority_id_seq START WITH 1 INCREMENT BY 1;
ALTER TABLE IF EXISTS company_system_role_authority ADD COLUMN IF NOT EXISTS id integer NOT NULL DEFAULT nextval('company_system_role_authority_id_seq'::regclass);

-- company_system_authority
CREATE SEQUENCE IF NOT EXISTS company_system_authority_id_seq START WITH 1 INCREMENT BY 1;
ALTER TABLE IF EXISTS company_system_authority ADD COLUMN IF NOT EXISTS id integer NOT NULL DEFAULT nextval('company_system_authority_id_seq'::regclass);

-- company_system_authority_platform
CREATE SEQUENCE IF NOT EXISTS company_system_authority_platform_id_seq START WITH 1 INCREMENT BY 1;
ALTER TABLE IF EXISTS company_system_authority_platform ADD COLUMN IF NOT EXISTS id integer NOT NULL DEFAULT nextval('company_system_authority_platform_id_seq'::regclass);

-- company_mobile_role
CREATE SEQUENCE IF NOT EXISTS company_mobile_role_id_seq START WITH 1 INCREMENT BY 1;
ALTER TABLE IF EXISTS company_mobile_role ADD COLUMN IF NOT EXISTS id integer NOT NULL DEFAULT nextval('company_mobile_role_id_seq'::regclass);

-- app_authorize_version
CREATE SEQUENCE IF NOT EXISTS app_authorize_version_id_seq START WITH 1 INCREMENT BY 1;
ALTER TABLE IF EXISTS app_authorize_version ADD COLUMN IF NOT EXISTS id integer NOT NULL DEFAULT nextval('app_authorize_version_id_seq'::regclass);

-- company
CREATE SEQUENCE IF NOT EXISTS company_id_seq START WITH 1 INCREMENT BY 1;
ALTER TABLE IF EXISTS company ADD COLUMN IF NOT EXISTS id integer NOT NULL DEFAULT nextval('company_id_seq'::regclass);
ALTER TABLE IF EXISTS company ADD COLUMN IF NOT EXISTS system_business_type_id uuid;
ALTER TABLE IF EXISTS company ADD COLUMN IF NOT EXISTS company_subtitle varchar(255);
ALTER TABLE IF EXISTS company ADD COLUMN IF NOT EXISTS logo_file_manager_id uuid;
ALTER TABLE IF EXISTS company ADD COLUMN IF NOT EXISTS description text;

-- sub_company
CREATE SEQUENCE IF NOT EXISTS sub_company_id_seq START WITH 1 INCREMENT BY 1;
ALTER TABLE IF EXISTS sub_company ADD COLUMN IF NOT EXISTS id integer NOT NULL DEFAULT nextval('sub_company_id_seq'::regclass);

-- branch
CREATE SEQUENCE IF NOT EXISTS branch_id_seq START WITH 1 INCREMENT BY 1;
ALTER TABLE IF EXISTS branch ADD COLUMN IF NOT EXISTS id integer NOT NULL DEFAULT nextval('branch_id_seq'::regclass);
ALTER TABLE IF EXISTS branch ADD COLUMN IF NOT EXISTS contact_person varchar(255);
ALTER TABLE IF EXISTS branch ADD COLUMN IF NOT EXISTS contact_phone varchar(255);
ALTER TABLE IF EXISTS branch ADD COLUMN IF NOT EXISTS contact_email varchar(255);

-- company_user_position
CREATE SEQUENCE IF NOT EXISTS company_user_position_id_seq START WITH 1 INCREMENT BY 1;
ALTER TABLE IF EXISTS company_user_position ADD COLUMN IF NOT EXISTS id integer NOT NULL DEFAULT nextval('company_user_position_id_seq'::regclass);

-- company_user_department
CREATE SEQUENCE IF NOT EXISTS company_user_department_id_seq START WITH 1 INCREMENT BY 1;
ALTER TABLE IF EXISTS company_user_department ADD COLUMN IF NOT EXISTS id integer NOT NULL DEFAULT nextval('company_user_department_id_seq'::regclass);

-- file_manager
CREATE SEQUENCE IF NOT EXISTS file_manager_id_seq START WITH 1 INCREMENT BY 1;
ALTER TABLE IF EXISTS file_manager ADD COLUMN IF NOT EXISTS id integer NOT NULL DEFAULT nextval('file_manager_id_seq'::regclass);
ALTER TABLE IF EXISTS file_manager ADD COLUMN IF NOT EXISTS file_manager_code varchar(255);
ALTER TABLE IF EXISTS file_manager ADD COLUMN IF NOT EXISTS active_at timestamp DEFAULT now();
ALTER TABLE IF EXISTS file_manager ADD COLUMN IF NOT EXISTS expire_at timestamp;
ALTER TABLE IF EXISTS file_manager ADD COLUMN IF NOT EXISTS operation_status integer NOT NULL DEFAULT 1;
ALTER TABLE IF EXISTS file_manager ADD COLUMN IF NOT EXISTS deleted_remark varchar(255);
ALTER TABLE IF EXISTS file_manager ADD COLUMN IF NOT EXISTS deleted_by uuid;
ALTER TABLE IF EXISTS file_manager ADD COLUMN IF NOT EXISTS deleted_at timestamp;
ALTER TABLE IF EXISTS file_manager ADD COLUMN IF NOT EXISTS group_reference_number varchar(255);

-- device
CREATE SEQUENCE IF NOT EXISTS device_id_seq START WITH 1 INCREMENT BY 1;
ALTER TABLE IF EXISTS device ADD COLUMN IF NOT EXISTS id integer NOT NULL DEFAULT nextval('device_id_seq'::regclass);
