package org.nextframework.controller.json;

import static org.junit.Assert.*;

import java.io.StringWriter;
import java.util.Locale;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.nextframework.service.ServiceFactory;
import org.nextframework.service.StaticServiceProvider;
import org.nextframework.core.standard.DefaultRequestContext;
import org.nextframework.core.standard.Next;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.context.MessageSource;
import org.springframework.context.support.StaticMessageSource;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonGenerator;

public class TestUserMessageSerialization {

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
	public void jsonUsesRequestLanguageAndOmitsTechnicalCauses() throws Exception {
		messages.addMessage("test.friendly", Locale.forLanguageTag("es"), "No se pudo eliminar Empresa.");
		try {
			LocaleContextHolder.setLocale(Locale.ENGLISH);
			Next.setRequestContext(new DefaultRequestContext(null) {
				@Override
				public Locale getLocale() { return Locale.forLanguageTag("es"); }
			});
			assertEquals("{\"error\":\"No se pudo eliminar Empresa.\"}", serialize(new RuntimeException("Spring SQL detail", new FriendlyException())));
		} finally {
			LocaleContextHolder.resetLocaleContext();
			Next.remove();
		}
	}

	@Test
	public void technicalExceptionsFallBackToNormalDescription() throws Exception {
		assertEquals("{\"error\":\"outer -> inner\"}", serialize(new RuntimeException("outer", new RuntimeException("inner"))));
	}

	@Test
	public void ordinaryExceptionsUseLocalizedTypeNamesFromSharedDescription() throws Exception {
		messages.addMessage(RuntimeException.class.getName(), Locale.ROOT, "Erro");
		try {
			LocaleContextHolder.setLocale(Locale.ROOT);
			assertEquals("{\"error\":\"Erro: outer -> Erro: inner\"}", serialize(new RuntimeException("outer", new RuntimeException("inner"))));
		} finally {
			LocaleContextHolder.resetLocaleContext();
		}
	}

	private String serialize(Throwable error) throws Exception {
		StringWriter out = new StringWriter();
		try (JsonGenerator generator = new JsonFactory().createGenerator(out)) {
			new ThrowableSerializer().serialize(error, generator, null);
		}
		return out.toString();
	}

	private static class FriendlyException extends RuntimeException implements MessageSourceResolvable {
		private static final long serialVersionUID = 1L;
		FriendlyException() { super("Hibernate SQL detail", new RuntimeException("JDBC SQL detail")); }
		public String[] getCodes() { return new String[] { "test.friendly" }; }
		public Object[] getArguments() { return null; }
		public String getDefaultMessage() { return null; }
	}

}
