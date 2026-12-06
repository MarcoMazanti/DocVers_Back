package tg.DocVers.DTO;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

public record CredencialDTO(String clientId, String clientSecret) {
    @JsonCreator
    public CredencialDTO(@JsonProperty("clientId") String clientId,
                         @JsonProperty("clientSecret") String clientSecret) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }
}
