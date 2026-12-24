package org.whiteant.throttleon.report;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.regex.Pattern;

/** 저장하기 전에 욕설을 거른다. 평범한 말이 막히지 않도록 뜻이 분명한 것만 넣는다. */
public final class BannedWords {

    // '시발점', '시발역'은 욕이 아니다.
    private static final Pattern WORDS = Pattern.compile(
            "씨발|시발(?![점역])|씨팔|ㅅㅂ|ㅆㅂ|병신|븅신|ㅂㅅ|지랄|ㅈㄹ|개새끼|개색기|개색끼|씹새|씹년|좆|존나"
                    + "|엠창|느금마|니애미|창녀|섹스|fuck", Pattern.CASE_INSENSITIVE);

    /** '시1발'처럼 글자 사이에 끼운 숫자와 기호 */
    private static final Pattern FILLER = Pattern.compile("[^\\p{L}\\s]");

    private BannedWords() {
    }

    public static void check(String... texts) {
        for (String text : texts) {
            if (text != null && WORDS.matcher(FILLER.matcher(text).replaceAll("")).find()) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT,
                        "쓸 수 없는 표현이 있어요. 조금만 바꿔주세요.");
            }
        }
    }
}
