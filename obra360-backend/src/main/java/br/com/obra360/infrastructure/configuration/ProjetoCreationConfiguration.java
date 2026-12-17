package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.ProjetoCriacaoPort;
import br.com.obra360.application.port.out.ProjetoArquivamentoPort;
import br.com.obra360.application.port.out.ProjetoAtualizacaoPort;
import br.com.obra360.application.port.out.ProjetoMateriaisPlanejadosPort;
import br.com.obra360.application.port.out.CopiarEquipeProjetoPort;
import br.com.obra360.application.port.out.ProjetoAcessoClientePort;
import br.com.obra360.application.port.out.AtribuirResponsaveisProjetoPort;
import br.com.obra360.application.port.out.DispensarEtapaProjetoPort;
import br.com.obra360.application.port.out.ProjetoConfiguracaoReadPort;
import br.com.obra360.application.port.out.ResolverCepProjetoPort;
import br.com.obra360.application.port.out.BuscarLojasMaterialProjetoPort;
import br.com.obra360.application.port.out.ConsultarConfiguracaoProjetoPort;
import br.com.obra360.application.port.out.RegistrosArquivadosPort;
import br.com.obra360.application.usecase.CriarProjeto;
import br.com.obra360.application.usecase.AtualizarProjeto;
import br.com.obra360.application.usecase.ArquivarProjeto;
import br.com.obra360.application.usecase.RestaurarProjeto;
import br.com.obra360.application.usecase.ListarProjetosArquivados;
import br.com.obra360.application.usecase.PlanejarMaterialProjeto;
import br.com.obra360.application.usecase.AtualizarMaterialPlanejadoProjeto;
import br.com.obra360.application.usecase.CopiarEquipeProjeto;
import br.com.obra360.application.usecase.AtualizarUnidadeAcessoCliente;
import br.com.obra360.application.usecase.ConcederAcessoExterno;
import br.com.obra360.application.usecase.RevogarAcessoExterno;
import br.com.obra360.application.port.out.GerenciarAcessoExternoPort;
import br.com.obra360.application.usecase.ReservarUnidadeCorretor;
import br.com.obra360.application.port.out.ReservarUnidadeImobiliariaPort;
import br.com.obra360.application.usecase.ListarPlantasPublicadasCliente;
import br.com.obra360.application.usecase.ConsultarPlantaPublicadaCliente;
import br.com.obra360.application.port.out.PlantasPublicadasClientePort;
import br.com.obra360.application.usecase.AtribuirResponsaveisProjetoUseCase;
import br.com.obra360.application.usecase.DispensarEtapaProjeto;
import br.com.obra360.application.usecase.ListarEquipesDisponiveisProjeto;
import br.com.obra360.application.usecase.ListarOpcoesConfiguracaoProjeto;
import br.com.obra360.application.usecase.ResolverCepProjeto;
import br.com.obra360.application.usecase.BuscarLojasMaterialProjeto;
import br.com.obra360.application.usecase.ConsultarConfiguracaoProjeto;
import br.com.obra360.application.usecase.ListarRegistrosArquivados;
import br.com.obra360.application.usecase.NotificacaoService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ProjetoCreationConfiguration {
    @Bean
    CriarProjeto criarProjeto(ProjetoCriacaoPort projects, NotificacaoService notifications) {
        return new CriarProjeto(projects, notifications);
    }

    @Bean
    AtualizarProjeto atualizarProjeto(ProjetoAtualizacaoPort projects, NotificacaoService notifications) {
        return new AtualizarProjeto(projects, notifications);
    }

    @Bean
    ArquivarProjeto arquivarProjeto(ProjetoArquivamentoPort projects) {
        return new ArquivarProjeto(projects);
    }

    @Bean
    RestaurarProjeto restaurarProjeto(ProjetoArquivamentoPort projects) {
        return new RestaurarProjeto(projects);
    }

    @Bean
    ListarProjetosArquivados listarProjetosArquivados(ProjetoArquivamentoPort projects) {
        return new ListarProjetosArquivados(projects);
    }

    @Bean
    ListarRegistrosArquivados listarRegistrosArquivados(RegistrosArquivadosPort registros) {
        return new ListarRegistrosArquivados(registros);
    }

    @Bean
    PlanejarMaterialProjeto planejarMaterialProjeto(ProjetoMateriaisPlanejadosPort materials) {
        return new PlanejarMaterialProjeto(materials);
    }

    @Bean
    AtualizarMaterialPlanejadoProjeto atualizarMaterialPlanejadoProjeto(ProjetoMateriaisPlanejadosPort materials) {
        return new AtualizarMaterialPlanejadoProjeto(materials);
    }

    @Bean
    CopiarEquipeProjeto copiarEquipeProjeto(CopiarEquipeProjetoPort teams) {
        return new CopiarEquipeProjeto(teams);
    }

    @Bean
    AtualizarUnidadeAcessoCliente atualizarUnidadeAcessoCliente(ProjetoAcessoClientePort clientAccess) {
        return new AtualizarUnidadeAcessoCliente(clientAccess);
    }

    @Bean
    ConcederAcessoExterno concederAcessoExterno(GerenciarAcessoExternoPort accesses) {
        return new ConcederAcessoExterno(accesses);
    }

    @Bean
    RevogarAcessoExterno revogarAcessoExterno(GerenciarAcessoExternoPort accesses) {
        return new RevogarAcessoExterno(accesses);
    }

    @Bean
    ReservarUnidadeCorretor reservarUnidadeCorretor(ReservarUnidadeImobiliariaPort reservations) {
        return new ReservarUnidadeCorretor(reservations);
    }

    @Bean
    ListarPlantasPublicadasCliente listarPlantasPublicadasCliente(PlantasPublicadasClientePort plans) {
        return new ListarPlantasPublicadasCliente(plans);
    }

    @Bean
    ConsultarPlantaPublicadaCliente consultarPlantaPublicadaCliente(PlantasPublicadasClientePort plans) {
        return new ConsultarPlantaPublicadaCliente(plans);
    }

    @Bean
    AtribuirResponsaveisProjetoUseCase atribuirResponsaveisProjeto(AtribuirResponsaveisProjetoPort assignments) {
        return new AtribuirResponsaveisProjetoUseCase(assignments);
    }

    @Bean
    DispensarEtapaProjeto dispensarEtapaProjeto(DispensarEtapaProjetoPort steps) {
        return new DispensarEtapaProjeto(steps);
    }

    @Bean
    ListarEquipesDisponiveisProjeto listarEquipesDisponiveisProjeto(ProjetoConfiguracaoReadPort projects) {
        return new ListarEquipesDisponiveisProjeto(projects);
    }

    @Bean
    ListarOpcoesConfiguracaoProjeto listarOpcoesConfiguracaoProjeto(ProjetoConfiguracaoReadPort projects) {
        return new ListarOpcoesConfiguracaoProjeto(projects);
    }

    @Bean
    ResolverCepProjeto resolverCepProjeto(ResolverCepProjetoPort resolverCep) {
        return new ResolverCepProjeto(resolverCep);
    }

    @Bean
    BuscarLojasMaterialProjeto buscarLojasMaterialProjeto(BuscarLojasMaterialProjetoPort lojas) {
        return new BuscarLojasMaterialProjeto(lojas);
    }

    @Bean
    ConsultarConfiguracaoProjeto consultarConfiguracaoProjeto(ConsultarConfiguracaoProjetoPort configuracao) {
        return new ConsultarConfiguracaoProjeto(configuracao);
    }
}
