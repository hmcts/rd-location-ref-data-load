package uk.gov.hmcts.reform.locationrefdata.camel.processor;

import org.apache.camel.CamelContext;
import org.apache.camel.Exchange;
import org.apache.camel.impl.DefaultCamelContext;
import org.apache.camel.support.DefaultExchange;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import uk.gov.hmcts.reform.locationrefdata.camel.binder.CourtVenue;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static uk.gov.hmcts.reform.data.ingestion.camel.util.MappingConstants.SCHEDULER_START_TIME;

class CourtVenueFileDataStoreTest {

    private final CourtVenueFileDataStore store = new CourtVenueFileDataStore();
    private final String jobKey = "CourtVenueFileDataStoreTest";

    @AfterEach
    void cleanUp() {
        store.reset(jobKey);
        store.reset("default");
    }

    @Test
    void jobKeyUsesDefaultForNullAndBlankExchanges() {
        CamelContext context = new DefaultCamelContext();
        Exchange exchange = new DefaultExchange(context);

        assertThat(store.jobKey(null)).isEqualTo("default");
        assertThat(store.jobKey(exchange)).isEqualTo("default");

        context.getGlobalOptions().put(SCHEDULER_START_TIME, " ");
        assertThat(store.jobKey(exchange)).isEqualTo("default");
    }

    @Test
    void jobKeyUsesSchedulerStartTimeFromExchangeContext() {
        CamelContext context = new DefaultCamelContext();
        context.getGlobalOptions().put(SCHEDULER_START_TIME, jobKey);

        assertThat(store.jobKey(new DefaultExchange(context))).isEqualTo(jobKey);
    }

    @Test
    void addAllAccumulatesVenuesAndRemoveReturnsImmutableSnapshot() {
        CourtVenue first = venue("venue-1");
        CourtVenue second = venue("venue-2");

        store.addAll(jobKey, List.of(first));
        store.addAll(jobKey, List.of());
        store.addAll(jobKey, List.of(second));

        List<CourtVenue> removed = store.remove(jobKey);
        assertThat(removed).containsExactly(first, second);
        assertThatThrownBy(() -> removed.add(venue("venue-3")))
            .isInstanceOf(UnsupportedOperationException.class);
        assertThat(store.remove(jobKey)).isEmpty();
    }

    @Test
    void registrationsTrimValuesAndDetectDuplicatesAcrossCalls() {
        CourtVenue first = venue(" venue-1 ");
        first.setEpimsId(" epims-1 ");
        first.setServiceCode(" service-1 ");
        CourtVenue duplicate = venue("venue-2");
        duplicate.setEpimsId("epims-1");
        duplicate.setServiceCode("service-1");

        assertThat(store.registerEpimmsServiceKeys(jobKey, List.of(first))).isTrue();
        assertThat(store.registerEpimmsServiceKeys(jobKey, List.of(duplicate))).isFalse();
        assertThat(store.registerMrdVenueIds(jobKey, List.of(first))).isTrue();
        assertThat(store.registerMrdVenueIds(jobKey, List.of(duplicate))).isTrue();

        CourtVenue repeatedMrdId = venue(" venue-1 ");
        assertThat(store.registerMrdVenueIds(jobKey, List.of(repeatedMrdId))).isFalse();
    }

    @Test
    void registrationsIgnoreBlankValuesAndAreScopedByJob() {
        CourtVenue blank = venue(" ");
        blank.setEpimsId(" ");
        blank.setServiceCode("service-1");

        assertThat(store.registerEpimmsServiceKeys(jobKey, List.of(blank))).isTrue();
        assertThat(store.registerMrdVenueIds(jobKey, List.of(blank))).isTrue();
        assertThat(store.registerMrdVenueIds("another-job", List.of(venue("venue-1")))).isTrue();
        assertThat(store.registerMrdVenueIds("another-job", List.of(venue("venue-1")))).isFalse();
    }

    @Test
    void resetClearsAllTrackedDataForJob() {
        CourtVenue venue = venue("venue-1");
        venue.setEpimsId("epims-1");
        venue.setServiceCode("service-1");
        store.addAll(jobKey, List.of(venue));
        store.registerEpimmsServiceKeys(jobKey, List.of(venue));
        store.registerMrdVenueIds(jobKey, List.of(venue));

        store.reset(jobKey);

        assertThat(store.remove(jobKey)).isEmpty();
        assertThat(store.registerEpimmsServiceKeys(jobKey, List.of(venue))).isTrue();
        assertThat(store.registerMrdVenueIds(jobKey, List.of(venue))).isTrue();
    }

    private CourtVenue venue(String mrdVenueId) {
        CourtVenue venue = new CourtVenue();
        venue.setMrdVenueId(mrdVenueId);
        return venue;
    }
}
