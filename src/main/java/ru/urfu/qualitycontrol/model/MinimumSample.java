package ru.urfu.qualitycontrol.model;

import ru.urfu.qualitycontrol.exception.NoDefectsException;
import ru.urfu.qualitycontrol.service.SamplingProbability;

import java.math.BigDecimal;

public final class MinimumSample extends BatchCalculation {
    private final int defects;
    private final BigDecimal detectionPercent;

    public MinimumSample(int batchSize, int defects, BigDecimal detectionPercent) {
        super(batchSize);
        CalculationParameters.checkDefects(batchSize, defects);
        this.defects = defects;
        this.detectionPercent = CalculationParameters.checkPercent(detectionPercent);
    }

    @Override
    public CalculationType type() {
        return CalculationType.MINIMUM_SAMPLE;
    }

    public int defects() {
        return defects;
    }

    public BigDecimal detectionPercent() {
        return detectionPercent;
    }

    @Override
    public String calculateValue() throws NoDefectsException {
        if (defects == 0) {
            throw new NoDefectsException();
        }

        BigDecimal allowedMiss = BigDecimal.ONE.subtract(detectionPercent.movePointLeft(2));
        int first = 1;
        int last = batchSize() - defects + 1;
        while (first < last) {
            int middle = first + (last - first) / 2;
            if (SamplingProbability.compareMissProbability(batchSize(), defects, middle, allowedMiss) <= 0) {
                last = middle;
            } else {
                first = middle + 1;
            }
        }
        return Integer.toString(first);
    }

    @Override
    public String toString() {
        return type().title() + " (" + batchDescription() + ", дефектных " + defects
                + ", требуемая вероятность " + detectionPercent.toPlainString() + "%)";
    }
}
