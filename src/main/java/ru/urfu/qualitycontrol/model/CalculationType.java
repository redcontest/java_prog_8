package ru.urfu.qualitycontrol.model;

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

    String formatResult(String value) {
        return switch (this) {
            case DETECTION_PROBABILITY -> value.replace('.', ',') + "%";
            case MINIMUM_SAMPLE, UPPER_DEFECT_LIMIT -> value;
        };
    }
}
