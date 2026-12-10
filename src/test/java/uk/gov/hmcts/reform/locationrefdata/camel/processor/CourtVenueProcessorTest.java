package uk.gov.hmcts.reform.locationrefdata.camel.processor;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.apache.camel.CamelContext;
import org.apache.camel.Exchange;
import org.apache.camel.impl.DefaultCamelContext;
import org.apache.camel.support.DefaultExchange;
import org.apache.commons.lang3.tuple.Pair;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.transaction.PlatformTransactionManager;
import org.testcontainers.shaded.com.google.common.collect.ImmutableList;
import uk.gov.hmcts.reform.data.ingestion.camel.exception.RouteFailedException;
import uk.gov.hmcts.reform.data.ingestion.camel.route.beans.RouteProperties;
import uk.gov.hmcts.reform.data.ingestion.camel.validator.JsrValidatorInitializer;
import uk.gov.hmcts.reform.locationrefdata.camel.binder.CourtVenue;
import uk.gov.hmcts.reform.locationrefdata.configuration.DataQualityCheckConfiguration;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.util.ReflectionTestUtils.setField;
import static uk.gov.hmcts.reform.data.ingestion.camel.util.MappingConstants.FAILURE;
import static uk.gov.hmcts.reform.data.ingestion.camel.util.MappingConstants.ROUTE_DETAILS;
import static uk.gov.hmcts.reform.locationrefdata.camel.constants.LrdDataLoadConstants.APPEAL_CENTRE_VENUE_ID;
import static uk.gov.hmcts.reform.locationrefdata.camel.constants.LrdDataLoadConstants.APPEAL_CENTRE_VENUE_ID_NOT_EXISTS;
import static uk.gov.hmcts.reform.locationrefdata.camel.constants.LrdDataLoadConstants.DISTRICT_REGISTRY_VENUE_ID;
import static uk.gov.hmcts.reform.locationrefdata.camel.constants.LrdDataLoadConstants.DISTRICT_REGISTRY_VENUE_ID_NOT_EXISTS;
import static uk.gov.hmcts.reform.locationrefdata.camel.constants.LrdDataLoadConstants.SERVICE_CODE;
import static uk.gov.hmcts.reform.locationrefdata.camel.constants.LrdDataLoadConstants.SERVICE_CODE_BLANK;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("unchecked")
class CourtVenueProcessorTest {

    @Spy
    private CourtVenueProcessor processor = new CourtVenueProcessor();

    CamelContext camelContext = new DefaultCamelContext();

    Exchange exchange = new DefaultExchange(camelContext);

    @Spy
    JsrValidatorInitializer<CourtVenue> courtVenueJsrValidatorInitializer = new JsrValidatorInitializer<>();

    @Mock
    JdbcTemplate jdbcTemplate;

    @Mock
    PlatformTransactionManager platformTransactionManager;

    @Mock
    ConfigurableListableBeanFactory configurableListableBeanFactory;

    @Mock
    ConfigurableApplicationContext applicationContext;

    @Mock
    DataQualityCheckConfiguration dataQualityCheckConfiguration = new DataQualityCheckConfiguration();

    MockEnvironment environment = new MockEnvironment();

    private static final List<Pair<String, Long>> ZERO_BYTE_CHARACTER_RECORDS = List.of(
        Pair.of("123::123", null),
        Pair.of("2::2", null));

    private static final List<String> ZERO_BYTE_CHARACTERS = List.of("\u200B", " ");

    @BeforeEach
    public void init() {
        new CourtVenueFileDataStore().reset("default");
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        Validator validator = factory.getValidator();
        setField(dataQualityCheckConfiguration, "zeroByteCharacters", ZERO_BYTE_CHARACTERS);
        setField(courtVenueJsrValidatorInitializer, "validator", validator);
        setField(courtVenueJsrValidatorInitializer, "camelContext", camelContext);
        setField(processor, "jdbcTemplate", jdbcTemplate);
        setField(courtVenueJsrValidatorInitializer, "jdbcTemplate", jdbcTemplate);
        setField(courtVenueJsrValidatorInitializer, "platformTransactionManager",
            platformTransactionManager
        );
        setField(processor, "courtVenueJsrValidatorInitializer", courtVenueJsrValidatorInitializer);
        setField(processor, "logComponentName", "testlogger");
        setField(processor, "dataQualityCheckConfiguration",
            dataQualityCheckConfiguration);
        setField(processor, "regionQuery", "ids");
        setField(processor, "clusterQuery", "ids");
        setField(processor, "epimsIdQuery", "ids");
        setField(processor, "mrdBuildingLocationIdQuery", "mrdBuildingLocationIds");
        setField(processor, "courtTypeIdQuery", "ids");
        setField(processor, "serviceCodeQuery", "serviceCodes");
        setField(processor, "courtVenueMrdVenueServiceQuery", "courtVenueMrdVenueServiceCodes");
        setField(processor, "applicationContext", applicationContext);
        setField(processor, "environment", environment);
        RouteProperties routeProperties = new RouteProperties();
        routeProperties.setFileName("test");
        exchange.getIn().setHeader(ROUTE_DETAILS, routeProperties);
    }

