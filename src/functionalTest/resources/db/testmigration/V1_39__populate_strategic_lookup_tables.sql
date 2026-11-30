INSERT INTO court_name_type (court_name_type, court_name_type_desc, court_name_type_desc_cy)
VALUES
    ('SITE', 'Site', NULL),
    ('COURT', 'Court', NULL),
    ('VENUE', 'Venue', NULL),
    ('EXTERNAL_SHORT', 'External Short', NULL),
    ('DISTRICT_REGISTRY_SITE', 'District Registry Site', NULL),
    ('DISTRICT_REGISTRY_EXTERNAL_SHORT', 'District Registry External Short', NULL)
ON CONFLICT (court_name_type) DO UPDATE
SET court_name_type_desc = EXCLUDED.court_name_type_desc,
    court_name_type_desc_cy = EXCLUDED.court_name_type_desc_cy;

INSERT INTO court_type (
    court_type_id,
    court_type,
    welsh_court_type,
    created_time,
    updated_time,
    mrd_created_time,
    mrd_updated_time,
    mrd_deleted_time
)
VALUES
    ('1', 'Admin Court', NULL, NOW() AT TIME ZONE 'utc', NOW() AT TIME ZONE 'utc', '2022-04-01 02:00:00', '2022-04-01 02:00:00', NULL),
    ('2', 'Admiralty and Commercial Court', NULL, NOW() AT TIME ZONE 'utc', NOW() AT TIME ZONE 'utc', '2022-04-01 02:00:00', '2022-04-01 02:00:00', NULL),
    ('3', 'Agricultural Land and Drainage Tribunal', NULL, NOW() AT TIME ZONE 'utc', NOW() AT TIME ZONE 'utc', '2022-04-01 02:00:00', '2022-04-01 02:00:00', NULL),
    ('4', 'Asylum Support Appeals', NULL, NOW() AT TIME ZONE 'utc', NOW() AT TIME ZONE 'utc', '2022-04-01 02:00:00', '2022-04-01 02:00:00', NULL),
    ('5', 'Bankruptcy Court (High Court)', NULL, NOW() AT TIME ZONE 'utc', NOW() AT TIME ZONE 'utc', '2022-04-01 02:00:00', '2022-04-01 02:00:00', NULL)
ON CONFLICT (court_type_id) DO UPDATE
SET court_type = EXCLUDED.court_type,
    welsh_court_type = EXCLUDED.welsh_court_type,
    updated_time = EXCLUDED.updated_time,
    mrd_updated_time = EXCLUDED.mrd_updated_time,
    mrd_deleted_time = EXCLUDED.mrd_deleted_time;

INSERT INTO contact_type (contact_type, contact_type_desc, contact_type_desc_cy)
VALUES
    ('CONTACT_SERVICE', 'Contact Service', NULL),
    ('BREATHING_SPACE', 'Breathing Space', NULL),
    ('GENERAL', 'General Enquiry', NULL),
    ('ADMIN', 'Administration', NULL),
    ('SUPPORT', 'Support Enquiry', NULL)
ON CONFLICT (contact_type) DO UPDATE
SET contact_type_desc = EXCLUDED.contact_type_desc,
    contact_type_desc_cy = EXCLUDED.contact_type_desc_cy;

INSERT INTO contact_method (contact_method_code, contact_method_desc, contact_method_desc_cy)
VALUES
    ('PHONE', 'Phone', NULL),
    ('EMAIL', 'Email', NULL)
ON CONFLICT (contact_method_code) DO UPDATE
SET contact_method_desc = EXCLUDED.contact_method_desc,
    contact_method_desc_cy = EXCLUDED.contact_method_desc_cy;

INSERT INTO use_type (use_type, use_type_desc, use_type_desc_cy)
VALUES
    ('CASE_MANAGEMENT', 'Case Management Location', NULL),
    ('HEARING', 'Hearing Location', NULL),
    ('TEMPORARY', 'Temporary Location', NULL),
    ('NIGHTINGALE', 'Nightingale Court', NULL),
    ('DISTRICT_REGISTRY', 'District Registry', NULL),
    ('APPEAL_CENTRE', 'Appeal Centre', NULL)
ON CONFLICT (use_type) DO UPDATE
SET use_type_desc = EXCLUDED.use_type_desc,
    use_type_desc_cy = EXCLUDED.use_type_desc_cy;

INSERT INTO address_type (address_type, address_type_desc, address_type_desc_cy)
VALUES
    ('MAILING', 'Mailing Address', NULL)
ON CONFLICT (address_type) DO UPDATE
SET address_type_desc = EXCLUDED.address_type_desc,
    address_type_desc_cy = EXCLUDED.address_type_desc_cy;

INSERT INTO reference_code_type (reference_code_type, reference_code_desc, reference_code_desc_cy)
VALUES
    ('COURT_LOCATION_CODE', 'Court Location Code', NULL),
    ('VENUE_OU_CODE', 'Venue OU Code', NULL)
ON CONFLICT (reference_code_type) DO UPDATE
SET reference_code_desc = EXCLUDED.reference_code_desc,
    reference_code_desc_cy = EXCLUDED.reference_code_desc_cy;

INSERT INTO url_type (url_type, url_type_desc, url_type_desc_cy)
VALUES
    ('SERVICE', 'Service URL', NULL),
    ('FACT', 'FACT URL', NULL)
ON CONFLICT (url_type) DO UPDATE
SET url_type_desc = EXCLUDED.url_type_desc,
    url_type_desc_cy = EXCLUDED.url_type_desc_cy;
