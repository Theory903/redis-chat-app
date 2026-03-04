package com.freightfox.assignment.chat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Smoke test that loads the full Spring application context.
 * Requires a running Redis instance, so it is disabled by default.
 *
 * Run manually with:
 * ./gradlew test -Dspring.profiles.active=integration -Dredis.available=true
 */
@SpringBootTest
@EnabledIfSystemProperty(named = "redis.available", matches = "true")
class RedisChatAppApplicationTests {

	@Test
	void contextLoads() {
		// Verifies the full Spring context wires up correctly with Redis
	}
}
