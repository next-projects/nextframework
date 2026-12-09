package org.nextframework.view;

import static org.junit.Assert.*;

import java.util.Locale;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.nextframework.service.ServiceFactory;
import org.nextframework.service.StaticServiceProvider;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.context.MessageSource;
import org.springframework.context.support.StaticMessageSource;

public class TestUserMessageRendering {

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

	@Test
	public void markedMessageIsEscapedAndTechnicalCausesAreNotRendered() {
		messages.addMessage("test.friendly", Locale.ROOT, "Não foi possível excluir <Empresa>.");
		Throwable error = new RuntimeException("Spring SQL detail", new FriendlyException());
		assertEquals("N&atilde;o foi poss&iacute;vel excluir &lt;Empresa&gt;.", new MessagesTag().convertToMessage(error, Locale.ROOT));
		assertEquals("Spring SQL detail", error.getMessage());
		assertEquals("Hibernate SQL detail", error.getCause().getMessage());
	}

	@Test
	public void technicalExceptionsFallBackToNormalDescription() {
		String html = new MessagesTag().convertToMessage(new RuntimeException("outer", new RuntimeException("inner")), Locale.ROOT);
		assertEquals("outer -&gt; inner", html);
	}

	private static class FriendlyException extends RuntimeException implements MessageSourceResolvable {
		private static final long serialVersionUID = 1L;
		FriendlyException() { super("Hibernate SQL detail", new RuntimeException("JDBC SQL detail")); }
		public String[] getCodes() { return new String[] { "test.friendly" }; }
		public Object[] getArguments() { return null; }
		public String getDefaultMessage() { return null; }
	}

}
