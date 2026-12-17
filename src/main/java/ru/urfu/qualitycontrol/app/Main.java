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
import java.nio.charset.StandardCharsets;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;
import java.util.function.Supplier;

public class Main {
    private static final String CANCEL = "q";
    private final CalculationCsv storage = new CalculationCsv(Path.of("calculations.csv"));
    private QualityCalculations calculations;

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("--demo-errors")) {
            showErrors();
            return;
        }
        new Main().run();
    }

    private void run() {
        System.out.println("Выборочный контроль качества партии. Изделия выбираются случайно и без возвращения.");
        try {
            calculations = storage.load();
        } catch (NoSuchFileException exception) {
            calculations = examples();
        } catch (IOException exception) {
            System.err.println("Не удалось прочитать calculations.csv. " + exception.getMessage());
            return;
        }

        for (QualityCalculation calculation : calculations) {
            System.out.println(calculation);
            printResult(calculation);
        }
        try (var input = new Scanner(System.in, StandardCharsets.UTF_8)) {
            runMainMenu(input);
        }
    }

    private void runMainMenu(Scanner input) {
        while (true) {
            System.out.println("""

                    Главное меню
                    1. Выполнить расчёт
                    2. Информация о программе
                    3. Информация о разработчике
                    4. Показать примеры расчётов
                    0. Выход
                    Выберите пункт:""");
            if (!input.hasNext()) {
                return;
            }

            switch (input.next()) {
                case "1" -> runCalculationMenu(input);
                case "2" -> printProgramInfo();
                case "3" -> System.out.println("Разработчик: Соколов РИ-250911.");
                case "4" -> showExamples();
                case "0" -> {
                    System.out.println("Работа программы завершена.");
                    return;
                }
                default -> System.out.println("Неизвестная команда. Выберите пункт от 0 до 4.");
            }
        }
    }

    private void runCalculationMenu(Scanner input) {
        while (true) {
            System.out.println("""

                    Расчёты
                    1. Найти вероятность обнаружить хотя бы одно дефектное изделие
                    2. Подобрать минимальный размер выборки
                    3. Найти верхнюю доверительную границу числа дефектных изделий при нуле находок
                    0. Вернуться в главное меню
                    Выберите расчёт:""");
            if (!input.hasNext()) {
                return;
            }

            switch (input.next()) {
                case "1" -> runCalculation(input, CalculationType.DETECTION_PROBABILITY);
                case "2" -> runCalculation(input, CalculationType.MINIMUM_SAMPLE);
                case "3" -> runCalculation(input, CalculationType.UPPER_DEFECT_LIMIT);
                case "0" -> {
                    return;
                }
                default -> System.out.println("Неизвестная команда. Выберите пункт от 0 до 3.");
            }
        }
    }

    private void runCalculation(Scanner input, CalculationType type) {
        QualityCalculation calculation = readCalculation(input, type);
        if (calculation == null || !printResult(calculation)) {
            return;
        }
        QualityCalculations updated = calculations.withCalculation(calculation);
        try {
            storage.save(updated);
            calculations = updated;
        } catch (IOException exception) {
            System.err.println("Не удалось сохранить calculations.csv. " + exception.getMessage());
        }
    }

    private static QualityCalculation readCalculation(Scanner input, CalculationType type) {
        BigDecimal batch = readNumber(input, "Количество изделий в партии", 1, Integer.MAX_VALUE, true);
        if (batch == null) {
            return null;
        }

        int batchSize = batch.intValueExact();
        BigDecimal second = type == CalculationType.UPPER_DEFECT_LIMIT
                ? readNumber(input, "Размер проверенной выборки", 1, batchSize, true)
                : readNumber(input, "Предполагаемое число дефектных изделий в партии", 0, batchSize, true);
        if (second == null) {
            return null;
        }

        BigDecimal third = switch (type) {
            case DETECTION_PROBABILITY -> readNumber(input, "Размер выборки", 1, batchSize, true);
            case MINIMUM_SAMPLE -> readNumber(input, "Требуемая вероятность обнаружения, %", 0, 100, false);
            case UPPER_DEFECT_LIMIT -> readNumber(input, "Доверительная вероятность, %", 0, 100, false);
        };
        if (third == null) {
            return null;
        }

        int count = second.intValueExact();
        return switch (type) {
            case DETECTION_PROBABILITY -> new DetectionProbability(batchSize, count, third.intValueExact());
            case MINIMUM_SAMPLE -> new MinimumSample(batchSize, count, third);
            case UPPER_DEFECT_LIMIT -> new UpperDefectLimit(batchSize, count, third);
        };
    }

    private static BigDecimal readNumber(Scanner input, String label, int minimum, int maximum, boolean integer) {
        String range = integer
                ? "целое число от " + minimum + " до " + maximum
                : "число больше 0 и не больше 100";

        while (true) {
            System.out.println(label + " (" + range + ", q для возврата в меню):");
            if (!input.hasNext()) {
                return null;
            }

            String token = input.next();
            if (CANCEL.equalsIgnoreCase(token)) {
                return null;
            }

            try {
                BigDecimal number = integer
                        ? BigDecimal.valueOf(Integer.parseInt(token))
                        : CalculationParameters.parsePercent(token);
                if (isValidNumber(number, minimum, maximum, integer)) {
                    return number;
                }
            } catch (IllegalArgumentException exception) {
                System.out.println(integer ? "Введите целое число." : exception.getMessage());
                continue;
            }

            System.out.println("Некорректное значение. Повторите ввод или введите q для возврата в меню.");
        }
    }

    private static boolean isValidNumber(BigDecimal value, int minimum, int maximum, boolean integer) {
        int lowerComparison = value.compareTo(BigDecimal.valueOf(minimum));
        return (integer ? lowerComparison >= 0 : lowerComparison > 0)
                && value.compareTo(BigDecimal.valueOf(maximum)) <= 0;
    }

    private static QualityCalculations examples() {
        return new QualityCalculations(
                new DetectionProbability(10, 2, 3),
                new MinimumSample(10, 2, BigDecimal.valueOf(50)),
                new UpperDefectLimit(10, 3, BigDecimal.valueOf(95))
        );
    }

    private static void showExamples() {
        QualityCalculations examples = examples();
        for (QualityCalculation calculation : examples) {
            System.out.println(calculation);
            printResult(calculation);
        }

        QualityCalculation first = examples.iterator().next();
        QualityCalculation same = new DetectionProbability(10, 2, 3);
        QualityCalculation different = new DetectionProbability(10, 2, 4);
        System.out.println("equals для одинаковых параметров: " + first.equals(same));
        System.out.println("equals для разных размеров выборки: " + first.equals(different));
        System.out.println("hashCode для равных объектов: " + first.hashCode() + " и " + same.hashCode());
        System.out.println();
        System.out.println("Интерфейс QualityCalculation объявляет метод calculate() для всех трёх расчётов.");
        System.out.println("MinimumSample и UpperDefectLimit наследуют размер партии от BatchCalculation.");
        System.out.println("Запись DetectionProbability хранит размер партии, число дефектных изделий и размер выборки.");
        System.out.println("Коллекция QualityCalculations реализует Iterable<QualityCalculation>.");
        System.out.println("Цикл for-each получает через iterator() итератор списка и вызывает calculate() для каждого объекта.");
    }

    private static void printProgramInfo() {
        System.out.println("Программа помогает спланировать выборочный контроль качества партии.");
        System.out.println("Изделия выбираются случайно, каждое изделие может попасть в выборку только один раз.");
        System.out.println("Верхняя доверительная граница применяется, когда в проверенной выборке дефектов не нашли.");
    }

    private static boolean printResult(QualityCalculation calculation) {
        try {
            System.out.println(calculation.formatResult(calculation.calculate()));
            return true;
        } catch (NoDefectsException exception) {
            System.err.println("Ошибка: " + exception.getMessage());
            return false;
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
            try {
                printResult(example.get());
            } catch (IllegalArgumentException | NullPointerException | SampleExceedsBatchException exception) {
                System.err.println("Ошибка: " + exception.getMessage());
            }
        }
    }
}
