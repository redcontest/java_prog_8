package ru.urfu.qualitycontrol.app;

import ru.urfu.qualitycontrol.exception.NoDefectsException;
import ru.urfu.qualitycontrol.exception.SampleExceedsBatchException;
import ru.urfu.qualitycontrol.model.CalculationParameters;
import ru.urfu.qualitycontrol.model.CalculationType;
import ru.urfu.qualitycontrol.model.DetectionProbability;
import ru.urfu.qualitycontrol.model.MinimumSample;
import ru.urfu.qualitycontrol.model.QualityCalculation;
import ru.urfu.qualitycontrol.model.QualityCalculations;
import ru.urfu.qualitycontrol.model.UpperDefectLimit;
import ru.urfu.qualitycontrol.storage.CalculationCsv;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.function.Supplier;

public class Main {
    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("--demo-errors")) {
            showErrors();
            return;
        }

        System.out.println("Выборочный контроль качества партии. Изделия выбираются случайно и без возвращения.");
        CalculationCsv storage = new CalculationCsv(Path.of("calculations.csv"));
        QualityCalculations calculations;
        try {
            calculations = storage.load();
        } catch (NoSuchFileException exception) {
            calculations = new QualityCalculations(
                    new DetectionProbability(10, 2, 3),
                    new MinimumSample(10, 2, BigDecimal.valueOf(50)),
                    new UpperDefectLimit(10, 3, BigDecimal.valueOf(95))
            );
        } catch (IOException exception) {
            System.err.println("Не удалось прочитать calculations.csv. " + exception.getMessage());
            return;
        }

        for (QualityCalculation calculation : calculations) {
            printResult(calculation);
        }
        try (Scanner input = new Scanner(System.in)) {
            runMenu(input, storage, calculations);
        }
    }

    private static void runMenu(Scanner input, CalculationCsv storage, QualityCalculations calculations) {
        while (true) {
            System.out.println("""

                    1. Вероятность обнаружения брака
                    2. Минимальный размер выборки
                    3. Верхняя граница числа дефектных изделий
                    0. Выход""");
            System.out.print("Выберите расчёт: ");
            if (!input.hasNextLine()) {
                return;
            }
            String choice = input.nextLine().trim();
            if (choice.equals("0")) {
                return;
            }

            try {
                QualityCalculation calculation = readCalculation(input, choice);
                String result = calculation.calculate();
                QualityCalculations updated = calculations.withCalculation(calculation);
                storage.save(updated);
                calculations = updated;
                System.out.println(calculation + " → " + result);
            } catch (NoSuchElementException exception) {
                return;
            } catch (IllegalArgumentException | SampleExceedsBatchException | NoDefectsException exception) {
                System.err.println("Ошибка: " + exception.getMessage());
            } catch (IOException exception) {
                System.err.println("Не удалось сохранить calculations.csv. " + exception.getMessage());
            }
        }
    }

    private static QualityCalculation readCalculation(Scanner input, String choice) {
        CalculationType type = switch (choice) {
            case "1" -> CalculationType.DETECTION_PROBABILITY;
            case "2" -> CalculationType.MINIMUM_SAMPLE;
            case "3" -> CalculationType.UPPER_DEFECT_LIMIT;
            default -> throw new IllegalArgumentException("Выберите пункт от 0 до 3.");
        };
        int batchSize = readInt(input, "Размер партии: ");
        return switch (type) {
            case DETECTION_PROBABILITY -> new DetectionProbability(batchSize,
                    readInt(input, "Число дефектных изделий: "), readInt(input, "Размер выборки: "));
            case MINIMUM_SAMPLE -> new MinimumSample(batchSize,
                    readInt(input, "Число дефектных изделий: "), readPercent(input, "Требуемая вероятность (%): "));
            case UPPER_DEFECT_LIMIT -> new UpperDefectLimit(batchSize,
                    readInt(input, "Размер выборки: "), readPercent(input, "Доверительная вероятность (%): "));
        };
    }

    private static int readInt(Scanner input, String prompt) {
        System.out.print(prompt);
        try {
            return Integer.parseInt(input.nextLine().trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Введите целое число.");
        }
    }

    private static BigDecimal readPercent(Scanner input, String prompt) {
        System.out.print(prompt);
        return CalculationParameters.parsePercent(input.nextLine().trim());
    }

    private static void runCalculations(Supplier<QualityCalculations> createCalculations) {
        try {
            for (QualityCalculation calculation : createCalculations.get()) {
                printResult(calculation);
            }
        } catch (IllegalArgumentException | NullPointerException | SampleExceedsBatchException exception) {
            System.err.println("Ошибка: " + exception.getMessage());
        }
    }

    private static void printResult(QualityCalculation calculation) {
        try {
            System.out.println(calculation + " → " + calculation.calculate());
        } catch (NoDefectsException exception) {
            System.err.println("Ошибка: " + exception.getMessage());
        }
    }

    private static void showErrors() {
        List<Supplier<QualityCalculation>> examples = List.of(
                () -> new DetectionProbability(0, 0, 1),
                () -> new UpperDefectLimit(10, 3, null),
                () -> new MinimumSample(10, 0, BigDecimal.valueOf(50)),
                () -> new DetectionProbability(10, 2, 11)
        );

        for (Supplier<QualityCalculation> example : examples) {
            runCalculations(() -> new QualityCalculations(example.get()));
        }
    }
}
