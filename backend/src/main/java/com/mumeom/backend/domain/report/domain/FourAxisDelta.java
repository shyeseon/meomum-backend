package com.mumeom.backend.domain.report.domain;

import java.util.Set;

/** 이완감·평온감·활력·회복감 4축의 전후 변화량. */
public record FourAxisDelta(ScoreDelta bodyRelaxation, ScoreDelta mentalCalm, ScoreDelta vitality,
                             ScoreDelta recoverySense) {

    public static FourAxisDelta of(Short beforeBody, Short afterBody, Short beforeMental, Short afterMental,
                                    Short beforeVitality, Short afterVitality, Short beforeRecovery,
                                    Short afterRecovery) {
        return new FourAxisDelta(
                ScoreDelta.of(beforeBody, afterBody),
                ScoreDelta.of(beforeMental, afterMental),
                ScoreDelta.of(beforeVitality, afterVitality),
                ScoreDelta.of(beforeRecovery, afterRecovery));
    }

    public boolean isComplete() {
        return bodyRelaxation.isComplete() && mentalCalm.isComplete()
                && vitality.isComplete() && recoverySense.isComplete();
    }

    void collectNumbers(Set<String> numbers) {
        bodyRelaxation.collectNumbers(numbers);
        mentalCalm.collectNumbers(numbers);
        vitality.collectNumbers(numbers);
        recoverySense.collectNumbers(numbers);
    }
}
