package com.onclass.capacidad;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class CapacidadApplicationTests {

	@Test
	void contextLoads() {
	}

}
