package com.lostlink;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.DockerClientFactory;

@SpringBootTest(properties = {
        "lostlink.demo=true"
})
abstract class MySqlIntegrationTestBase {

    @DynamicPropertySource
    static void configureDatasource(DynamicPropertyRegistry registry) {
        if (DockerClientFactory.instance().isDockerAvailable()) {
            registry.add("spring.datasource.url", () -> "jdbc:tc:mysql:8.0:///lostlink_test");
            registry.add("spring.datasource.driver-class-name",
                    () -> "org.testcontainers.jdbc.ContainerDatabaseDriver");
        } else {
            registry.add("spring.datasource.url", () -> System.getenv().getOrDefault(
                    "TEST_DB_URL",
                    "jdbc:mysql://localhost:3306/lostlink_test_db?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=Asia/Kolkata&allowPublicKeyRetrieval=true"));
            registry.add("spring.datasource.driver-class-name", () -> "com.mysql.cj.jdbc.Driver");
        }
    }
}
