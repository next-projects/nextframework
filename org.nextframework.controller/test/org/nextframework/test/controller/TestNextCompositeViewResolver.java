package org.nextframework.test.controller;

import static org.junit.Assert.assertEquals;

import java.lang.reflect.Proxy;
import java.net.URL;
import java.util.Collections;
import java.util.Enumeration;

import org.junit.Test;
import org.nextframework.controller.NextCompositeViewResolver;
import org.springframework.web.context.support.StaticWebApplicationContext;
import org.springframework.web.servlet.view.AbstractUrlBasedView;

import jakarta.servlet.ServletContext;

public class TestNextCompositeViewResolver {

	@Test
	public void webResourceViewKeepsTheBasePageComposition() throws Exception {
		String packagedPage = "/WEB-INF/nextframework/authorization/login.jsp";
		String basePage = "/WEB-INF/jsp/base.jsp";
		ServletContext servletContext = (ServletContext) Proxy.newProxyInstance(
				ServletContext.class.getClassLoader(),
				new Class<?>[] { ServletContext.class },
				(proxy, method, args) -> {
					if (method.getName().equals("getResource")
							&& (basePage.equals(args[0]) || packagedPage.equals(args[0]))) {
						return new URL("jar:file:/application/WEB-INF/lib/dashboard.jar!/META-INF/resources" + args[0]);
					}
					if (method.getReturnType() == boolean.class) {
						return false;
					}
					if (method.getReturnType() == int.class) {
						return 0;
					}
					if (Enumeration.class.isAssignableFrom(method.getReturnType())) {
						return Collections.emptyEnumeration();
					}
					return null;
				});

		TestableViewResolver resolver = new TestableViewResolver();
		StaticWebApplicationContext applicationContext = new StaticWebApplicationContext();
		applicationContext.setServletContext(servletContext);
		applicationContext.refresh();
		resolver.setServletContext(servletContext);
		resolver.setApplicationContext(applicationContext);
		resolver.setPrefix("/WEB-INF/jsp/app/");
		resolver.setSuffix(".jsp");
		resolver.setBaseViews(basePage);
		resolver.setParameterName("bodyPage");

		AbstractUrlBasedView view = resolver.load(NextCompositeViewResolver.WEB_RESOURCE_URL_PREFIX + packagedPage);

		assertEquals(basePage, view.getUrl());
		assertEquals(packagedPage, view.getStaticAttributes().get("bodyPage"));
	}

	@Test
	public void classpathViewUsesPackagedJspWithoutRealPath() throws Exception {
		assertClasspathView("jar:file:/application/WEB-INF/lib/report.jar!/META-INF/resources");
	}

	@Test
	public void classpathViewSupportsApplicationOverride() throws Exception {
		assertClasspathView("file:/application");
	}

	private void assertClasspathView(String resourceUrlPrefix) throws Exception {
		String page = "/WEB-INF/org/nextframework/report/generator/mvc/design1.jsp";
		ServletContext servletContext = (ServletContext) Proxy.newProxyInstance(
				ServletContext.class.getClassLoader(),
				new Class<?>[] { ServletContext.class },
				(proxy, method, args) -> {
					if (method.getName().equals("getRealPath")) {
						throw new AssertionError("JSP resolution must not require a real path");
					}
					if (method.getName().equals("getResource") && String.valueOf(args[0]).contains("design1")) {
						assertEquals(page, args[0]);
					}
					if (method.getName().equals("getResource") && page.equals(args[0])) {
						return new URL(resourceUrlPrefix + args[0]);
					}
					if (method.getReturnType() == boolean.class) {
						return false;
					}
					if (method.getReturnType() == int.class) {
						return 0;
					}
					if (Enumeration.class.isAssignableFrom(method.getReturnType())) {
						return Collections.emptyEnumeration();
					}
					return null;
				});
		TestableViewResolver resolver = new TestableViewResolver();
		StaticWebApplicationContext applicationContext = new StaticWebApplicationContext();
		applicationContext.setServletContext(servletContext);
		applicationContext.refresh();
		resolver.setServletContext(servletContext);
		resolver.setApplicationContext(applicationContext);
		resolver.setPrefix("/WEB-INF/jsp/app/");
		resolver.setSuffix(".jsp");
		resolver.setBaseViews("/WEB-INF/jsp/base.jsp");
		resolver.setParameterName("bodyPage");

		AbstractUrlBasedView view = resolver.load("classpath:org.nextframework.report.generator.mvc.design1");
		assertEquals(page, view.getUrl());
	}

	private static class TestableViewResolver extends NextCompositeViewResolver {

		AbstractUrlBasedView load(String viewName) throws Exception {
			return (AbstractUrlBasedView) loadView(viewName, null);
		}
	}
}
