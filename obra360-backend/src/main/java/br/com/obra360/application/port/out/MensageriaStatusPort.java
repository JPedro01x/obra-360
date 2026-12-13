package br.com.obra360.application.port.out;

public interface MensageriaStatusPort {
    record Contagens(long pendentesPublicacao, long aguardandoProcessamento,
            long processados, long falhasConsumo, long atrasados) {}
    Contagens consultar(Long empresaId);
}
