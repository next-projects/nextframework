package org.nextframework.exception;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;

import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.context.support.StaticMessageSource;

public class TestMessageSourceResolvableException {

	public static void main(String[] args) {
		Throwable causa = new IllegalStateException("causa");
		MessageSourceResolvableException erro = new MessageSourceResolvableException(causa, "teste.erro", new Object[] { "DT-1" }, "Fallback {0}");
		StaticMessageSource mensagens = new StaticMessageSource();
		mensagens.addMessage("teste.erro", Locale.forLanguageTag("pt-BR"), "Documento {0} inválido");
		mensagens.addMessage("teste.erro", Locale.forLanguageTag("es"), "Documento {0} no válido");
		verifica("Documento DT-1 inválido".equals(mensagens.getMessage(erro, Locale.forLanguageTag("pt-BR"))), "Português");
		verifica("Documento DT-1 no válido".equals(mensagens.getMessage(erro, Locale.forLanguageTag("es"))), "Espanhol");
		verifica("Fallback DT-1".equals(mensagens.getMessage(erro, Locale.ENGLISH)), "Mensagem padrão");
		verifica(erro.getCause() == causa, "Causa preservada");
		BusinessException negocio = new BusinessException("teste.erro", new Object[] { "DT-1" }, "Fallback {0}");
		verifica(!erro.equals(negocio) && !negocio.equals(erro), "Exceções distintas mantêm identidade");
		verifica(erro.equals(erro), "Identidade reflexiva");
		MessageSourceResolvableException outro = new MessageSourceResolvableException("teste.erro", new Object[] { "DT-1" }, "Fallback {0}");
		verifica(new HashSet<>(Arrays.asList(erro, negocio, outro)).size() == 3, "Coleção preserva falhas independentes");
		MessageSourceResolvableException semPadrao = new MessageSourceResolvableException("teste.erro", null, null);
		verifica("teste.erro".equals(semPadrao.getCodes()[0]), "Construtor com nulos sem ambiguidade");
		MessageSourceResolvableException adaptado = new MessageSourceResolvableException(causa);
		verifica(adaptado.getCause() == causa, "Causa da adaptação preservada");
		verifica(causa.toString().equals(adaptado.getMessage()), "Diagnóstico herdado preservado");
		verifica(new MessageSourceResolvableException((Throwable) null).getMessage() == null, "Adaptação de causa nula");
		verifica(!BusinessException.class.isInstance(erro), "Mensagem resolvível não implica regra de negócio");
		verifica(negocio instanceof MessageSourceResolvableException, "Regra de negócio mantém i18n");
		DefaultMessageSourceResolvable resolvivel = new DefaultMessageSourceResolvable(new String[] { "teste.erro" }, new Object[] { "DT-1" }, "Fallback {0}");
		verifica(new MessageSourceResolvableException(causa, resolvivel).getResolvable() == resolvivel, "Resolvable preservado");
		verifica(new BusinessException(causa).getCause() == causa, "Construtor de adaptação preservado");
		System.out.println("MessageSourceResolvableException: OK");
	}

	private static void verifica(boolean condicao, String mensagem) {
		if (!condicao) {
			throw new AssertionError(mensagem);
		}
	}

}