    @Test
    void testProcess() throws Exception {
        List<CourtVenue> expectedCourtVenues = getValidCourtVenues();

        exchange.getIn().setBody(expectedCourtVenues);
        doNothing().when(processor).audit(courtVenueJsrValidatorInitializer, exchange);
        setJdbcTemplateResponse();
        processor.process(exchange);
        verify(processor, times(1)).process(exchange);

        List<CourtVenue> actualCourtVenues = (List<CourtVenue>) exchange.getMessage().getBody();

        assertThat(actualCourtVenues)
            .hasSize(2)
            .hasSameElementsAs(expectedCourtVenues);
    }

    @Test
    void testProcessWithValidAndInvalidCourtVenues() throws Exception {
        List<CourtVenue> courtVenues = new ArrayList<>();
        courtVenues.addAll(getInvalidCourtVenues());
        courtVenues.addAll(getValidCourtVenues());

        exchange.getIn().setBody(courtVenues);
        doNothing().when(processor).audit(courtVenueJsrValidatorInitializer, exchange);
        setJdbcTemplateResponse();
        processor.process(exchange);
        verify(processor, times(1)).process(exchange);

        List<CourtVenue> actualCourtVenues = (List<CourtVenue>) exchange.getMessage().getBody();

        assertThat(actualCourtVenues)
            .hasSize(2)
            .usingRecursiveComparison().isEqualTo(getValidCourtVenues());
    }

    @Test
    void testProcessWithValidAndInvalidCourtVenues_Invalid_Region_Cluster_EpimsId() throws Exception {
        List<CourtVenue> courtVenues = new ArrayList<>();
        courtVenues.add(
            CourtVenue.builder()
                .epimsId("4")
                .courtName("Test Court Name")
                .courtStatus("Open")
                .courtOpenDate("12/12/2012")
                .regionId("abc")
                .courtTypeId("2")
                .clusterId("3")
                .openForPublic("Yes")
                .courtAddress("Test Court Address")
                .postcode("ABC 123")
                .phoneNumber("12343434")
                .closedDate("12/03/2021")
                .courtLocationCode("12AB")
                .mrdVenueId("MRD-AAA-4")
                .serviceCode("AAA1")
                .dxAddress("Test Dx Address")
                .welshSiteName("Test Welsh Site Name")
                .welshCourtAddress("Test Welsh Court Address")
                .siteName("test site")
                .build()
        );
        courtVenues.addAll(getValidCourtVenues());

        exchange.getIn().setBody(courtVenues);
        doNothing().when(processor).audit(courtVenueJsrValidatorInitializer, exchange);
        setJdbcTemplateResponse();
        when((applicationContext).getBeanFactory()).thenReturn(configurableListableBeanFactory);
        processor.process(exchange);
        verify(processor, times(1)).process(exchange);

        List<CourtVenue> actualCourtVenues = (List<CourtVenue>) exchange.getMessage().getBody();

        assertThat(actualCourtVenues)
            .hasSize(2)
            .hasSameElementsAs(getValidCourtVenues());

        // testProcessWithValidAndInvalidCourtVenues_InvalidClusterId
        List<CourtVenue> courtVenues1 = new ArrayList<>();
        courtVenues1.add(
            CourtVenue.builder()
                .epimsId("4")
                .courtName("Test Court Name")
                .courtStatus("Open")
                .courtOpenDate("12/12/2012")
                .regionId("123")
                .courtTypeId("2")
                .clusterId("abc")
                .openForPublic("Yes")
                .courtAddress("Test Court Address")
                .postcode("ABC 123")
                .phoneNumber("12343434")
                .closedDate("12/03/2021")
                .courtLocationCode("12AB")
                .mrdVenueId("MRD-AAA-4")
                .serviceCode("AAA1")
                .dxAddress("Test Dx Address")
                .welshSiteName("Test Welsh Site Name")
                .welshCourtAddress("Test Welsh Court Address")
                .siteName("test site")
                .build()
        );
        courtVenues1.addAll(getValidCourtVenues());

        exchange.getIn().setBody(courtVenues1);
        doNothing().when(processor).audit(courtVenueJsrValidatorInitializer, exchange);
        setJdbcTemplateResponse();
        when((applicationContext).getBeanFactory()).thenReturn(configurableListableBeanFactory);
        processor.process(exchange);
        verify(processor, times(2)).process(exchange);

        List<CourtVenue> actualCourtVenues1 = (List<CourtVenue>) exchange.getMessage().getBody();

        assertThat(actualCourtVenues1)
            .hasSize(2)
            .hasSameElementsAs(getValidCourtVenues());

        // testProcessWithValidAndInvalidCourtVenues_InvalidEpimmsId()

        List<CourtVenue> courtVenues2 = new ArrayList<>();
        courtVenues2.add(
            CourtVenue.builder()
                .epimsId("epims123")
                .courtName("Test Court Name")
                .courtStatus("Open")
                .courtOpenDate("12/12/2012")
                .regionId("123")
                .courtTypeId("2")
                .clusterId("1")
                .openForPublic("Yes")
                .courtAddress("Test Court Address")
                .postcode("ABC 123")
                .phoneNumber("12343434")
                .closedDate("12/03/2021")
                .courtLocationCode("12AB")
                .mrdVenueId("MRD-AAA-4")
                .serviceCode("AAA1")
                .dxAddress("Test Dx Address")
                .welshSiteName("Test Welsh Site Name")
                .welshCourtAddress("Test Welsh Court Address")
                .siteName("test site")
                .build()
        );
        courtVenues2.addAll(getValidCourtVenues());

        exchange.getIn().setBody(courtVenues2);
        doNothing().when(processor).audit(courtVenueJsrValidatorInitializer, exchange);
        setJdbcTemplateResponse();
        setJdbcTemplateResponse();
        when((applicationContext).getBeanFactory()).thenReturn(configurableListableBeanFactory);
        processor.process(exchange);
        verify(processor, times(3)).process(exchange);

        List<CourtVenue> actualCourtVenues2 = (List<CourtVenue>) exchange.getMessage().getBody();

        assertThat(actualCourtVenues2)
            .hasSize(2)
            .hasSameElementsAs(getValidCourtVenues());
    }

