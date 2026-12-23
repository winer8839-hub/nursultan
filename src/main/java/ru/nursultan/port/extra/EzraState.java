package ru.nursultan.port.extra;

/** Данные EzraDLC, которые кладутся в состояние отрисовки существа. */
public interface EzraState {
    float ezradlc$scale();

    void ezradlc$scale(float value);

    int ezradlc$mode();

    void ezradlc$mode(int value);
}
