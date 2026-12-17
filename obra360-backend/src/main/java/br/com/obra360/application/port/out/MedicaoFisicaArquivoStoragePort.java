package br.com.obra360.application.port.out;

public interface MedicaoFisicaArquivoStoragePort {
    String armazenar(long empresaId, byte[] conteudo) throws Exception;
    byte[] carregar(long empresaId, String chave) throws Exception;
}
