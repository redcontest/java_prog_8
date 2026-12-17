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
    public BigDecimal calculate() {
        BigDecimal miss = SamplingProbability.missProbability(batchSize, defects, sampleSize, new BigDecimal("0.00000000001"));
        return BigDecimal.ONE.subtract(miss);
    }

    @Override
    public String calculateValue() {
        return roundedPercent(calculate()).stripTrailingZeros().toPlainString();
    }

    @Override
    public String formatResult(BigDecimal result) {
        return type().formatResult(roundedPercent(result));
    }

    private BigDecimal roundedPercent(BigDecimal result) {
        BigDecimal percent = result.movePointRight(2);
        BigDecimal halfway = percent.setScale(8, RoundingMode.DOWN).add(new BigDecimal("0.000000005"));
        RoundingMode rounding = RoundingMode.HALF_UP;
        if (percent.subtract(halfway).abs().compareTo(new BigDecimal("1e-20")) <= 0) {
            BigDecimal missAtHalfway = BigDecimal.ONE.subtract(halfway.movePointLeft(2));
            int comparison = SamplingProbability.compareMissProbability(batchSize, defects, sampleSize, missAtHalfway);
            rounding = comparison <= 0 ? RoundingMode.UP : RoundingMode.DOWN;
        }
        return percent.setScale(8, rounding);
    }

    @Override
    public String toString() {
        return type().title() + " (" + batchDescription() + ", дефектных " + defects
                + ", размер выборки " + sampleSize + ")";
    }
}
