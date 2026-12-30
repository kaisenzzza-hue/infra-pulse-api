package com.backend.innfrapulseapi.feature.sshCredential.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SshCredentialUpdateDto(
        @NotNull UUID id,
        @NotBlank @Size(max = 80) String credentialCode,
        @NotBlank @Size(max = 150) String credentialName,
        @NotBlank @Pattern(regexp = "PRIVATE_KEY|PASSWORD") String authType,
        @Size(max = 255) String privateKeyPath,
        String privateKeyContent,
        String passphrase,
        String password,
        String description,
        Boolean enabled
) {
}
