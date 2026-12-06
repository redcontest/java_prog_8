package ru.urfu.qualitycontrol.exception;

public class SampleExceedsBatchException extends RuntimeException {
    public SampleExceedsBatchException(int batchSize, int sampleSize) {
        super("Размер выборки (" + sampleSize + ") больше размера партии (" + batchSize + ").");
    }
}
