package it.arsdigital.arcadeapi;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "jwt.secret=chiave-di-prova-solo-per-i-test-almeno-32-caratteri")
class ArcadeApiApplicationTests {

	@Test
	void contextLoads() {
	}

}