    @Test
    void testProcessWithValidAndInvalidCourtVenues_InvalidCourtTypeId() throws Exception {
        List<CourtVenue> courtVenues = new ArrayList<>();
        courtVenues.add(
            CourtVenue.builder()
                .epimsId("4")
                .courtName("Test Court Name")
                .courtStatus("Open")
                .courtOpenDate("12/12/2012")
                .regionId("123")
                .courtTypeId("200000000")
                .clusterId("1")
                .openForPublic("Yes")
                .courtAddress("Test Court Address")
                .postcode("ABC 123")
                .phoneNumber("12343434")
                .closedDate("12/03/2021")
                .courtLocationCode("12AB")
                .mrdVenueId("MRD-AAA-4")
                .serviceCode("AAA1")
                .dxAddress("Test Dx Address")
                .welshSiteName("Test Welsh Site Name")
                .welshCourtAddress("Test Welsh Court Address")
                .siteName("test site")
                .build()
        );
        courtVenues.addAll(getValidCourtVenues());

        exchange.getIn().setBody(courtVenues);
        doNothing().when(processor).audit(courtVenueJsrValidatorInitializer, exchange);
        setJdbcTemplateResponse();
        when((applicationContext).getBeanFactory()).thenReturn(configurableListableBeanFactory);
        processor.process(exchange);
        verify(processor, times(1)).process(exchange);

        List<CourtVenue> actualCourtVenues = (List<CourtVenue>) exchange.getMessage().getBody();

        assertThat(actualCourtVenues)
            .hasSize(2)
            .hasSameElementsAs(getValidCourtVenues());
    }

    @Test
    void testProcessWithValidAndInvalidCourtVenues_InvalidServiceCode() throws Exception {
        List<CourtVenue> courtVenues = new ArrayList<>();
        courtVenues.add(
            CourtVenue.builder()
                .epimsId("1")
                .courtName("Test Court Name")
                .courtStatus("Open")
                .courtOpenDate("12/12/2012")
                .regionId("123")
                .courtTypeId("2")
                .clusterId("1")
                .mrdVenueId("MRD-AAA-3")
                .serviceCode("AAA9")
                .openForPublic("Yes")
                .courtAddress("Test Court Address")
                .postcode("ABC 123")
                .phoneNumber("12343434")
                .closedDate("12/03/2021")
                .courtLocationCode("12AB")
                .dxAddress("Test Dx Address")
                .welshSiteName("Test Welsh Site Name")
                .welshCourtAddress("Test Welsh Court Address")
                .siteName("test site")
                .build()
        );
        courtVenues.addAll(getValidCourtVenues());

        exchange.getIn().setBody(courtVenues);
        doNothing().when(processor).audit(courtVenueJsrValidatorInitializer, exchange);
        setJdbcTemplateResponse();
        when((applicationContext).getBeanFactory()).thenReturn(configurableListableBeanFactory);
        processor.process(exchange);
        verify(processor, times(1)).process(exchange);
        verify(jdbcTemplate, times(1)).queryForList("serviceCodes", String.class);

        List<CourtVenue> actualCourtVenues = (List<CourtVenue>) exchange.getMessage().getBody();

        assertThat(actualCourtVenues)
            .hasSize(2)
            .hasSameElementsAs(getValidCourtVenues());
    }

    @Test
    void testProcessWithInvalidCourtVenues() throws Exception {
        List<CourtVenue> courtVenues = getInvalidCourtVenues();

        exchange.getIn().setBody(courtVenues);
        doNothing().when(processor).audit(courtVenueJsrValidatorInitializer, exchange);
        assertThrows(RouteFailedException.class, () -> processor.process(exchange));

        verify(processor, times(1)).process(exchange);
    }

