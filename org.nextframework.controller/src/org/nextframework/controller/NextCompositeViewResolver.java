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
package org.nextframework.controller;

import java.util.Locale;

import org.apache.commons.logging.Log;
import org.springframework.web.servlet.View;
import org.springframework.web.servlet.view.AbstractUrlBasedView;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

public class NextCompositeViewResolver extends InternalResourceViewResolver {

	public static final String WEB_RESOURCE_URL_PREFIX = "web-resource:";
	private static final String CLASSPATH_WEB_RESOURCE_PREFIX = "/WEB-INF/";

	private static final Log log = org.apache.commons.logging.LogFactory.getLog(NextCompositeViewResolver.class);

	private String[] baseViews;
	private String parameterName;

	private Boolean useBase;
	private String baseView;

	@Override
	protected View loadView(String viewName, Locale locale) throws Exception {

		boolean direct = false;
		if (viewName.startsWith("direct:")) {
			direct = true;
			viewName = viewName.substring("direct:".length());
		}

		String classpathView = null;
		String webResourceView = null;

		if (viewName.startsWith(WEB_RESOURCE_URL_PREFIX)) {
			webResourceView = viewName.substring(WEB_RESOURCE_URL_PREFIX.length());
			if (getServletContext().getResource(webResourceView) == null) {
				throw new RuntimeException("view not found " + webResourceView);
			}
		}

		if (viewName.startsWith("classpath:")) {
			viewName = viewName.substring("classpath:".length());
			String relativePath = viewName.replace('.', '/') + ".jsp";
			String packagedView = CLASSPATH_WEB_RESOURCE_PREFIX + relativePath;
			if (getServletContext().getResource(packagedView) != null) {
				classpathView = packagedView;
			} else {
				throw new RuntimeException("view not found " + viewName);
			}
		}

		AbstractUrlBasedView view = (AbstractUrlBasedView) super.loadView(viewName, locale);

		if (direct) {
			return view;
		}

		if (classpathView != null) {
			view.setUrl(classpathView);
		}
		if (webResourceView != null) {
			view.setUrl(webResourceView);
		}

		if (useBase == null) {
			if (baseViews == null || baseViews.length == 0) {
				throw new RuntimeException(NextCompositeViewResolver.class.getName() + ": property baseViews não pode ser null");
			}
			for (String base : baseViews) {
				if (getServletContext().getResource(base) == null) {
					useBase = false;
				} else {
					useBase = true;
					baseView = base;
					break;
				}
			}
		}

		if (!useBase) {
			return view;
		}

		if (parameterName == null) {
			throw new RuntimeException(NextCompositeViewResolver.class.getName() + ": property parameterName não pode ser null");
		}

		//url q seria usada
		String previousURL = view.getUrl();
		view.addStaticAttribute(parameterName, previousURL);
		if (getServletContext().getResource(previousURL) == null) {
			log.warn("Página não existente: " + previousURL);
		}

		view.setUrl(baseView);

		return view;
	}

	public void setBaseViews(String... baseViews) {
		this.baseViews = baseViews;
	}

	public void setParameterName(String parameterName) {
		this.parameterName = parameterName;
	}

}
