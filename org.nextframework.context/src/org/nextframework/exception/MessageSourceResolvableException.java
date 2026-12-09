/*
 * Next Framework http://www.nextframework.org
 * Copyright (C) 2009 the original author or authors.
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this library; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA  02110-1301  USA
 * 
 * You may obtain a copy of the license at
 * 
 *     http://www.gnu.org/copyleft/lesser.html
 * 
 */
package org.nextframework.exception;

import org.nextframework.util.Util;
import org.springframework.context.MessageSourceResolvable;

public class MessageSourceResolvableException extends ApplicationException implements MessageSourceResolvable {

	private static final long serialVersionUID = 1L;

	private final MessageSourceResolvable resolvable;
	private final String mensagem;

	public MessageSourceResolvableException() {
		super();
		this.resolvable = null;
		this.mensagem = "";
	}

	public MessageSourceResolvableException(Throwable cause) {
		super(cause);
		this.resolvable = null;
		this.mensagem = super.getMessage();
	}

	public MessageSourceResolvableException(Throwable cause, String code) {
		this(cause, Util.objects.newMessage(code, null, null));
	}

	public MessageSourceResolvableException(Throwable cause, String code, Object[] arguments) {
		this(cause, Util.objects.newMessage(code, arguments, null));
	}

	public MessageSourceResolvableException(Throwable cause, String code, Object[] arguments, String defaultMessage) {
		this(cause, Util.objects.newMessage(code, arguments, defaultMessage));
	}

	public MessageSourceResolvableException(Throwable cause, MessageSourceResolvable msr) {
		super(cause);
		this.resolvable = msr;
		this.mensagem = msr.toString();
	}

	public MessageSourceResolvableException(String code) {
		this(code, null, null);
	}

	public MessageSourceResolvableException(String code, Object[] arguments) {
		this(code, arguments, null);
	}

	public MessageSourceResolvableException(String code, Object[] arguments, String defaultMessage) {
		this(Util.objects.newMessage(code, arguments, defaultMessage));
	}

	public MessageSourceResolvableException(MessageSourceResolvable msr) {
		super();
		this.resolvable = msr;
		this.mensagem = msr.toString();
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
