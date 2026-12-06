package ru.urfu.qualitycontrol.exception;

public class NoDefectsException extends Exception {
    public NoDefectsException() {
        super("В партии нет брака, поэтому подобрать выборку для его обнаружения невозможно.");
    }
}
