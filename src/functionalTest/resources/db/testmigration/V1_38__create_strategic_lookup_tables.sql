CREATE TABLE IF NOT EXISTS court_status (
    court_status_code VARCHAR(32) NOT NULL,
    court_status_desc VARCHAR(256) NOT NULL,
    court_status_desc_cy VARCHAR(256),
    CONSTRAINT court_status_pk PRIMARY KEY (court_status_code)
);

CREATE TABLE IF NOT EXISTS court_name_type (
    court_name_type VARCHAR(64) NOT NULL,
    court_name_type_desc VARCHAR(256),
    court_name_type_desc_cy VARCHAR(256),
    CONSTRAINT court_name_type_pk PRIMARY KEY (court_name_type)
);

CREATE TABLE IF NOT EXISTS contact_method (
    contact_method_code VARCHAR(64) NOT NULL,
    contact_method_desc VARCHAR(256),
    contact_method_desc_cy VARCHAR(256),
    CONSTRAINT contact_method_pk PRIMARY KEY (contact_method_code)
);

CREATE TABLE IF NOT EXISTS contact_type (
    contact_type VARCHAR(64) NOT NULL,
    contact_type_desc VARCHAR(256),
    contact_type_desc_cy VARCHAR(256),
    CONSTRAINT contact_type_pk PRIMARY KEY (contact_type)
);

CREATE TABLE IF NOT EXISTS use_type (
    use_type VARCHAR(64) NOT NULL,
    use_type_desc VARCHAR(256),
    use_type_desc_cy VARCHAR(256),
    CONSTRAINT use_type_pk PRIMARY KEY (use_type)
);

CREATE TABLE IF NOT EXISTS address_type (
    address_type VARCHAR(64) NOT NULL,
    address_type_desc VARCHAR(256),
    address_type_desc_cy VARCHAR(256),
    CONSTRAINT address_type_pk PRIMARY KEY (address_type)
);

CREATE TABLE IF NOT EXISTS reference_code_type (
    reference_code_type VARCHAR(64) NOT NULL,
    reference_code_desc VARCHAR(256),
    reference_code_desc_cy VARCHAR(256),
    CONSTRAINT reference_code_type_pk PRIMARY KEY (reference_code_type)
);

CREATE TABLE IF NOT EXISTS url_type (
    url_type VARCHAR(64) NOT NULL,
    url_type_desc VARCHAR(256),
    url_type_desc_cy VARCHAR(256),
    CONSTRAINT url_type_pk PRIMARY KEY (url_type)
);
