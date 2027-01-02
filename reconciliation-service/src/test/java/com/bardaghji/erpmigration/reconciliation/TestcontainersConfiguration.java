package com.bardaghji.erpmigration.reconciliation;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.images.builder.Transferable;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.MountableFile;

/**
 * A real MySQL, prepared with the real files of the project: the init script (databases, users, read-only grant)
 * and the erp_call migration of order-adapter. If order-adapter changes its table, these tests notice.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    private static final String PASSWORD = "test";
    // Set explicitly: otherwise the files keep the permissions of this machine, and if they are private
    // the mysql user of the container cannot read them. The container then stops and the tests wait for it.
    private static final int EXECUTABLE = 0755;
    private static final int READABLE = 0644;

    @Bean
    @ServiceConnection
    MySQLContainer mysql() {
        return new MySQLContainer("mysql:8.4")
                .withDatabaseName("reconciliation")
                .withUsername("recon_app")
                .withPassword(PASSWORD)
                .withUrlParam("connectionTimeZone", "UTC")
                .withEnv("ADAPTER_DB_PASSWORD", PASSWORD)
                .withEnv("RECON_DB_PASSWORD", PASSWORD)
                .withCopyFileToContainer(MountableFile.forHostPath("../mysql/init/01-init.sh", EXECUTABLE),
                        "/docker-entrypoint-initdb.d/01-init.sh")
                .withCopyFileToContainer(MountableFile.forHostPath(
                                "../order-adapter/src/main/resources/db/migration/V1__create_erp_call.sql", READABLE),
                        "/erp_call.sql")
                .withCopyToContainer(Transferable.of(
                                "#!/bin/bash\nmysql -uroot -p\"$MYSQL_ROOT_PASSWORD\" integration < /erp_call.sql\n", EXECUTABLE),
                        "/docker-entrypoint-initdb.d/02-erp-call.sh");
    }

    @Bean
    AdapterDatabase adapterDatabase(MySQLContainer mysql) {
        // The container URL points to reconciliation, where adapter_app has no access
        String url = mysql.getJdbcUrl().replace("/reconciliation", "/integration");
        return new AdapterDatabase(url, "adapter_app", PASSWORD);
    }
}
