package ru.urfu.qualitycontrol.service;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;

public final class SamplingProbability {
    private SamplingProbability() {
    }

    public static BigDecimal missProbability(int batchSize, int defects, int sample, BigDecimal cutoff) {
        if (sample > batchSize - defects) {
            return BigDecimal.ZERO;
        }

        int factorCount = Math.min(defects, sample);
        int excluded = Math.max(defects, sample);
        BigDecimal probability = BigDecimal.ONE;
        for (int index = 0; index < factorCount && probability.compareTo(cutoff) >= 0; index++) {
            int remaining = batchSize - index;
            probability = probability.multiply(BigDecimal.valueOf(remaining - excluded))
                    .divide(BigDecimal.valueOf(remaining), MathContext.DECIMAL128);
        }
        return probability;
    }

    public static int compareMissProbability(int batchSize, int defects, int sample, BigDecimal threshold) {
        if (sample > batchSize - defects) {
            return BigDecimal.ZERO.compareTo(threshold);
        }
        if (threshold.signum() == 0) {
            return 1;
        }

        BigDecimal estimate = missProbability(batchSize, defects, sample, threshold.movePointLeft(1));
        BigDecimal difference = estimate.subtract(threshold);
        if (difference.abs().compareTo(threshold.movePointLeft(22)) > 0) {
            return difference.signum();
        }

        int factorCount = Math.min(defects, sample);
        int excluded = Math.max(defects, sample);
        BigInteger numerator = descendingProduct(batchSize - excluded, factorCount);
        BigInteger denominator = descendingProduct(batchSize, factorCount);
        return new BigDecimal(numerator).compareTo(threshold.multiply(new BigDecimal(denominator)));
    }

    private static BigInteger descendingProduct(int start, int length) {
        if (length <= 32) {
            BigInteger product = BigInteger.ONE;
            for (int index = 0; index < length; index++) {
                product = product.multiply(BigInteger.valueOf(start - index));
            }
            return product;
        }

        int half = length / 2;
        return descendingProduct(start, half).multiply(descendingProduct(start - half, length - half));
    }
}
