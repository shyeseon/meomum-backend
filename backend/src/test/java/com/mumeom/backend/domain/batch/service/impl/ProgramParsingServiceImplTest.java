package com.mumeom.backend.domain.batch.service.impl;

import com.mumeom.backend.domain.batch.service.ProgramParsingService.ParsedCandidate;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * BACKEND.md 4.2절 파싱 규칙 / docs/TESTING.md 3.4절 체크리스트 검증.
 * Spring 컨텍스트 없이 순수 단위 테스트로 돈다.
 */
class ProgramParsingServiceImplTest {

    private final ProgramParsingServiceImpl service = new ProgramParsingServiceImpl();

    @Test
    void 슬래시로_구분한다() {
        List<ParsedCandidate> candidates = service.parse("숲길명상 / 차담 / 요가");

        assertThat(candidates).extracting(ParsedCandidate::programName)
                .containsExactly("숲길명상", "차담", "요가");
    }

    @Test
    void 슬래시가_없으면_줄바꿈과_가운뎃점으로_구분한다() {
        List<ParsedCandidate> candidates = service.parse("· 숲길명상\n· 차담");

        assertThat(candidates).extracting(ParsedCandidate::programName)
                .containsExactly("숲길명상", "차담");
    }

    @Test
    void 슬래시와_줄바꿈이_없으면_콤마로_구분한다() {
        List<ParsedCandidate> candidates = service.parse("숲길명상, 차담");

        assertThat(candidates).extracting(ParsedCandidate::programName)
                .containsExactly("숲길명상", "차담");
    }

    @Test
    void 괄호_안에_콤마가_있으면_괄호_안이_실제_목록이다() {
        List<ParsedCandidate> candidates = service.parse("체험 프로그램(숲길명상, 차담 등) 운영");

        assertThat(candidates).extracting(ParsedCandidate::programName)
                .containsExactly("숲길명상", "차담 등");
    }

    @Test
    void 빈값이면_0건이다() {
        assertThat(service.parse(null)).isEmpty();
        assertThat(service.parse("")).isEmpty();
        assertThat(service.parse("   ")).isEmpty();
    }

    @Test
    void 노이즈_단어_단독_토큰은_제외한다() {
        List<ParsedCandidate> candidates = service.parse("운영, 숲길명상, 문의, 예약");

        assertThat(candidates).extracting(ParsedCandidate::programName)
                .containsExactly("숲길명상");
    }

    @Test
    void HTML_태그를_제거한다() {
        List<ParsedCandidate> candidates = service.parse("<b>숲길명상</b> / <i>차담</i>");

        assertThat(candidates).extracting(ParsedCandidate::programName)
                .containsExactly("숲길명상", "차담");
    }

    @Test
    void 시간표현은_신뢰도가_낮다() {
        List<ParsedCandidate> candidates = service.parse("14:00 입장");

        assertThat(candidates).hasSize(1);
        assertThat(candidates.get(0).confidence()).isEqualByComparingTo("0.3");
    }

    @Test
    void 일반_프로그램명은_신뢰도가_높다() {
        List<ParsedCandidate> candidates = service.parse("숲길명상");

        assertThat(candidates).hasSize(1);
        assertThat(candidates.get(0).confidence()).isEqualByComparingTo("0.9");
    }

    @Test
    void 길이_2자_미만_50자_초과는_채택하지_않는다() {
        List<ParsedCandidate> candidates = service.parse("가, " + "가".repeat(51) + ", 숲길명상");

        assertThat(candidates).extracting(ParsedCandidate::programName)
                .containsExactly("숲길명상");
    }

    @Test
    void source_key는_같은_시설_같은_이름이면_같다() {
        String key1 = service.buildSourceKey("FAC001", "숲길명상");
        String key2 = service.buildSourceKey("FAC001", "숲길명상");

        assertThat(key1).isEqualTo(key2);
    }

    @Test
    void source_key는_공백_유무와_무관하게_정규화되면_같다() {
        // normalize()는 공백 제거·소문자화를 하므로 호출부가 같은 normalizedName을 넘기면 키도 같다.
        String normalized1 = normalize("숲길 명상");
        String normalized2 = normalize("숲길명상");

        assertThat(normalized1).isEqualTo(normalized2);
        assertThat(service.buildSourceKey("FAC001", normalized1))
                .isEqualTo(service.buildSourceKey("FAC001", normalized2));
    }

    @Test
    void source_key는_시설이_다르면_다르다() {
        String key1 = service.buildSourceKey("FAC001", "숲길명상");
        String key2 = service.buildSourceKey("FAC002", "숲길명상");

        assertThat(key1).isNotEqualTo(key2);
    }

    @Test
    void rest_date에_예약_문구가_있으면_예약필수다() {
        assertThat(service.needsReservation("매주 월요일 휴무 · 100% 사전예약제", null)).isTrue();
    }

    @Test
    void overview에만_예약_문구가_있어도_예약필수다() {
        // "100% 사전예약제" 문구가 overview에만 있는 사례가 있어 두 필드 모두 스캔한다.
        assertThat(service.needsReservation("매주 월요일 휴무", "본 프로그램은 100% 사전 예약제로 운영됩니다.")).isTrue();
    }

    @Test
    void 예약_문구가_없으면_false다() {
        assertThat(service.needsReservation("매주 월요일 휴무", "자유롭게 이용 가능합니다.")).isFalse();
        assertThat(service.needsReservation(null, null)).isFalse();
    }

    private static String normalize(String name) {
        return name.replaceAll("\\s+", "").toLowerCase();
    }
}