    @Test
    @DisplayName("Test for 0 byte characters in record")
    void testCourtVenueCsv_0byte_characters() throws Exception {
        List<CourtVenue> courtVenuesList = new ArrayList<CourtVenue>();
        courtVenuesList.addAll(getZeroDataCourtVenues());

        exchange.getIn().setBody(courtVenuesList);

        doNothing().when(processor).audit(courtVenueJsrValidatorInitializer, exchange);

        when(((ConfigurableApplicationContext)applicationContext).getBeanFactory())
            .thenReturn(configurableListableBeanFactory);
        when((processor).validate(courtVenueJsrValidatorInitializer,courtVenuesList))
            .thenReturn(courtVenuesList);
        doNothing().when(processor).filterCourtVenuesForForeignKeyViolations(courtVenuesList, exchange);
        when(dataQualityCheckConfiguration.getZeroByteCharacters()).thenReturn(ImmutableList.of("\u200B"," "));
        processor.process(exchange);
        verify(processor, times(1)).process(exchange);

        List<CourtVenue> actualCourtVenueList = (List<CourtVenue>) exchange.getMessage().getBody();

        Assertions.assertEquals(2, actualCourtVenueList.size());
        verify(courtVenueJsrValidatorInitializer, times(1))
            .auditJsrExceptions(eq(ZERO_BYTE_CHARACTER_RECORDS),
                eq(null),
                eq("Zero byte characters identified - check source file"),
                eq(exchange));

    }

    @Test
    void testProcessWithSingleInvalidCourtVenue_InvalidRegionId() throws Exception {
        List<CourtVenue> courtVenues = ImmutableList.of(
            CourtVenue.builder()
                .epimsId("1")
                .courtName("Test Court Name")
                .courtStatus("Open")
                .courtOpenDate("12/12/2012")
                .regionId("abc")
                .courtTypeId("2")
                .clusterId("3")
                .openForPublic("Yes")
                .courtAddress("Test Court Address")
                .postcode("ABC 123")
                .phoneNumber("12343434")
                .closedDate("12/03/2021")
                .courtLocationCode("12AB")
                .mrdVenueId("MRD-AAA-1")
                .serviceCode("AAA1")
                .dxAddress("Test Dx Address")
                .welshSiteName("Test Welsh Site Name")
                .welshCourtAddress("Test Welsh Court Address")
                .siteName("test site")
                .build());

        exchange.getIn().setBody(courtVenues);
        doNothing().when(processor).audit(courtVenueJsrValidatorInitializer, exchange);
        setJdbcTemplateResponse();
        assertThrows(RouteFailedException.class, () -> processor.process(exchange));

        verify(processor, times(1)).process(exchange);
    }

    @Test
    void testProcessWithSingleInvalidCourtVenue_InvalidClusterId() throws Exception {
        List<CourtVenue> courtVenues = ImmutableList.of(
            CourtVenue.builder()
                .epimsId("1")
                .courtName("Test Court Name")
                .courtStatus("Open")
                .courtOpenDate("12/12/2012")
                .regionId("1")
                .courtTypeId("2")
                .clusterId("abc")
                .openForPublic("Yes")
                .courtAddress("Test Court Address")
                .postcode("ABC 123")
                .phoneNumber("12343434")
                .closedDate("12/03/2021")
                .courtLocationCode("12AB")
                .mrdVenueId("MRD-AAA-1")
                .serviceCode("AAA1")
                .dxAddress("Test Dx Address")
                .welshSiteName("Test Welsh Site Name")
                .welshCourtAddress("Test Welsh Court Address")
                .siteName("test site")
                .build());

        exchange.getIn().setBody(courtVenues);
        doNothing().when(processor).audit(courtVenueJsrValidatorInitializer, exchange);
        setJdbcTemplateResponse();
        assertThrows(RouteFailedException.class, () -> processor.process(exchange));

        verify(processor, times(1)).process(exchange);
    }

    @Test
    void testProcessWithSingleInvalidCourtVenue_InvalidEpimmsId() throws Exception {
        List<CourtVenue> courtVenues = ImmutableList.of(
            CourtVenue.builder()
                .epimsId("abc")
                .courtName("Test Court Name")
                .courtStatus("Open")
                .courtOpenDate("12/12/2012")
                .regionId("1")
                .courtTypeId("2")
                .clusterId("1")
                .openForPublic("Yes")
                .courtAddress("Test Court Address")
                .postcode("ABC 123")
                .phoneNumber("12343434")
                .closedDate("12/03/2021")
                .courtLocationCode("12AB")
                .mrdVenueId("MRD-AAA-1")
                .serviceCode("AAA1")
                .dxAddress("Test Dx Address")
                .welshSiteName("Test Welsh Site Name")
                .welshCourtAddress("Test Welsh Court Address")
                .siteName("test site")
                .build());

        exchange.getIn().setBody(courtVenues);
        doNothing().when(processor).audit(courtVenueJsrValidatorInitializer, exchange);
        setJdbcTemplateResponse();
        assertThrows(RouteFailedException.class, () -> processor.process(exchange));

        verify(processor, times(1)).process(exchange);
    }

