package ru.urfu.qualitycontrol.model;

import ru.urfu.qualitycontrol.service.SamplingProbability;

import java.math.BigDecimal;

public final class UpperDefectLimit extends BatchCalculation {
    private final int sampleSize;
    private final BigDecimal confidencePercent;

    public UpperDefectLimit(int batchSize, int sampleSize, BigDecimal confidencePercent) {
        super(batchSize);
        CalculationParameters.checkSample(batchSize, sampleSize);
        this.sampleSize = sampleSize;
        this.confidencePercent = CalculationParameters.checkPercent(confidencePercent);
    }

    @Override
    public CalculationType type() {
        return CalculationType.UPPER_DEFECT_LIMIT;
    }

    public int sampleSize() {
        return sampleSize;
    }

    public BigDecimal confidencePercent() {
        return confidencePercent;
    }

    @Override
    public BigDecimal calculate() {
        BigDecimal allowedMiss = BigDecimal.ONE.subtract(confidencePercent.movePointLeft(2));
        int first = 0;
        int last = batchSize() - sampleSize;
        while (first < last) {
            int middle = last - (last - first) / 2;
            if (SamplingProbability.compareMissProbability(batchSize(), middle, sampleSize, allowedMiss) >= 0) {
                first = middle;
            } else {
                last = middle - 1;
            }
        }
        return BigDecimal.valueOf(first);
    }

    @Override
    public String toString() {
        return type().title() + " (брака в выборке нет, " + batchDescription()
                + ", размер выборки " + sampleSize + ", доверительная вероятность "
                + confidencePercent.toPlainString() + "%)";
    }

    @Override
    public boolean equals(Object other) {
        if (!super.equals(other)) {
            return false;
        }
        UpperDefectLimit calculation = (UpperDefectLimit) other;
        return sampleSize == calculation.sampleSize && confidencePercent.equals(calculation.confidencePercent);
    }

    @Override
    public int hashCode() {
        return 31 * (31 * super.hashCode() + sampleSize) + confidencePercent.hashCode();
    }
}
