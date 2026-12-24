package ar.buildrr.feedback.push.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SuscripcionRequest(
    @NotBlank @Size(max = 700) @Pattern(regexp = "https://.+") String endpoint,
    @NotBlank @Size(max = 100) String p256dh,
    @NotBlank @Size(max = 40) String auth) {
}
