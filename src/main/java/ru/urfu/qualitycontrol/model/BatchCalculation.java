package ru.urfu.qualitycontrol.model;

abstract class BatchCalculation implements QualityCalculation {
    private final int batchSize;

    BatchCalculation(int batchSize) {
        CalculationParameters.checkBatchSize(batchSize);
        this.batchSize = batchSize;
    }

    @Override
    public int batchSize() {
        return batchSize;
    }
}
