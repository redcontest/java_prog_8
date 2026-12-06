package ru.urfu.qualitycontrol.model;

import ru.urfu.qualitycontrol.exception.SampleExceedsBatchException;

import java.math.BigDecimal;
import java.util.Objects;

public final class CalculationParameters {
    private CalculationParameters() {
    }

    static void checkBatchSize(int batchSize) {
        if (batchSize <= 0) {
            throw new IllegalArgumentException("Партия должна содержать хотя бы одно изделие.");
        }
    }

    static void checkDefects(int batchSize, int defects) {
        if (defects < 0 || defects > batchSize) {
            throw new IllegalArgumentException("Число дефектных изделий должно быть от 0 до размера партии.");
        }
    }

    static void checkSample(int batchSize, int sampleSize) {
        if (sampleSize <= 0) {
            throw new IllegalArgumentException("Размер выборки должен быть положительным.");
        }
        if (sampleSize > batchSize) {
            throw new SampleExceedsBatchException(batchSize, sampleSize);
        }
    }

    public static BigDecimal parsePercent(String text) {
        if (text.contains("e") || text.contains("E")) {
            throw new IllegalArgumentException("Введите вероятность в обычной десятичной записи.");
        }
        try {
            return new BigDecimal(text.replace(',', '.'));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Введите вероятность числом.");
        }
    }

    static BigDecimal checkPercent(BigDecimal percent) {
        Objects.requireNonNull(percent, "Не указана вероятность.");
        if (percent.signum() <= 0 || percent.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Вероятность должна быть больше 0% и не больше 100%.");
        }
        return percent.stripTrailingZeros();
    }
}
