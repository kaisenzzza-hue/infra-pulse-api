package com.backend.innfrapulseapi.configuration;

import org.flywaydb.core.api.MigrationVersion;
import org.flywaydb.core.api.callback.Callback;
import org.flywaydb.core.api.callback.Context;
import org.flywaydb.core.api.callback.Event;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

@Configuration(proxyBeanMethods = false)
public class IdentityFlywayConfiguration {

    @Bean
    Callback legacyIdentityColumnsBeforeV1() {
        return new Callback() {
            @Override
            public boolean supports(Event event, Context context) {
                return event == Event.BEFORE_EACH_MIGRATE
                        && context.getMigrationInfo() != null
                        && MigrationVersion.fromVersion("1").equals(context.getMigrationInfo().getVersion());
            }

            @Override
            public boolean canHandleInTransaction(Event event, Context context) {
                return true;
            }

            @Override
            public void handle(Event event, Context context) {
                // CREATE TABLE IF NOT EXISTS in V1 cannot add columns to Hibernate-created tables.
                // Apply the additive V4 repair before V1's indexes, in the same Flyway transaction.
                // V4 also runs normally for databases whose V1 was already applied successfully.
                new ResourceDatabasePopulator(new ClassPathResource(
                        "db/migration/V4__reconcile_legacy_identity_columns.sql"))
                        .populate(context.getConnection());
            }

            @Override
            public String getCallbackName() {
                return "legacyIdentityColumnsBeforeV1";
            }
        };
    }
}
