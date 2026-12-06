package ru.urfu.qualitycontrol.model;

import ru.urfu.qualitycontrol.exception.NoDefectsException;

public interface QualityCalculation {
    int batchSize();

    CalculationType type();

    String calculateValue() throws NoDefectsException;

    default String calculate() throws NoDefectsException {
        return type().formatResult(calculateValue());
    }

    default String batchDescription() {
        return "изделий в партии " + batchSize();
    }
}