    @Test
    void testProcessWithSingleInvalidCourtVenue_InvalidCourtTypeId() throws Exception {
        List<CourtVenue> courtVenues = ImmutableList.of(
            CourtVenue.builder()
                .epimsId("1")
                .courtName("Test Court Name")
                .courtStatus("Open")
                .courtOpenDate("12/12/2012")
                .regionId("1")
                .courtTypeId("20000000")
                .clusterId("1")
                .openForPublic("Yes")
                .courtAddress("Test Court Address")
                .postcode("ABC 123")
                .phoneNumber("12343434")
                .closedDate("12/03/2021")
                .courtLocationCode("12AB")
                .mrdVenueId("MRD-AAA-1")
                .serviceCode("AAA1")
                .dxAddress("Test Dx Address")
                .welshSiteName("Test Welsh Site Name")
                .welshCourtAddress("Test Welsh Court Address")
                .siteName("test site")
                .build());

        exchange.getIn().setBody(courtVenues);
        doNothing().when(processor).audit(courtVenueJsrValidatorInitializer, exchange);
        setJdbcTemplateResponse();
        assertThrows(RouteFailedException.class, () -> processor.process(exchange));

        verify(processor, times(1)).process(exchange);
    }

    @Test
    void testProcessWithSingleInvalidCourtVenue_InvalidServiceCode() throws Exception {
        List<CourtVenue> courtVenues = ImmutableList.of(
            CourtVenue.builder()
                .epimsId("1")
                .courtName("Test Court Name")
                .courtStatus("Open")
                .courtOpenDate("12/12/2012")
                .regionId("1")
                .courtTypeId("2")
                .clusterId("1")
                .mrdVenueId("MRD-AAA-1")
                .serviceCode("AAA9")
                .openForPublic("Yes")
                .courtAddress("Test Court Address")
                .postcode("ABC 123")
                .phoneNumber("12343434")
                .closedDate("12/03/2021")
                .courtLocationCode("12AB")
                .dxAddress("Test Dx Address")
                .welshSiteName("Test Welsh Site Name")
                .welshCourtAddress("Test Welsh Court Address")
                .siteName("test site")
                .build());

        exchange.getIn().setBody(courtVenues);
        doNothing().when(processor).audit(courtVenueJsrValidatorInitializer, exchange);
        setJdbcTemplateResponse();
        assertThrows(RouteFailedException.class, () -> processor.process(exchange));

        verify(processor, times(1)).process(exchange);
        verify(jdbcTemplate, times(1)).queryForList("serviceCodes", String.class);
    }

    @Test
    void testProcessFiltersCourtVenueWithNonExistentParentLocation() throws Exception {
        CourtVenue invalidCourtVenue = courtVenueWithReferences("AAA1", "999", "MRD-AAA-1", "MRD-AAA-1");

        assertInvalidReferenceIsFiltered(invalidCourtVenue);
    }

    @Test
    void testProcessFiltersCourtVenueWithParentLocationFromAnotherService() throws Exception {
        CourtVenue invalidCourtVenue = courtVenueWithReferences("AAA2", "1", "MRD-AAA-2", "MRD-AAA-2");

        assertInvalidReferenceIsFiltered(invalidCourtVenue);
    }

    @Test
    void testProcessRejectsCourtVenueWithDistrictRegistryFromAnotherService() throws Exception {
        CourtVenue invalidCourtVenue = courtVenueWithReferences("AAA1", "1", "MRD-AAA-2", "MRD-AAA-1");

        assertInvalidReferenceFails(invalidCourtVenue);
    }

    @Test
    void testProcessRejectsCourtVenueWithNonExistentAppealCentre() throws Exception {
        CourtVenue invalidCourtVenue = courtVenueWithReferences("AAA2", "2", "MRD-AAA-2", "MRD-AAA-999");

        assertInvalidReferenceFails(invalidCourtVenue);
    }

    @Test
    void testProcessReportsInvalidDistrictRegistryVenueIdWithRowAndField() throws Exception {
        CourtVenue invalidCourtVenue = courtVenueWithReferences("AAA1", "1", "MRD-AAA-999", "MRD-AAA-1");
        setField(invalidCourtVenue, "rowId", 42L);

        assertInvalidReferenceFails(invalidCourtVenue);

        verify(courtVenueJsrValidatorInitializer).auditJsrExceptions(
            eq(List.of(Pair.of("4", 42L))),
            eq(DISTRICT_REGISTRY_VENUE_ID),
            eq(DISTRICT_REGISTRY_VENUE_ID_NOT_EXISTS),
            eq(exchange)
        );
    }

    @Test
    void testProcessReportsInvalidAppealCentreVenueIdWithRowAndField() throws Exception {
        CourtVenue invalidCourtVenue = courtVenueWithReferences("AAA1", "1", "MRD-AAA-1", "MRD-AAA-999");
        setField(invalidCourtVenue, "rowId", 42L);

        assertInvalidReferenceFails(invalidCourtVenue);

        verify(courtVenueJsrValidatorInitializer).auditJsrExceptions(
            eq(List.of(Pair.of("4", 42L))),
            eq(APPEAL_CENTRE_VENUE_ID),
            eq(APPEAL_CENTRE_VENUE_ID_NOT_EXISTS),
            eq(exchange)
        );
    }

