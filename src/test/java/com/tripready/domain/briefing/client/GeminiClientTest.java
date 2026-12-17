package com.tripready.domain.briefing.client;   // ← 이 줄만 바뀜

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@Disabled("실제 Gemini API를 호출함 - 필요할 때만 수동 실행")
@SpringBootTest
class GeminiClientTest {

    @Autowired
    GeminiClient geminiClient;   // 같은 패키지라 import 필요 없음

    @Test
    void 제미나이_연결_테스트() {
        String json = geminiClient.generateJson("""
            일본 오사카 여행 시 유의사항 2개를 아래 JSON 형식으로 줘.
            {"precautions":[{"icon":"이모지","title":"제목","desc":"설명"}]}
            """);
        System.out.println("===== Gemini 응답 =====");
        System.out.println(json);
    }
}