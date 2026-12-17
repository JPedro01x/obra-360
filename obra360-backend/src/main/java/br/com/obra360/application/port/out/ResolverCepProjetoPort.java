package br.com.obra360.application.port.out;

public interface ResolverCepProjetoPort {
    String resolver(long empresaId, long projetoId, String cep);
}
