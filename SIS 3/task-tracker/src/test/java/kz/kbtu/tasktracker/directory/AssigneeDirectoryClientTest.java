package kz.kbtu.tasktracker.directory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.client.RestClientTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;

/** Slice test for the outbound RestClient (Week 10 slide 28): never calls a real remote server. */
@RestClientTest(AssigneeDirectoryClient.class)
@Import(DirectoryClientConfig.class)
class AssigneeDirectoryClientTest {

    @Autowired MockRestServiceServer server;
    @Autowired AssigneeDirectoryClient client;

    @Test
    void fetchesRemoteProfileOn200() {
        server.expect(requestTo(endsWith("/api/profiles/rassul")))
                .andExpect(header("X-Client", "task-tracker"))
                .andRespond(withSuccess("""
                        {
                          "username": "rassul",
                          "displayName": "Rassul KBTU",
                          "department": "SITE"
                        }
                        """, MediaType.APPLICATION_JSON));

        AssigneeProfile profile = client.fetchProfile("rassul");

        assertThat(profile.username()).isEqualTo("rassul");
        assertThat(profile.displayName()).isEqualTo("Rassul KBTU");
        assertThat(profile.department()).isEqualTo("SITE");
        assertThat(profile.source()).isEqualTo("REMOTE");
    }

    @Test
    void mapsServerErrorToDirectoryUnavailableException() {
        server.expect(requestTo(endsWith("/api/profiles/rassul")))
                .andRespond(withServerError());

        assertThatThrownBy(() -> client.fetchProfile("rassul"))
                .isInstanceOf(DirectoryUnavailableException.class);
    }

    @Test
    void maps4xxToDirectoryClientException() {
        server.expect(requestTo(endsWith("/api/profiles/ghost")))
                .andRespond(withResourceNotFound());

        assertThatThrownBy(() -> client.fetchProfile("ghost"))
                .isInstanceOf(DirectoryClientException.class);
    }
}
