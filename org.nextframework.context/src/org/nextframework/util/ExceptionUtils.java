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
package org.nextframework.util;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Set;

import org.nextframework.core.standard.Next;
import org.nextframework.exception.ApplicationException;
import org.nextframework.service.ServiceException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.context.NoSuchMessageException;

public class ExceptionUtils {

	public String getExceptionDescription(Throwable exception, Locale locale) {
		return getExceptionDescription(exception, true, false, locale);
	}

	public String getExceptionDescription(Throwable exception, boolean includeCauses, Locale locale) {
		return getExceptionDescription(exception, includeCauses, false, locale);
	}

	/**
	 * First tries resolvable/application exceptions and exceptions
	 * with a known class translation, skipping other causes without stopping traversal.
	 * If the friendly description is empty, falls back to the normal description.
	 */
	public String getExceptionDescription(Throwable exception, boolean includeCauses, boolean tryFriendlyMessage, Locale locale) {

		String allDesc = "";

		Set<Throwable> allCauses = Collections.newSetFromMap(new IdentityHashMap<Throwable, Boolean>());
		Throwable cause = exception;
		while (cause != null && !allCauses.contains(cause)) {

			String exTipoDesc = null;
			Class<?> clazz = cause.getClass();

			do {
				try {
					exTipoDesc = Next.getMessageSource().getMessage(clazz.getName(), null, locale);
				} catch (NoSuchMessageException e) {
					//Não encontrado...
				} catch (ServiceException e) {
					//Serviço não encontrado...
				}
				clazz = clazz.getSuperclass();
			} while (exTipoDesc == null && clazz != Object.class);

			boolean friendly = exTipoDesc != null || cause instanceof ApplicationException || cause instanceof MessageSourceResolvable;
			if (tryFriendlyMessage && !friendly) {
				if (!includeCauses) {
					break;
				}
				allCauses.add(cause);
				cause = cause.getCause();
				continue;
			}

			if (exTipoDesc == null && !(cause instanceof RuntimeException) && !(cause instanceof ApplicationException) && !(cause instanceof MessageSourceResolvable)) {
				exTipoDesc = cause.getClass().getSimpleName();
			}
			exTipoDesc = Util.strings.isNotEmpty(exTipoDesc) ? exTipoDesc : null;

			String exMsg = null;

			if (cause instanceof MessageSourceResolvable) {
				try {
					exMsg = Next.getMessageSource().getMessage((MessageSourceResolvable) cause, locale);
				} catch (NoSuchMessageException e) {
					//Não encontrado...
				} catch (ServiceException e) {
					//Serviço não encontrado...
				}
			}

			if (exMsg == null) {
				exMsg = cause.getMessage();
				if (exMsg == null) {
					exMsg = cause.toString();
				}
				if (exMsg != null) {
					int nestedIndex = exMsg.indexOf("; nested exception is");
					if (nestedIndex > -1) {
						exMsg = exMsg.substring(0, nestedIndex);
					}
				}
			}

			if (Util.strings.isNotEmpty(exTipoDesc) || Util.strings.isNotEmpty(exMsg)) {
				allDesc += (allDesc.length() == 0 ? "" : " -> ") +
						(exTipoDesc != null ? exTipoDesc : "") +
						(exTipoDesc != null && exMsg != null ? ": " : "") +
						(exMsg != null ? exMsg : "");
			}

			if (!includeCauses) {
				break;
			}

			allCauses.add(cause);
			cause = cause.getCause();
		}

		if (tryFriendlyMessage && allDesc.isEmpty()) {
			return getExceptionDescription(exception, includeCauses, false, locale);
		}

		return allDesc;
	}

}
