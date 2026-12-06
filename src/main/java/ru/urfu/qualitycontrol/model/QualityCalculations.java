package ru.urfu.qualitycontrol.model;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class QualityCalculations implements Iterable<QualityCalculation> {
    private final List<QualityCalculation> calculations;

    public QualityCalculations(QualityCalculation... calculations) {
        this(List.of(calculations));
    }

    public QualityCalculations(List<QualityCalculation> calculations) {
        this.calculations = List.copyOf(calculations);
    }

    public QualityCalculations withCalculation(QualityCalculation calculation) {
        List<QualityCalculation> updated = new ArrayList<>(calculations);
        updated.add(calculation);
        return new QualityCalculations(updated);
    }

    @Override
    public Iterator<QualityCalculation> iterator() {
        return calculations.iterator();
    }
}