    @Test
    void testProcessKeepsReferencesToExistingMrdVenuesForSameService() throws Exception {
        CourtVenue venueWithExistingReferences =
            courtVenueWithReferences("AAA1", "1", "MRD-AAA-3", "MRD-AAA-3");
        List<CourtVenue> courtVenues = new ArrayList<>(getValidCourtVenues());
        courtVenues.add(venueWithExistingReferences);

        exchange.getIn().setBody(courtVenues);
        doNothing().when(processor).audit(courtVenueJsrValidatorInitializer, exchange);
        setJdbcTemplateResponse();
        processor.process(exchange);

        List<CourtVenue> actualCourtVenues = (List<CourtVenue>) exchange.getMessage().getBody();

        assertThat(actualCourtVenues)
            .hasSize(3)
            .hasSameElementsAs(courtVenues);
    }

    @Test
    void testProcessKeepsCourtVenueWithValidReferences() throws Exception {
        CourtVenue courtVenueWithReferences =
            courtVenueWithReferences("AAA2", "2", "MRD-AAA-2", "MRD-AAA-2");
        List<CourtVenue> courtVenues = new ArrayList<>(getValidCourtVenues());
        courtVenues.add(courtVenueWithReferences);

        exchange.getIn().setBody(courtVenues);
        doNothing().when(processor).audit(courtVenueJsrValidatorInitializer, exchange);
        setJdbcTemplateResponse();
        processor.process(exchange);

        List<CourtVenue> actualCourtVenues = (List<CourtVenue>) exchange.getMessage().getBody();

        assertThat(actualCourtVenues)
            .hasSize(3)
            .hasSameElementsAs(courtVenues);
    }

    @Test
    void testProcessFiltersCourtVenueWithNonExistentMrdBuildingLocationId() throws Exception {
        CourtVenue invalidCourtVenue = courtVenueWithReferences("AAA1", "1", "MRD-AAA-1", "MRD-AAA-1");
        invalidCourtVenue.setMrdBuildingLocationId("999");

        assertInvalidReferenceIsFiltered(invalidCourtVenue);
    }

    @Test
    void testProcessRejectsDuplicateMrdVenueIdsInSameChunk() {
        List<CourtVenue> courtVenues = new ArrayList<>(getValidCourtVenues());
        courtVenues.get(1).setMrdVenueId(courtVenues.get(0).getMrdVenueId());

        exchange.getIn().setBody(courtVenues);
        setJdbcTemplateResponse();
        when(applicationContext.getBeanFactory()).thenReturn(configurableListableBeanFactory);

        assertThrows(RouteFailedException.class, () -> processor.process(exchange));
        verify(processor, times(1)).setFileStatus(exchange, applicationContext, FAILURE);
    }

    @Test
    void testProcessRejectsDuplicateMrdVenueIdsAcrossChunks() throws Exception {
        List<CourtVenue> firstChunk = new ArrayList<>();
        firstChunk.add(getValidCourtVenues().get(0));

        exchange.setProperty(Exchange.SPLIT_INDEX, 0);
        exchange.getIn().setBody(firstChunk);
        doNothing().when(processor).audit(courtVenueJsrValidatorInitializer, exchange);
        setJdbcTemplateResponse();
        processor.process(exchange);

        CourtVenue duplicate = getValidCourtVenues().get(1);
        duplicate.setMrdVenueId(firstChunk.get(0).getMrdVenueId());
        List<CourtVenue> secondChunk = new ArrayList<>();
        secondChunk.add(duplicate);

        exchange.setProperty(Exchange.SPLIT_INDEX, 1);
        exchange.getIn().setBody(secondChunk);
        when(applicationContext.getBeanFactory()).thenReturn(configurableListableBeanFactory);

        assertThrows(RouteFailedException.class, () -> processor.process(exchange));
        verify(processor, times(1)).setFileStatus(exchange, applicationContext, FAILURE);
    }

    private void assertInvalidReferenceIsFiltered(CourtVenue invalidCourtVenue) throws Exception {
        List<CourtVenue> courtVenues = new ArrayList<>(getValidCourtVenues());
        courtVenues.add(invalidCourtVenue);

        exchange.getIn().setBody(courtVenues);
        doNothing().when(processor).audit(courtVenueJsrValidatorInitializer, exchange);
        setJdbcTemplateResponse();
        when((applicationContext).getBeanFactory()).thenReturn(configurableListableBeanFactory);
        processor.process(exchange);

        List<CourtVenue> actualCourtVenues = (List<CourtVenue>) exchange.getMessage().getBody();

        assertThat(actualCourtVenues)
            .hasSize(2)
            .hasSameElementsAs(getValidCourtVenues());
    }

