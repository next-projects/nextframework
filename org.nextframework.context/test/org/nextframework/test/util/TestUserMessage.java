package org.nextframework.test.util;

import static org.junit.Assert.*;

import java.util.Locale;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.nextframework.service.ServiceFactory;
import org.nextframework.service.StaticServiceProvider;
import org.springframework.context.MessageSourceResolvable;
import org.nextframework.util.ExceptionUtils;
import org.nextframework.exception.ApplicationException;
import org.nextframework.exception.BusinessException;
import org.springframework.context.MessageSource;
import org.springframework.context.support.StaticMessageSource;

public class TestUserMessage {

	private final StaticMessageSource messages = new StaticMessageSource();

	private MessageSource previousMessageSource;

	@Before
	public void registerMessageSource() throws Exception {
		previousMessageSource = new StaticServiceProvider().getService(MessageSource.class);
		ServiceFactory.registerProvider(new StaticServiceProvider());
		StaticServiceProvider.registerService(MessageSource.class, messages);
	}

	@After
	public void restoreMessageSource() {
		StaticServiceProvider.registerService(MessageSource.class, previousMessageSource);
	}

	private final ExceptionUtils utils = new ExceptionUtils();

	@Test
	public void resolvesMarkedMessageThroughTechnicalWrappersInBothLanguages() {
		messages.addMessage("test.friendly", Locale.forLanguageTag("pt-BR"), "Não foi possível excluir {0}.");
		messages.addMessage("test.friendly", Locale.forLanguageTag("es"), "No se pudo eliminar {0}.");
		FriendlyException friendly = new FriendlyException("test.friendly", new IllegalStateException("SQL diagnostic"));
		Throwable wrapper = new RuntimeException("Spring diagnostic", friendly);
		assertEquals("Não foi possível excluir Empresa.", utils.getExceptionDescription(wrapper, true, true, Locale.forLanguageTag("pt-BR")));
		assertEquals("No se pudo eliminar Empresa.", utils.getExceptionDescription(wrapper, true, true, Locale.forLanguageTag("es")));
		assertEquals("SQL diagnostic", friendly.getCause().getMessage());
		assertEquals("Spring diagnostic", wrapper.getMessage());
	}

	@Test
	public void fallsBackToNormalDescriptionAndKeepsDiagnosticOverloads() {
		RuntimeException error = new RuntimeException("technical");
		assertEquals("technical", utils.getExceptionDescription(error, true, true, Locale.ROOT));
		assertEquals("technical", utils.getExceptionDescription(error, true, Locale.ROOT));
		assertEquals(utils.getExceptionDescription(error, true, false, Locale.ROOT), utils.getExceptionDescription(error, true, Locale.ROOT));
		assertEquals(utils.getExceptionDescription(error, true, false, Locale.ROOT), utils.getExceptionDescription(error, Locale.ROOT));
		assertEquals("Hibernate diagnostic", utils.getExceptionDescription(new FriendlyException("missing", null), true, true, Locale.ROOT));
		assertEquals("", utils.getExceptionDescription(null, true, true, Locale.ROOT));
		messages.addMessage("error.code.500", Locale.ROOT, "Erro no sistema.");
		assertEquals("technical", utils.getExceptionDescription(error, true, true, Locale.ROOT));
	}

	@Test
	public void stopsOnCyclicCauseChains() {
		RuntimeException first = new RuntimeException("one");
		RuntimeException second = new RuntimeException("two", first);
		first.initCause(second);
		assertEquals("one -> two", utils.getExceptionDescription(first, true, true, Locale.ROOT));
		assertEquals("one -> two", utils.getExceptionDescription(first, Locale.ROOT));
	}

	@Test
	public void concatenatesAllFriendlyContextsAcrossTechnicalWrappers() {
		messages.addMessage("test.friendly", Locale.ROOT, "Mensagem traduzida para {0}");
		Throwable error = new ApplicationException("Contexto inicial", new RuntimeException("SQL wrapper",
				new FriendlyException("test.friendly", new ApplicationException("Contexto final", new RuntimeException("JDBC")))));
		assertEquals("Contexto inicial -> Mensagem traduzida para Empresa -> Contexto final",
				utils.getExceptionDescription(error, true, true, Locale.ROOT));
		assertEquals("Contexto inicial", utils.getExceptionDescription(error, false, true, Locale.ROOT));
		assertEquals("SQL", utils.getExceptionDescription(new RuntimeException("SQL", error), false, true, Locale.ROOT));
	}

	@Test
	public void knownClassTranslationIncludesItsFullMessage() {
		RuntimeException error = new IllegalArgumentException("conteúdo completo");
		assertEquals("conteúdo completo", utils.getExceptionDescription(error, true, true, Locale.ROOT));
		messages.addMessage(IllegalArgumentException.class.getName(), Locale.ROOT, "Erro conhecido");
		assertEquals("Erro conhecido: conteúdo completo", utils.getExceptionDescription(error, true, true, Locale.ROOT));
	}

	@Test
	public void applicationAndBusinessExceptionsAreAlwaysEligible() {
		messages.addMessage("test.business", Locale.ROOT, "Regra de negócio");
		assertEquals("Mensagem técnica informada -> Regra de negócio", utils.getExceptionDescription(
				new ApplicationException("Mensagem técnica informada", new BusinessException("test.business")), true, true, Locale.ROOT));
	}

	private static class FriendlyException extends RuntimeException implements MessageSourceResolvable {
		private static final long serialVersionUID = 1L;
		private final String code;

		FriendlyException(String code, Throwable cause) {
			super("Hibernate diagnostic", cause);
			this.code = code;
		}

		public String[] getCodes() { return new String[] { code }; }
		public Object[] getArguments() { return new Object[] { "Empresa" }; }
		public String getDefaultMessage() { return null; }
	}

}
