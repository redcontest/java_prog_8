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

    @Override
    public boolean equals(Object other) {
        return other != null && getClass() == other.getClass()
                && batchSize == ((BatchCalculation) other).batchSize;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(batchSize);
    }
}
