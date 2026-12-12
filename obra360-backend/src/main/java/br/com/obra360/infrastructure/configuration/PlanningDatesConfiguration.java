package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.CronogramaPort;
import br.com.obra360.application.port.out.CatalogoCronogramaPort;
import br.com.obra360.application.service.CronogramaDomainService;
import br.com.obra360.application.usecase.GerenciarCronograma;

import br.com.obra360.application.service.PlanningDates;
import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class PlanningDatesConfiguration {
    @Bean
    CronogramaDomainService cronogramaDomainService(CatalogoCronogramaPort catalogo) {
        return new CronogramaDomainService(catalogo);
    }

    @Bean
    GerenciarCronograma gerenciarCronograma(CronogramaPort port, PlanningDates dates) {
        return new GerenciarCronograma(port, dates);
    }

    @Bean
    PlanningDates planningDates(@Value("${obra360.business-zone:America/Sao_Paulo}") String zone) {
        return new PlanningDates(Clock.system(ZoneId.of(zone)));
    }
}
