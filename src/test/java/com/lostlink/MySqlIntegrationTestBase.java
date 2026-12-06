package com.lostlink;

import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:tc:mysql:8.0:///lostlink_test",
        "spring.datasource.driver-class-name=org.testcontainers.jdbc.ContainerDatabaseDriver",
        "lostlink.demo=true"
})
abstract class MySqlIntegrationTestBase {
}
