package com.mumeom.backend.domain.report.domain;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * BACKEND.md 3.6절 안전장치 검증: LLM 응답에 서버가 주지 않은 숫자가 등장하면 폴백 대상으로 잡아낸다.
 */
class ReportJsonValidatorTest {

    private static final String VALID_JSON = """
            {
              "headline": "이번 여행에서 몸과 마음이 20만큼 편안해졌어요.",
              "bestMoment": "숲길명상에서 가장 큰 변화가 있었어요.",
              "typeInsight": "당신은 숲에 머무는 사람이에요.",
              "healingSummary": "전체적으로 이완감이 늘었어요.",
              "nextSuggestion": "다음에도 이렇게 기록해보세요."
            }
            """;

    @Test
    void 순수_JSON을_파싱한다() {
        ReportNarrative narrative = ReportJsonValidator.parse(VALID_JSON);

        assertThat(narrative.headline()).contains("20만큼");
        assertThat(narrative.hasAllFields()).isTrue();
    }

    @Test
    void 코드펜스가_섞여있어도_파싱한다() {
        ReportNarrative narrative = ReportJsonValidator.parse("```json\n" + VALID_JSON + "\n```");

        assertThat(narrative.hasAllFields()).isTrue();
    }

    @Test
    void 빈_응답은_파싱예외다() {
        assertThatThrownBy(() -> ReportJsonValidator.parse(""))
                .isInstanceOf(ReportParseException.class);
        assertThatThrownBy(() -> ReportJsonValidator.parse(null))
                .isInstanceOf(ReportParseException.class);
    }

    @Test
    void JSON이_아니면_파싱예외다() {
        assertThatThrownBy(() -> ReportJsonValidator.parse("이건 그냥 문장입니다"))
                .isInstanceOf(ReportParseException.class);
    }

    @Test
    void 허용된_숫자만_있으면_조작이_아니다() {
        ReportNarrative narrative = ReportJsonValidator.parse(VALID_JSON);

        assertThat(ReportJsonValidator.hasFabricatedNumber(narrative, Set.of("20"))).isFalse();
    }

    @Test
    void 허용되지_않은_두자리_이상_숫자가_있으면_조작으로_본다() {
        ReportNarrative narrative = ReportJsonValidator.parse(VALID_JSON);

        // "20"이 allowedNumbers에 없으면 조작으로 판단해야 한다.
        assertThat(ReportJsonValidator.hasFabricatedNumber(narrative, Set.of("99"))).isTrue();
    }

    @Test
    void 한자리_숫자는_오탐을_피하기_위해_검사하지_않는다() {
        String json = """
                {
                  "headline": "3일차 여행이었어요.",
                  "bestMoment": "네 가지 프로그램을 경험했어요.",
                  "typeInsight": "유형 이야기",
                  "healingSummary": "요약",
                  "nextSuggestion": "제안"
                }
                """;
        ReportNarrative narrative = ReportJsonValidator.parse(json);

        // allowedNumbers가 완전히 비어 있어도 한 자리 숫자(3, 4)는 조작 판정에서 제외된다.
        assertThat(ReportJsonValidator.hasFabricatedNumber(narrative, Set.of())).isFalse();
    }
}
