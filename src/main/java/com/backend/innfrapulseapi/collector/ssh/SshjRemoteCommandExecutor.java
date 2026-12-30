package com.backend.innfrapulseapi.collector.ssh;

import com.backend.innfrapulseapi.collector.model.CollectionCommand;
import com.backend.innfrapulseapi.collector.model.CommandResult;
import com.backend.innfrapulseapi.feature.server.model.Server;
import com.backend.innfrapulseapi.feature.sshCredential.model.SshCredential;
import com.backend.innfrapulseapi.feature.sshCredential.repository.SshCredentialRepository;
import com.backend.innfrapulseapi.util.AppUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.schmizz.sshj.SSHClient;
import net.schmizz.sshj.connection.channel.direct.Session;
import net.schmizz.sshj.transport.verification.OpenSSHKnownHosts;
import net.schmizz.sshj.transport.verification.PromiscuousVerifier;
import net.schmizz.sshj.userauth.keyprovider.KeyProvider;
import net.schmizz.sshj.userauth.password.PasswordUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class SshjRemoteCommandExecutor implements RemoteCommandExecutor {

    private static final int MAX_OUTPUT_BYTES = 512 * 1024;

    private final SshCredentialRepository sshCredentialRepository;
    private final AppUtil appUtil;

    @Value("${monitoring.ssh.known-hosts:/etc/monitoring/ssh/known_hosts}")
    private String knownHostsPath;

    @Value("${monitoring.ssh.strict-host-key-checking:true}")
    private boolean strictHostKeyChecking;

    @Value("${monitoring.ssh.private-key-path:/run/secrets/monitoring_ssh_key}")
    private String defaultPrivateKeyPath;

    @Override
    public CommandResult execute(Server server, CollectionCommand command) {
        long startNanos = System.nanoTime();
        int connectTimeout = server.getConnectTimeoutMs() != null ? server.getConnectTimeoutMs() : 5000;
        int commandTimeout = server.getCommandTimeoutMs() != null ? server.getCommandTimeoutMs() : 10000;

        try (SSHClient ssh = new SSHClient()) {
            ssh.setConnectTimeout(connectTimeout);
            ssh.setTimeout(commandTimeout);

            if (strictHostKeyChecking) {
                File knownHosts = new File(knownHostsPath);
                if (!knownHosts.exists()) {
                    throw new IOException("known_hosts file not found: " + knownHostsPath);
                }
                ssh.addHostKeyVerifier(new OpenSSHKnownHosts(knownHosts));
            } else {
                ssh.addHostKeyVerifier(new PromiscuousVerifier());
            }

            ssh.connect(server.getVpnIp(), server.getSshPort() != null ? server.getSshPort() : 22);
            authenticate(ssh, server);

            try (Session session = ssh.startSession();
                 Session.Command cmd = session.exec(command.getShellCommand())) {

                String stdout = readBounded(cmd.getInputStream());
                String stderr = readBounded(cmd.getErrorStream());
                cmd.join(commandTimeout, TimeUnit.MILLISECONDS);
                Integer exitCode = cmd.getExitStatus();
                long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
                return new CommandResult(stdout, stderr, exitCode, durationMs);
            }
        } catch (Exception e) {
            long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
            log.warn("SSH execution failed for server {}: {}", server.getServerCode(), e.getMessage());
            return new CommandResult("", e.getMessage(), -1, durationMs);
        }
    }

    private void authenticate(SSHClient ssh, Server server) throws IOException {
        Optional<SshCredential> credentialOpt = resolveCredential(server.getCredentialReference());
        if (credentialOpt.isPresent()) {
            SshCredential credential = credentialOpt.get();
            if (!Boolean.TRUE.equals(credential.getEnabled())) {
                throw new IOException("SSH credential '" + credential.getCredentialCode() + "' is disabled");
            }

            if ("PASSWORD".equalsIgnoreCase(credential.getAuthType())) {
                if (StringUtils.isBlank(credential.getPasswordEncrypted())) {
                    throw new IOException("SSH password is not configured for credential: " + credential.getCredentialCode());
                }
                String password = appUtil.aesDecrypt(credential.getPasswordEncrypted());
                ssh.authPassword(server.getSshUsername(), password);
                return;
            }

            String passphrase = StringUtils.isNotBlank(credential.getPassphraseEncrypted())
                    ? appUtil.aesDecrypt(credential.getPassphraseEncrypted())
                    : null;

            if (StringUtils.isNotBlank(credential.getPrivateKeyContentEncrypted())) {
                String privateKeyContent = appUtil.aesDecrypt(credential.getPrivateKeyContentEncrypted());
                KeyProvider keyProvider = passphrase != null
                        ? ssh.loadKeys(privateKeyContent, null, PasswordUtils.createOneOff(passphrase.toCharArray()))
                        : ssh.loadKeys(privateKeyContent, null, null);
                ssh.authPublickey(server.getSshUsername(), keyProvider);
                return;
            }

            String keyPath = StringUtils.isNotBlank(credential.getPrivateKeyPath()) && new File(credential.getPrivateKeyPath()).exists()
                    ? credential.getPrivateKeyPath()
                    : defaultPrivateKeyPath;
            KeyProvider keyProvider = passphrase != null
                    ? ssh.loadKeys(keyPath, passphrase.toCharArray())
                    : ssh.loadKeys(keyPath);
            ssh.authPublickey(server.getSshUsername(), keyProvider);
            return;
        }

        String keyPath = resolveKeyPath(server.getCredentialReference());
        KeyProvider keyProvider = ssh.loadKeys(keyPath);
        ssh.authPublickey(server.getSshUsername(), keyProvider);
    }

    private Optional<SshCredential> resolveCredential(String reference) {
        if (StringUtils.isBlank(reference)) {
            return Optional.empty();
        }
        String trimmed = reference.trim();
        Optional<SshCredential> byCode = sshCredentialRepository.findActiveByCode(trimmed);
        if (byCode.isPresent()) {
            return byCode;
        }
        try {
            return sshCredentialRepository.findActiveById(UUID.fromString(trimmed));
        } catch (IllegalArgumentException ignored) {
            return Optional.empty();
        }
    }

    private String resolveKeyPath(String credentialReference) {
        if (StringUtils.isNotBlank(credentialReference) && new File(credentialReference).exists()) {
            return credentialReference;
        }
        return defaultPrivateKeyPath;
    }

    private String readBounded(InputStream is) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int total = 0;
        int read;
        while ((read = is.read(buf)) != -1) {
            int toWrite = Math.min(read, MAX_OUTPUT_BYTES - total);
            if (toWrite > 0) {
                out.write(buf, 0, toWrite);
                total += toWrite;
            }
            if (total >= MAX_OUTPUT_BYTES) {
                break;
            }
        }
        return out.toString(StandardCharsets.UTF_8);
    }
}
