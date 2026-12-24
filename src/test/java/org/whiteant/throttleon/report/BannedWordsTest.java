package org.whiteant.throttleon.report;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BannedWordsTest {

    @ParameterizedTest
    @ValueSource(strings = {"시발", "시1발", "씨.발 뭐야", "운전 병신같이", "FUCK"})
    void 욕설을_막는다(String text) {
        assertThatThrownBy(() -> BannedWords.check("괜찮은 말", text)).isInstanceOf(ResponseStatusException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"다시 발견한 길", "시발점은 양평", "한남동 집결", "무리하지 마세요", "혼다 CB125R", ""})
    void 평범한_말은_막지_않는다(String text) {
        assertThatCode(() -> BannedWords.check(text, null)).doesNotThrowAnyException();
    }
}
