package kz.kbtu.tasktracker.directory;

import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Low-level outbound REST client translating remote 4xx/5xx into domain exceptions (Week 10 slide 21). */
@Component
public class AssigneeDirectoryClient {

    private final RestClient restClient;

    public AssigneeDirectoryClient(RestClient directoryRestClient) {
        this.restClient = directoryRestClient;
    }

    record RemoteProfilePayload(String username, String displayName, String department) {
    }

    public AssigneeProfile fetchProfile(String username) {
        RemoteProfilePayload payload = restClient.get()
                .uri("/api/profiles/{username}", username)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, (req, res) -> {
                    throw new DirectoryClientException(username, res.getStatusCode());
                })
                .onStatus(HttpStatusCode::is5xxServerError, (req, res) -> {
                    throw new DirectoryUnavailableException(res.getStatusCode());
                })
                .body(RemoteProfilePayload.class);

        if (payload == null) {
            throw new DirectoryUnavailableException("Empty body returned by directory service", null);
        }
        return new AssigneeProfile(
                payload.username() != null ? payload.username() : username,
                payload.displayName() != null ? payload.displayName() : username,
                payload.department() != null ? payload.department() : "Unknown",
                "REMOTE");
    }
}
