package ru.urfu.qualitycontrol.model;

import ru.urfu.qualitycontrol.service.SamplingProbability;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record DetectionProbability(int batchSize, int defects, int sampleSize) implements QualityCalculation {
    public DetectionProbability {
        CalculationParameters.checkBatchSize(batchSize);
        CalculationParameters.checkDefects(batchSize, defects);
        CalculationParameters.checkSample(batchSize, sampleSize);
    }

    @Override
    public CalculationType type() {
        return CalculationType.DETECTION_PROBABILITY;
    }

    @Override
    public String calculateValue() {
        BigDecimal miss = SamplingProbability.missProbability(batchSize, defects, sampleSize, new BigDecimal("0.00000000001"));
        BigDecimal percent = BigDecimal.ONE.subtract(miss).movePointRight(2);
        BigDecimal halfway = percent.setScale(8, RoundingMode.DOWN).add(new BigDecimal("0.000000005"));
        RoundingMode rounding = RoundingMode.HALF_UP;
        if (percent.subtract(halfway).abs().compareTo(new BigDecimal("1e-20")) <= 0) {
            BigDecimal missAtHalfway = BigDecimal.ONE.subtract(halfway.movePointLeft(2));
            int comparison = SamplingProbability.compareMissProbability(batchSize, defects, sampleSize, missAtHalfway);
            rounding = comparison <= 0 ? RoundingMode.UP : RoundingMode.DOWN;
        }
        return percent.setScale(8, rounding).stripTrailingZeros().toPlainString();
    }

    @Override
    public String toString() {
        return type().title() + " (" + batchDescription() + ", дефектных " + defects
                + ", размер выборки " + sampleSize + ")";
    }
}
