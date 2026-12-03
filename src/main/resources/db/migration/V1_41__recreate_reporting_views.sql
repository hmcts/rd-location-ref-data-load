DROP VIEW IF EXISTS rdlocationreport.vw_court_status;
CREATE VIEW rdlocationreport.vw_court_status AS
SELECT court_status_code, court_status_desc, court_status_desc_cy
FROM court_status;

DROP VIEW IF EXISTS rdlocationreport.vw_court_venue_reference_code;
CREATE VIEW rdlocationreport.vw_court_venue_reference_code AS
SELECT mrd_venue_id, reference_code_type, reference_code
FROM court_venue_reference_code;

DROP VIEW IF EXISTS rdlocationreport.vw_court_name_type;
CREATE VIEW rdlocationreport.vw_court_name_type AS
SELECT court_name_type, court_name_type_desc, court_name_type_desc_cy
FROM court_name_type;

DROP VIEW IF EXISTS rdlocationreport.vw_court_venue_name;
CREATE VIEW rdlocationreport.vw_court_venue_name AS
SELECT mrd_venue_id, court_name_type, language_code, name
FROM court_venue_name;

DROP VIEW IF EXISTS rdlocationreport.vw_court_venue_address;
CREATE VIEW rdlocationreport.vw_court_venue_address AS
SELECT mrd_venue_id, address_type, language_code, address, post_code, uprn
FROM court_venue_address;

DROP VIEW IF EXISTS rdlocationreport.vw_contact_method;
CREATE VIEW rdlocationreport.vw_contact_method AS
SELECT contact_method_code, contact_method_desc, contact_method_desc_cy
FROM contact_method;

DROP VIEW IF EXISTS rdlocationreport.vw_contact_type;
CREATE VIEW rdlocationreport.vw_contact_type AS
SELECT contact_type, contact_type_desc, contact_type_desc_cy
FROM contact_type;

DROP VIEW IF EXISTS rdlocationreport.vw_court_venue_contact_details;
CREATE VIEW rdlocationreport.vw_court_venue_contact_details AS
SELECT mrd_venue_id, contact_method_code, contact_type, contact_detail
FROM court_venue_contact_details;

DROP VIEW IF EXISTS rdlocationreport.vw_use_type;
CREATE VIEW rdlocationreport.vw_use_type AS
SELECT use_type, use_type_desc, use_type_desc_cy
FROM use_type;

DROP VIEW IF EXISTS rdlocationreport.vw_address_type;
CREATE VIEW rdlocationreport.vw_address_type AS
SELECT address_type, address_type_desc, address_type_desc_cy
FROM address_type;

DROP VIEW IF EXISTS rdlocationreport.vw_reference_code_type;
CREATE VIEW rdlocationreport.vw_reference_code_type AS
SELECT reference_code_type, reference_code_desc, reference_code_desc_cy
FROM reference_code_type;

DROP VIEW IF EXISTS rdlocationreport.vw_url_type;
CREATE VIEW rdlocationreport.vw_url_type AS
SELECT url_type, url_type_desc, url_type_desc_cy
FROM url_type;

DROP VIEW IF EXISTS rdlocationreport.vw_court_venue_use_mapping;
CREATE VIEW rdlocationreport.vw_court_venue_use_mapping AS
SELECT mrd_venue_id, use_type
FROM court_venue_use_mapping;

DROP VIEW IF EXISTS rdlocationreport.vw_court_venue_url;
CREATE VIEW rdlocationreport.vw_court_venue_url AS
SELECT mrd_venue_id, url_type, url
FROM court_venue_url;

