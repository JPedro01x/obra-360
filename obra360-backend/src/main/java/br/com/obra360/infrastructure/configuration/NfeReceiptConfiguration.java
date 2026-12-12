package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.NfeReceiptPort;
import br.com.obra360.application.port.out.EntradaEstoqueLegadaPort;
import br.com.obra360.application.service.EstoqueService;
import br.com.obra360.application.service.NfeReceiptService;
import br.com.obra360.domain.service.ValidadorSefazDomainService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class NfeReceiptConfiguration {
    @Bean
    EstoqueService estoqueService(EntradaEstoqueLegadaPort port, ValidadorSefazDomainService validator) {
        return new EstoqueService(port, validator);
    }

    @Bean
    ValidadorSefazDomainService validadorSefazDomainService() {
        return new ValidadorSefazDomainService();
    }

    @Bean
    NfeReceiptService nfeReceiptService(NfeReceiptPort port, ValidadorSefazDomainService validator) {
        return new NfeReceiptService(port, validator);
    }
}
