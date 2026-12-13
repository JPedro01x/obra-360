package br.com.obra360.infrastructure.config;

import br.com.obra360.application.port.out.MedicaoFisicaReadPort;
import br.com.obra360.application.port.out.GerenciarMedicoesFisicasPort;
import br.com.obra360.application.usecase.GerenciarMedicoesFisicas;
import br.com.obra360.application.usecase.ListMedicoesFisicas;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MedicaoFisicaUseCaseConfiguration {
    @Bean
    ListMedicoesFisicas listMedicoesFisicas(MedicaoFisicaReadPort readPort) {
        return new ListMedicoesFisicas(readPort);
    }

    @Bean
    GerenciarMedicoesFisicas gerenciarMedicoesFisicas(GerenciarMedicoesFisicasPort port, ListMedicoesFisicas list) {
        return new GerenciarMedicoesFisicas(port, list);
    }
}
