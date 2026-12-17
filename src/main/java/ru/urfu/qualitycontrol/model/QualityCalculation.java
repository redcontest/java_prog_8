package ru.urfu.qualitycontrol.model;

import ru.urfu.qualitycontrol.exception.NoDefectsException;

import java.math.BigDecimal;

public interface QualityCalculation {
    int batchSize();

    CalculationType type();

    BigDecimal calculate() throws NoDefectsException;

    default String calculateValue() throws NoDefectsException {
        return calculate().toPlainString();
    }

    default String formatResult(BigDecimal result) {
        return type().formatResult(result);
    }

    default String batchDescription() {
        return "изделий в партии " + batchSize();
    }
}
