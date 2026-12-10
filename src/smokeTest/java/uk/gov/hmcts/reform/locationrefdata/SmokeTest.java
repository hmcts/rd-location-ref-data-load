package uk.gov.hmcts.reform.locationrefdata;

import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpStatus.OK;

class SmokeTest {

    private final String targetInstance =
        StringUtils.defaultIfBlank(
            System.getenv("TEST_URL"),
            "http://localhost:8099"
        );

    @Test
    void isRunningAndHealthy() {
        RestAssured.useRelaxedHTTPSValidation();

        Response response = RestAssured
            .given()
            .baseUri(targetInstance)
            .when()
            .get("/health")
            .then()
            .extract()
            .response();

        assertThat(response.statusCode())
            .as("GET %s/health status=%s body=%s", targetInstance, response.statusCode(), response.asString())
            .isEqualTo(OK.value());
        assertThat(response.asString()).contains("UP");
    }
}