DROP VIEW IF EXISTS rdlocationreport.vw_court_venue;
CREATE VIEW rdlocationreport.vw_court_venue AS
SELECT site_en.name AS site_name, cv.region_id, cv.court_type_id, cv.cluster_id, cv.open_for_public,
       addr_en.address AS court_address, addr_en.post_code AS postcode,
       phone.contact_detail::VARCHAR(128) AS phone_number,
       cv.closed_date, court_location_code.reference_code::VARCHAR(8) AS court_location_code, cv.dx_address,
       site_cy.name AS welsh_site_name, addr_cy.address AS welsh_court_address,
       court_status.court_status_desc::VARCHAR(32) AS court_status,
       cv.court_open_date,
       court_en.name AS court_name, venue_en.name AS venue_name,
       (CASE WHEN use_case_management.use_type IS NOT NULL THEN 'Y' ELSE 'N' END)::VARCHAR(1)
           AS is_case_management_location,
       (CASE WHEN use_hearing.use_type IS NOT NULL THEN 'Y' ELSE 'N' END)::VARCHAR(1) AS is_hearing_location,
       venue_cy.name AS welsh_venue_name,
       (CASE WHEN use_temporary.use_type IS NOT NULL THEN 'Y' ELSE 'N' END)::VARCHAR(1)
           AS is_temporary_location,
       (CASE WHEN use_nightingale.use_type IS NOT NULL THEN 'Y' ELSE 'N' END)::VARCHAR(1)
           AS is_nightingale_court,
       cv.location_type, cv.parent_location, court_cy.name AS welsh_court_name,
       addr_en.uprn, venue_ou_code.reference_code AS venue_ou_code,
       cv.mrd_building_location_id, cv.mrd_venue_id,
       service_url.url AS service_url, fact_url.url AS fact_url, cv.epimms_id,
       ext_en.name::VARCHAR(80) AS external_short_name,
       ext_cy.name::VARCHAR(80) AS welsh_external_short_name, cv.service_code,
        cv.court_status_code, cv.district_registry_venue_id, cv.appeal_centre_venue_id,
        dr_site_en.name AS district_registry_site_name,
       dr_site_cy.name AS district_registry_welsh_site_name,
       dr_ext_en.name AS district_registry_external_short_name,
       dr_ext_cy.name AS district_registry_welsh_external_short_name,
       contact_email.contact_detail::VARCHAR(1024) AS contact_email,
       breathing_space.contact_detail::VARCHAR(1024) AS breathing_space_email,
       (use_district_registry.use_type IS NOT NULL) AS is_district_registry,
       (use_appeal_centre.use_type IS NOT NULL) AS is_appeal_centre,
       cv.mrd_created_time, cv.mrd_updated_time, cv.mrd_deleted_time
FROM court_venue cv
LEFT JOIN court_status
    ON court_status.court_status_code = cv.court_status_code
LEFT JOIN court_venue_reference_code court_location_code
    ON court_location_code.mrd_venue_id = cv.mrd_venue_id
   AND court_location_code.reference_code_type = 'COURT_LOCATION_CODE'
LEFT JOIN court_venue_reference_code venue_ou_code
    ON venue_ou_code.mrd_venue_id = cv.mrd_venue_id
   AND venue_ou_code.reference_code_type = 'VENUE_OU_CODE'
LEFT JOIN court_venue_url service_url
    ON service_url.mrd_venue_id = cv.mrd_venue_id
   AND service_url.url_type = 'SERVICE'
LEFT JOIN court_venue_url fact_url
    ON fact_url.mrd_venue_id = cv.mrd_venue_id
   AND fact_url.url_type = 'FACT'
LEFT JOIN court_venue_use_mapping use_case_management
    ON use_case_management.mrd_venue_id = cv.mrd_venue_id
   AND use_case_management.use_type = 'CASE_MANAGEMENT'
LEFT JOIN court_venue_use_mapping use_hearing
    ON use_hearing.mrd_venue_id = cv.mrd_venue_id
   AND use_hearing.use_type = 'HEARING'
LEFT JOIN court_venue_use_mapping use_temporary
    ON use_temporary.mrd_venue_id = cv.mrd_venue_id
   AND use_temporary.use_type = 'TEMPORARY'
LEFT JOIN court_venue_use_mapping use_nightingale
    ON use_nightingale.mrd_venue_id = cv.mrd_venue_id
   AND use_nightingale.use_type = 'NIGHTINGALE'
LEFT JOIN court_venue_use_mapping use_district_registry
    ON use_district_registry.mrd_venue_id = cv.mrd_venue_id
   AND use_district_registry.use_type = 'DISTRICT_REGISTRY'
LEFT JOIN court_venue_use_mapping use_appeal_centre
    ON use_appeal_centre.mrd_venue_id = cv.mrd_venue_id
   AND use_appeal_centre.use_type = 'APPEAL_CENTRE'
