package org.nextframework.controller.json;

import java.io.IOException;
import java.util.Locale;

import org.nextframework.context.NotInNextContextException;
import org.nextframework.core.standard.Next;
import org.nextframework.util.Util;
import org.springframework.context.i18n.LocaleContextHolder;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;

class ThrowableSerializer extends JsonSerializer<Throwable> {

	@Override
	public void serialize(Throwable value, JsonGenerator jgen, SerializerProvider provider) throws IOException, JsonProcessingException {
		if (value == null) {
			jgen.writeNull();
		} else {
			//jgen.writeString("error");
			//jgen.writeObjectFieldStart("error"); // "error" : {
			//jgen.writeFieldName("error"); // "error" :
			//jgen.writeStartArray(); // [
			//jgen.writeEndArray(); // ]
			jgen.writeStartObject(); // {
			jgen.writeStringField("error", getFullExceptionMessages(value)); // "error" : "Nonononon nononon"
			jgen.writeEndObject(); // }
		}
	}

	private String getFullExceptionMessages(Throwable t) {
		Locale locale = LocaleContextHolder.getLocale();
		try {
			locale = Next.getRequestContext().getLocale();
		} catch (NotInNextContextException e) {
			// Serialization can also be used outside a Next request.
		}
		return Util.exceptions.getExceptionDescription(t, true, true, locale);
	}

}
