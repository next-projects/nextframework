package org.nextframework.persistence.hibernate;

import java.sql.SQLException;

import org.hibernate.exception.ConstraintViolationException;
import org.nextframework.util.Util;
import org.springframework.context.MessageSourceResolvable;

/** Keeps Hibernate's integrity classification and the original JDBC diagnostic. */
public class UserMessageConstraintViolationException extends ConstraintViolationException implements MessageSourceResolvable {

	private static final long serialVersionUID = 1L;

	private final MessageSourceResolvable resolvable;
	private final String mensagem;

	public UserMessageConstraintViolationException(String message, SQLException cause, String sql, ConstraintKind kind, String constraintName, String code, Object... arguments) {
		super(message, cause, sql, kind, constraintName);
		this.resolvable = Util.objects.newMessage(code, arguments, null);
		this.mensagem = resolvable.toString();
	}

	@Override
	public String getMessage() {
		return this.mensagem;
	}

	public MessageSourceResolvable getResolvable() {
		return resolvable;
	}

	@Override
	public String[] getCodes() {
		return this.resolvable != null ? this.resolvable.getCodes() : null;
	}

	@Override
	public Object[] getArguments() {
		return this.resolvable != null ? this.resolvable.getArguments() : null;
	}

	@Override
	public String getDefaultMessage() {
		return this.resolvable != null ? this.resolvable.getDefaultMessage() : null;
	}

}
