-- =====================================================================================
-- V5__drop_company_branch_subcompany.sql
-- -------------------------------------------------------------------------------------
-- Removes company, sub_company, and branch tables, sequences, and foreign/reference
-- columns so the identity/RBAC domain operates without multi-company/branch scoping.
-- =====================================================================================

ALTER TABLE IF EXISTS user_auth
    DROP COLUMN IF EXISTS company_id,
    DROP COLUMN IF EXISTS sub_company_id,
    DROP COLUMN IF EXISTS branch_id,
    DROP COLUMN IF EXISTS operation_branch_id;

ALTER TABLE IF EXISTS company_system_role
    DROP COLUMN IF EXISTS company_id;

ALTER TABLE IF EXISTS company_system_module
    DROP COLUMN IF EXISTS company_id;

ALTER TABLE IF EXISTS company_user_position
    DROP COLUMN IF EXISTS company_id;

ALTER TABLE IF EXISTS company_user_department
    DROP COLUMN IF EXISTS company_id;

ALTER TABLE IF EXISTS device
    DROP COLUMN IF EXISTS company_id;

ALTER TABLE IF EXISTS file_manager
    DROP COLUMN IF EXISTS company_id;

DROP TABLE IF EXISTS branch_title CASCADE;
DROP TABLE IF EXISTS branch CASCADE;
DROP TABLE IF EXISTS sub_company_title CASCADE;
DROP TABLE IF EXISTS sub_company CASCADE;
DROP TABLE IF EXISTS company_title CASCADE;
DROP TABLE IF EXISTS company CASCADE;

DROP SEQUENCE IF EXISTS branch_id_seq;
DROP SEQUENCE IF EXISTS sub_company_title_id_seq;
DROP SEQUENCE IF EXISTS sub_company_id_seq;
DROP SEQUENCE IF EXISTS company_title_id_seq;
DROP SEQUENCE IF EXISTS company_id_seq;
