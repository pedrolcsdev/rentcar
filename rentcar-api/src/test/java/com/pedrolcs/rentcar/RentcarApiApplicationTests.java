package com.pedrolcs.rentcar;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest
class RentcarApiApplicationTests {
    @DynamicPropertySource
    static void seguranca(DynamicPropertyRegistry registry) {
        ApiIntegracaoTest.seguranca(registry);
    }

	@Test
	void contextLoads() {
	}

}