    private void assertInvalidReferenceFails(CourtVenue invalidCourtVenue) throws Exception {
        List<CourtVenue> courtVenues = new ArrayList<>(getValidCourtVenues());
        courtVenues.add(invalidCourtVenue);

        exchange.getIn().setBody(courtVenues);
        doNothing().when(processor).audit(courtVenueJsrValidatorInitializer, exchange);
        doNothing().when(processor).setFileStatus(exchange, applicationContext, FAILURE);
        setJdbcTemplateResponse();

        assertThrows(RouteFailedException.class, () -> processor.process(exchange));
        verify(processor).setFileStatus(exchange, applicationContext, FAILURE);
    }

    private CourtVenue courtVenueWithReferences(String serviceCode,
                                                String parentLocation,
                                                String districtRegistryVenueId,
                                                String appealCentreVenueId) {
        return CourtVenue.builder()
            .epimsId("4")
            .siteName("Test Site")
            .courtName("Test Court Name")
            .courtStatus("Open")
            .courtOpenDate("12/12/2012")
            .regionId("1")
            .courtTypeId("2")
            .clusterId("3")
            .openForPublic("Yes")
            .courtAddress("Test Court Address")
            .postcode("ABC 123")
            .phoneNumber("12343434")
            .closedDate("12/03/2021")
            .courtLocationCode("12AB")
            .mrdVenueId("MRD-AAA-3")
            .serviceCode(serviceCode)
            .dxAddress("Test Dx Address")
            .welshSiteName("Test Welsh Site Name")
            .welshCourtAddress("Test Welsh Court Address")
            .parentLocation(parentLocation)
            .districtRegistryVenueId(districtRegistryVenueId)
            .appealCentreVenueId(appealCentreVenueId)
            .build();
    }

    @Test
    void testProcessSkipsCourtVenuesWithBlankServiceCode() throws Exception {
        environment.setProperty(CourtVenueProcessor.SKIP_BLANK_SERVICE_CODE_PROPERTY, "true");
        List<CourtVenue> courtVenues = new ArrayList<>(getValidCourtVenues());
        courtVenues.add(courtVenueWithBlankServiceCode());

        exchange.getIn().setBody(courtVenues);
        doNothing().when(processor).audit(courtVenueJsrValidatorInitializer, exchange);
        setJdbcTemplateResponse();
        when((applicationContext).getBeanFactory()).thenReturn(configurableListableBeanFactory);
        processor.process(exchange);

        List<CourtVenue> actualCourtVenues = (List<CourtVenue>) exchange.getMessage().getBody();

        assertThat(actualCourtVenues)
            .hasSize(2)
            .hasSameElementsAs(getValidCourtVenues());

        verify(courtVenueJsrValidatorInitializer, times(1)).auditJsrExceptions(
            eq(List.of(Pair.of("3", null))),
            eq(SERVICE_CODE),
            eq(SERVICE_CODE_BLANK),
            eq(exchange)
        );
    }

    @Test
    void testProcessRemovesCourtVenuesWithBlankServiceCodeWhenSkipIsDisabled() throws Exception {
        List<CourtVenue> courtVenues = new ArrayList<>(getValidCourtVenues());
        courtVenues.add(courtVenueWithBlankServiceCode());

        exchange.getIn().setBody(courtVenues);
        doNothing().when(processor).audit(courtVenueJsrValidatorInitializer, exchange);
        setJdbcTemplateResponse();
        when((applicationContext).getBeanFactory()).thenReturn(configurableListableBeanFactory);
        processor.process(exchange);

        List<CourtVenue> actualCourtVenues = (List<CourtVenue>) exchange.getMessage().getBody();

        // the row without a service id is never loaded
        assertThat(actualCourtVenues)
            .hasSize(2)
            .hasSameElementsAs(getValidCourtVenues());

        verify(courtVenueJsrValidatorInitializer, times(1)).auditJsrExceptions(
            eq(List.of(Pair.of("3", null))),
            eq(SERVICE_CODE),
            eq(SERVICE_CODE_BLANK),
            eq(exchange)
        );

        // the file fails as the rule is in place
        verify(processor, times(1)).setFileStatus(exchange, applicationContext, FAILURE);
    }

    private CourtVenue courtVenueWithBlankServiceCode() {
        return CourtVenue.builder()
            .epimsId("3")
            .siteName("Test Site3")
            .courtName("Test Court Name3")
            .courtStatus("Open")
            .courtOpenDate("12/12/2012")
            .regionId("1")
            .courtTypeId("2")
            .clusterId("3")
            .openForPublic("Yes")
            .courtAddress("Test Court Address3")
            .postcode("ABC 123")
            .phoneNumber("12343434")
            .closedDate("12/03/2021")
            .courtLocationCode("12AD")
            .mrdVenueId("MRD-AAA-3")
            .serviceCode("")
            .dxAddress("Test Dx Address3")
            .welshSiteName("Test Welsh Site Name3")
            .welshCourtAddress("Test Welsh Court Address3")
            .build();
    }

