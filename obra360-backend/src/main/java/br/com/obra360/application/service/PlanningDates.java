package br.com.obra360.application.service;

import br.com.obra360.domain.exception.PeriodoPlanejadoInvalidoException;
import java.time.Clock;
import java.time.LocalDate;

/** Date-only planning uses the company's configured business time zone. */
public class PlanningDates {
    private final Clock clock;

    public PlanningDates(Clock clock) {this.clock=clock;}

    public void newPeriod(LocalDate start,LocalDate end) {changedPeriod(start,end,null,null);}

    public void changedPeriod(LocalDate start,LocalDate end,LocalDate previousStart,LocalDate previousEnd) {
        if(start==null || end==null) throw invalid("Informe as datas de início e término.");
        if(end.isBefore(start)) throw invalid("A data final deve ser igual ou posterior ao início.");
        LocalDate today=LocalDate.now(clock);
        if(start.isBefore(today) && !start.equals(previousStart)) throw invalid("A data de início não pode estar no passado.");
        if(end.isBefore(today) && !end.equals(previousEnd)) throw invalid("O prazo final não pode estar no passado.");
    }
    private PeriodoPlanejadoInvalidoException invalid(String message) {return new PeriodoPlanejadoInvalidoException(message);}
}
