package ru.urfu.qualitycontrol.model;

import java.math.BigDecimal;

public enum CalculationType {
    DETECTION_PROBABILITY("Вероятность обнаружения брака"),
    MINIMUM_SAMPLE("Минимальный размер выборки"),
    UPPER_DEFECT_LIMIT("Верхняя граница числа дефектных изделий");

    private final String title;

    CalculationType(String title) {
        this.title = title;
    }

    String title() {
        return title;
    }

    String formatResult(BigDecimal value) {
        return switch (this) {
            case DETECTION_PROBABILITY -> "Вероятность обнаружить брак: "
                    + value.stripTrailingZeros().toPlainString().replace('.', ',') + "%.";
            case MINIMUM_SAMPLE -> value.signum() == 0
                    ? "Если в партии нет дефектных изделий, обнаружить брак невозможно."
                    : title + ": " + value + ".";
            case UPPER_DEFECT_LIMIT -> "Верхняя доверительная граница числа дефектных изделий: " + value + ".";
        };
    }
}