    private List<CourtVenue> getInvalidCourtVenues() {
        return ImmutableList.of(
            CourtVenue.builder()
                .epimsId("@£$%128")
                .courtName("Test Court Name")
                .courtStatus("Open")
                .courtOpenDate("12/12/2012")
                .regionId("1")
                .courtTypeId("2")
                .clusterId("3")
                .openForPublic("Yes")
                .courtAddress("Test Court Address")
                .postcode("ABC 123")
                .phoneNumber("12343434")
                .closedDate("12/03/2021")
                .courtLocationCode("12AB")
                .mrdVenueId("MRD-AAA-3")
                .serviceCode("AAA1")
                .dxAddress("Test Dx Address")
                .welshSiteName("Test Welsh Site Name")
                .welshCourtAddress("Test Welsh Court Address")
                .build());
    }


    private List<CourtVenue> getValidCourtVenues() {
        return ImmutableList.of(
            CourtVenue.builder()
                .epimsId("1")
                .siteName("Test Site")
                .courtName("Test Court Name")
                .courtStatus("Open")
                .courtOpenDate("12/12/2012")
                .regionId("1")
                .courtTypeId("2")
                .clusterId("3")
                .openForPublic("Yes")
                .courtAddress("Test Court Address")
                .postcode("ABC 123")
                .phoneNumber("12343434")
                .closedDate("12/03/2021")
                .courtLocationCode("12AB")
                .mrdVenueId("MRD-AAA-1")
                .serviceCode("AAA1")
                .dxAddress("Test Dx Address")
                .welshSiteName("Test Welsh Site Name")
                .welshCourtAddress("Test Welsh Court Address")
                .build(),
            CourtVenue.builder()
                .epimsId("2")
                .siteName("Test Site1")
                .courtName("Test Court Name1")
                .courtStatus("Open")
                .courtOpenDate("12/12/2012")
                .regionId("1")
                .courtTypeId("2")
                .clusterId("3")
                .openForPublic("No")
                .courtAddress("Test Court Address1")
                .postcode("ABD 123")
                .phoneNumber("12343434")
                .closedDate("12/03/2022")
                .courtLocationCode("12AC")
                .mrdVenueId("MRD-AAA-2")
                .serviceCode("AAA2")
                .dxAddress("Test Dx Address1")
                .welshSiteName("Test Welsh Site Name1")
                .welshCourtAddress("Test Welsh Court Address1")
                .build()
        );
    }

    private List<CourtVenue> getZeroDataCourtVenues() {
        return ImmutableList.of(
            CourtVenue.builder()
                .epimsId("123")
                .siteName("Test \u200BSite")
                .courtName("Test Court Name")
                .courtStatus("Open")
                .courtOpenDate("12/12/2012")
                .regionId("1")
                .courtTypeId("123")
                .clusterId("123")
                .openForPublic("Yes")
                .courtAddress("Test Court Address")
                .postcode("ABC 123")
                .phoneNumber("12343434")
                .closedDate("12/03/2021")
                .courtLocationCode("12AB")
                .mrdVenueId("MRD-AAA-1")
                .serviceCode("AAA1")
                .dxAddress("Test Dx  Address")
                .welshSiteName("Test Welsh Site Name")
                .welshCourtAddress("Test Welsh Court Address")
                .build(),
            CourtVenue.builder()
                .epimsId("2")
                .siteName("Test Site1")
                .courtName("Test \u200BCourt Name1")
                .courtStatus(" Open")
                .courtOpenDate("12/12/2012")
                .regionId("1")
                .courtTypeId("2")
                .clusterId("3")
                .openForPublic("No")
                .courtAddress("Test Court Address1")
                .postcode("ABD 123")
                .phoneNumber("12343434")
                .closedDate("12/03/2022")
                .courtLocationCode("12AC")
                .mrdVenueId("MRD-AAA-2")
                .serviceCode("AAA2")
                .dxAddress("Test Dx Address1")
                .welshSiteName("Test\u200B Welsh Site Name1")
                .welshCourtAddress("Test Welsh Court Address1")
                .build()
        );
    }

    private void setJdbcTemplateResponse() {
        lenient().when(jdbcTemplate.queryForList("ids", String.class))
            .thenReturn(ImmutableList.of("1", "2", "3", "4"));
        lenient().when(jdbcTemplate.queryForList("serviceCodes", String.class))
            .thenReturn(ImmutableList.of("AAA1", "AAA2"));
        lenient().when(jdbcTemplate.queryForList("courtVenueEpimmsServiceCodes", String.class))
            .thenReturn(ImmutableList.of("1::AAA1", "2::AAA2"));
        lenient().when(jdbcTemplate.queryForList("courtVenueMrdVenueServiceCodes", String.class))
            .thenReturn(ImmutableList.of("MRD-AAA-1::AAA1", "MRD-AAA-2::AAA2", "MRD-AAA-3::AAA1"));
        lenient().when(jdbcTemplate.queryForList("mrdBuildingLocationIds", String.class))
            .thenReturn(ImmutableList.of("34567"));
    }

}
