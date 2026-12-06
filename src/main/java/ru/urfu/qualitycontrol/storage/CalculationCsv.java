package ru.urfu.qualitycontrol.storage;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import ru.urfu.qualitycontrol.exception.SampleExceedsBatchException;
import ru.urfu.qualitycontrol.model.CalculationParameters;
import ru.urfu.qualitycontrol.model.CalculationType;
import ru.urfu.qualitycontrol.model.DetectionProbability;
import ru.urfu.qualitycontrol.model.MinimumSample;
import ru.urfu.qualitycontrol.model.QualityCalculation;
import ru.urfu.qualitycontrol.model.QualityCalculations;
import ru.urfu.qualitycontrol.model.UpperDefectLimit;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public final class CalculationCsv {
    private static final CSVFormat WRITE_FORMAT = CSVFormat.RFC4180.builder()
            .setHeader("type", "batchSize", "defects", "sampleSize", "percent")
            .get();
    private static final CSVFormat READ_FORMAT = CSVFormat.RFC4180.builder()
            .setHeader()
            .setSkipHeaderRecord(true)
            .get();

    private final Path file;

    public CalculationCsv(Path file) {
        this.file = file.toAbsolutePath();
    }

    public QualityCalculations load() throws IOException {
        List<QualityCalculation> calculations = new ArrayList<>();
        try (CSVParser parser = CSVParser.parse(file, StandardCharsets.UTF_8, READ_FORMAT)) {
            if (!parser.getHeaderNames().equals(List.of(WRITE_FORMAT.getHeader()))) {
                throw new IOException("Неверные заголовки столбцов CSV.");
            }
            for (CSVRecord row : parser) {
                if (!row.isConsistent()) {
                    throw new IOException("Неверное число столбцов в записи " + row.getRecordNumber() + ".");
                }
                calculations.add(readCalculation(row));
            }
        } catch (UncheckedIOException exception) {
            throw exception.getCause();
        } catch (IllegalArgumentException | SampleExceedsBatchException exception) {
            throw new IOException("Некорректные данные в CSV.", exception);
        }
        return new QualityCalculations(calculations);
    }

    public void save(QualityCalculations calculations) throws IOException {
        Path temporaryFile = Files.createTempFile(file.getParent(), "calculations-", ".tmp");
        try {
            try (CSVPrinter printer = WRITE_FORMAT.print(temporaryFile, StandardCharsets.UTF_8)) {
                for (QualityCalculation calculation : calculations) {
                    writeCalculation(printer, calculation);
                }
            }
            Files.move(temporaryFile, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }

    private static QualityCalculation readCalculation(CSVRecord row) {
        CalculationType type = CalculationType.valueOf(row.get("type"));
        int batchSize = Integer.parseInt(row.get("batchSize"));
        return switch (type) {
            case DETECTION_PROBABILITY -> new DetectionProbability(batchSize,
                    Integer.parseInt(row.get("defects")), Integer.parseInt(row.get("sampleSize")));
            case MINIMUM_SAMPLE -> new MinimumSample(batchSize,
                    Integer.parseInt(row.get("defects")), CalculationParameters.parsePercent(row.get("percent")));
            case UPPER_DEFECT_LIMIT -> new UpperDefectLimit(batchSize,
                    Integer.parseInt(row.get("sampleSize")), CalculationParameters.parsePercent(row.get("percent")));
        };
    }

    private static void writeCalculation(CSVPrinter printer, QualityCalculation calculation) throws IOException {
        switch (calculation) {
            case DetectionProbability detection -> printer.printRecord(detection.type(), detection.batchSize(),
                    detection.defects(), detection.sampleSize(), "");
            case MinimumSample minimum -> printer.printRecord(minimum.type(), minimum.batchSize(),
                    minimum.defects(), "", minimum.detectionPercent().toPlainString());
            case UpperDefectLimit limit -> printer.printRecord(limit.type(), limit.batchSize(),
                    "", limit.sampleSize(), limit.confidencePercent().toPlainString());
            default -> throw new IllegalArgumentException("Неизвестный тип расчёта.");
        }
    }
}
