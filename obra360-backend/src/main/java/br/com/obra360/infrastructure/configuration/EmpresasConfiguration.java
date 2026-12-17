package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.EmpresasPort;
import br.com.obra360.application.usecase.BuscarEmpresa;
import br.com.obra360.application.usecase.CadastrarEmpresa;
import br.com.obra360.application.usecase.ListarEmpresas;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class EmpresasConfiguration {
    @Bean ListarEmpresas listarEmpresas(EmpresasPort empresas) { return new ListarEmpresas(empresas); }
    @Bean BuscarEmpresa buscarEmpresa(EmpresasPort empresas) { return new BuscarEmpresa(empresas); }
    @Bean CadastrarEmpresa cadastrarEmpresa(EmpresasPort empresas) { return new CadastrarEmpresa(empresas); }
}
