package com.backend.innfrapulseapi.feature.sshCredential.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SshCredentialCreateDto(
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
