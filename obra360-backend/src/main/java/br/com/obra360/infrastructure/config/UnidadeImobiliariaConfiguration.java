package br.com.obra360.infrastructure.config;

import br.com.obra360.application.port.out.UnidadeImobiliariaReadPort;
import br.com.obra360.application.port.out.VendasImobiliariasPort;
import br.com.obra360.application.usecase.AbrirGarantiaPosVenda;
import br.com.obra360.application.usecase.CadastrarUnidadeImobiliaria;
import br.com.obra360.application.usecase.ListarGarantiasPosVenda;
import br.com.obra360.application.usecase.ListarUnidadesImobiliarias;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UnidadeImobiliariaConfiguration {
    @Bean
    ListarUnidadesImobiliarias listarUnidadesImobiliarias(UnidadeImobiliariaReadPort port) {
        return new ListarUnidadesImobiliarias(port);
    }

    @Bean CadastrarUnidadeImobiliaria cadastrarUnidadeImobiliaria(VendasImobiliariasPort port) {
        return new CadastrarUnidadeImobiliaria(port);
    }
    @Bean AbrirGarantiaPosVenda abrirGarantiaPosVenda(VendasImobiliariasPort port) {
        return new AbrirGarantiaPosVenda(port);
    }
    @Bean ListarGarantiasPosVenda listarGarantiasPosVenda(VendasImobiliariasPort port) {
        return new ListarGarantiasPosVenda(port);
    }
}
