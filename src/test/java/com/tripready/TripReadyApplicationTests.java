package com.tripready;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")   // 테스트는 메모리 DB(H2) 사용 → 팀 공용 DB를 건드리지 않음
class TripReadyApplicationTests {

	@Test
	void contextLoads() {
	}

}
