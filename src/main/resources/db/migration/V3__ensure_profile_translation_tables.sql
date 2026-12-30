-- Profile selections use the monolith translation tables, which Hibernate does not manage.
-- Keep this repair separate from V1 so existing Flyway histories retain their checksums.

CREATE SEQUENCE IF NOT EXISTS company_system_role_title_id_seq START WITH 1 INCREMENT BY 1;
CREATE TABLE IF NOT EXISTS company_system_role_title (
    id                                       integer NOT NULL DEFAULT nextval('company_system_role_title_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    company_system_role_id                   uuid NOT NULL,
    role_title                               varchar(255),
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
    row_created_at                           timestamp NOT NULL DEFAULT now(),
    PRIMARY KEY (company_system_role_id, lang)
);

CREATE SEQUENCE IF NOT EXISTS company_mobile_role_title_id_seq START WITH 1 INCREMENT BY 1;
CREATE TABLE IF NOT EXISTS company_mobile_role_title (
    id                                       integer NOT NULL DEFAULT nextval('company_mobile_role_title_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    company_mobile_role_id                   uuid NOT NULL,
    role_title                               varchar(255),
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
    row_created_at                           timestamp NOT NULL DEFAULT now(),
    PRIMARY KEY (company_mobile_role_id, lang)
);

CREATE SEQUENCE IF NOT EXISTS company_system_authority_title_id_seq START WITH 1 INCREMENT BY 1;
CREATE TABLE IF NOT EXISTS company_system_authority_title (
    id                                       integer NOT NULL DEFAULT nextval('company_system_authority_title_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    company_system_authority_id              uuid NOT NULL,
    authority_title                          varchar(255),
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
    row_created_at                           timestamp NOT NULL DEFAULT now(),
    PRIMARY KEY (company_system_authority_id, lang)
);

CREATE SEQUENCE IF NOT EXISTS sub_company_title_id_seq START WITH 1 INCREMENT BY 1;
CREATE TABLE IF NOT EXISTS sub_company_title (
    id                                       integer NOT NULL DEFAULT nextval('sub_company_title_id_seq'::regclass),
    reference_id                             varchar(255),
    reference_code                           varchar(255),
    sub_company_id                           uuid NOT NULL,
    sub_company_title                        varchar(255),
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
    row_created_at                           timestamp NOT NULL DEFAULT now(),
    PRIMARY KEY (sub_company_id, lang)
);

CREATE TABLE IF NOT EXISTS branch_title (
    branch_id uuid NOT NULL,
    lang varchar(255) NOT NULL,
    branch_title varchar(255),
    enable_status integer NOT NULL DEFAULT 1,
    deleted_status integer NOT NULL DEFAULT 0,
    PRIMARY KEY (branch_id, lang)
);

CREATE TABLE IF NOT EXISTS company_user_position_title (
    company_user_position_id uuid NOT NULL,
    lang varchar(255) NOT NULL,
    user_position_title varchar(255),
    enable_status integer NOT NULL DEFAULT 1,
    deleted_status integer NOT NULL DEFAULT 0,
    PRIMARY KEY (company_user_position_id, lang)
);

CREATE TABLE IF NOT EXISTS company_user_department_title (
    company_user_department_id uuid NOT NULL,
    lang varchar(255) NOT NULL,
    user_department_title varchar(255),
    enable_status integer NOT NULL DEFAULT 1,
    deleted_status integer NOT NULL DEFAULT 0,
    PRIMARY KEY (company_user_department_id, lang)
);
