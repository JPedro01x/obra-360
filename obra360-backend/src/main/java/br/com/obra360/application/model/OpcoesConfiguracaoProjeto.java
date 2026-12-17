package br.com.obra360.application.model;

import java.util.List;

public record OpcoesConfiguracaoProjeto(List<FuncionarioOpcaoProjeto> funcionarios,
                                        List<EquipeOpcaoProjeto> equipes) {}
