package br.com.obra360.application.usecase;

import br.com.obra360.application.model.ProjetoObra;
import br.com.obra360.application.port.out.ProjetosObraPort;
import java.util.Optional;

public class BuscarProjetoObra {
    private final ProjetosObraPort projetos;
    public BuscarProjetoObra(ProjetosObraPort projetos) { this.projetos = projetos; }
    public Optional<ProjetoObra> executar(long id) { return projetos.buscar(id); }
}