LEFT JOIN court_venue_address addr_en
    ON addr_en.mrd_venue_id = cv.mrd_venue_id
   AND addr_en.address_type = 'MAILING'
   AND addr_en.language_code = 'EN'
LEFT JOIN court_venue_address addr_cy
    ON addr_cy.mrd_venue_id = cv.mrd_venue_id
   AND addr_cy.address_type = 'MAILING'
   AND addr_cy.language_code = 'CY'
LEFT JOIN court_venue_contact_details phone
    ON phone.mrd_venue_id = cv.mrd_venue_id
   AND phone.contact_method_code = 'PHONE'
   AND phone.contact_type = 'CONTACT_SERVICE'
LEFT JOIN court_venue_contact_details contact_email
    ON contact_email.mrd_venue_id = cv.mrd_venue_id
   AND contact_email.contact_method_code = 'EMAIL'
   AND contact_email.contact_type = 'CONTACT_SERVICE'
LEFT JOIN court_venue_contact_details breathing_space
    ON breathing_space.mrd_venue_id = cv.mrd_venue_id
   AND breathing_space.contact_method_code = 'EMAIL'
   AND breathing_space.contact_type = 'BREATHING_SPACE'
LEFT JOIN court_venue_name site_en
    ON site_en.mrd_venue_id = cv.mrd_venue_id
   AND site_en.court_name_type = 'SITE'
   AND site_en.language_code = 'EN'
LEFT JOIN court_venue_name site_cy
    ON site_cy.mrd_venue_id = cv.mrd_venue_id
   AND site_cy.court_name_type = 'SITE'
   AND site_cy.language_code = 'CY'
LEFT JOIN court_venue_name court_en
    ON court_en.mrd_venue_id = cv.mrd_venue_id
   AND court_en.court_name_type = 'COURT'
   AND court_en.language_code = 'EN'
LEFT JOIN court_venue_name court_cy
    ON court_cy.mrd_venue_id = cv.mrd_venue_id
   AND court_cy.court_name_type = 'COURT'
   AND court_cy.language_code = 'CY'
LEFT JOIN court_venue_name venue_en
    ON venue_en.mrd_venue_id = cv.mrd_venue_id
   AND venue_en.court_name_type = 'VENUE'
   AND venue_en.language_code = 'EN'
LEFT JOIN court_venue_name venue_cy
    ON venue_cy.mrd_venue_id = cv.mrd_venue_id
   AND venue_cy.court_name_type = 'VENUE'
   AND venue_cy.language_code = 'CY'
LEFT JOIN court_venue_name ext_en
    ON ext_en.mrd_venue_id = cv.mrd_venue_id
   AND ext_en.court_name_type = 'EXTERNAL_SHORT'
   AND ext_en.language_code = 'EN'
LEFT JOIN court_venue_name ext_cy
    ON ext_cy.mrd_venue_id = cv.mrd_venue_id
   AND ext_cy.court_name_type = 'EXTERNAL_SHORT'
   AND ext_cy.language_code = 'CY'
LEFT JOIN court_venue_name dr_site_en
    ON dr_site_en.mrd_venue_id = cv.mrd_venue_id
   AND dr_site_en.court_name_type = 'DISTRICT_REGISTRY_SITE'
   AND dr_site_en.language_code = 'EN'
LEFT JOIN court_venue_name dr_site_cy
    ON dr_site_cy.mrd_venue_id = cv.mrd_venue_id
   AND dr_site_cy.court_name_type = 'DISTRICT_REGISTRY_SITE'
   AND dr_site_cy.language_code = 'CY'
LEFT JOIN court_venue_name dr_ext_en
    ON dr_ext_en.mrd_venue_id = cv.mrd_venue_id
   AND dr_ext_en.court_name_type = 'DISTRICT_REGISTRY_EXTERNAL_SHORT'
   AND dr_ext_en.language_code = 'EN'
LEFT JOIN court_venue_name dr_ext_cy
    ON dr_ext_cy.mrd_venue_id = cv.mrd_venue_id
   AND dr_ext_cy.court_name_type = 'DISTRICT_REGISTRY_EXTERNAL_SHORT'
   AND dr_ext_cy.language_code = 'CY';
