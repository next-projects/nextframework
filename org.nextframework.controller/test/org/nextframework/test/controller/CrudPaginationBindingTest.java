package org.nextframework.test.controller;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Proxy;

import org.junit.Test;
import org.nextframework.controller.crud.AbstractCrudController;
import org.nextframework.controller.crud.ListViewFilter;
import org.nextframework.core.web.WebRequestContext;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.bind.ServletRequestDataBinder;
import org.springframework.web.servlet.ModelAndView;

import jakarta.servlet.ServletRequest;

public class CrudPaginationBindingTest {

	@Test
	public void invalidRequestPageSizesAreReportedAndReset() throws Exception {
		assertInvalidRequestSize("0");
		assertInvalidRequestSize("-1");
		assertInvalidRequestSize("1001");
	}

	@Test
	public void validRequestPageSizeIsPreserved() throws Exception {
		ListViewFilter filter = new ListViewFilter();
		ServletRequestDataBinder binder = bind("100", filter);
		assertFalse(binder.getBindingResult().hasErrors());
		assertEquals(100, filter.getPageSize());
	}

	@Test
	public void programmaticPageSizeIsNotRestrictedWithoutRequestParameter() throws Exception {
		ListViewFilter filter = new ListViewFilter();
		filter.setPageSize(Integer.MAX_VALUE);
		ServletRequestDataBinder binder = bind(null, filter);
		assertFalse(binder.getBindingResult().hasErrors());
		assertEquals(Integer.MAX_VALUE, filter.getPageSize());
	}

	private void assertInvalidRequestSize(String value) throws Exception {
		ListViewFilter filter = new ListViewFilter();
		ServletRequestDataBinder binder = bind(value, filter);
		assertTrue("request=" + value + ", size=" + filter.getPageSize() + ", errors=" + binder.getBindingResult(),
				binder.getBindingResult().hasFieldErrors("pageSize"));
		assertEquals(ListViewFilter.DEFAULT_PAGE_SIZE, filter.getPageSize());
	}

	private ServletRequestDataBinder bind(String value, ListViewFilter filter) throws Exception {
		MockHttpServletRequest servletRequest = new MockHttpServletRequest();
		if (value != null) {
			servletRequest.setParameter("pageSize", value);
		}
		WebRequestContext request = (WebRequestContext) Proxy.newProxyInstance(
				WebRequestContext.class.getClassLoader(), new Class<?>[] { WebRequestContext.class },
				(proxy, method, args) -> {
					if (method.getName().equals("getServletRequest")) return servletRequest;
					if (method.getName().equals("getParameter")) return servletRequest.getParameter((String) args[0]);
					throw new UnsupportedOperationException(method.getName());
				});
		return new TestController().bindFilter(request, filter);
	}

	private static class TestController extends AbstractCrudController<ListViewFilter, Object> {

		ServletRequestDataBinder bindFilter(WebRequestContext request, ListViewFilter filter) throws Exception {
			return bind(request, filter, false);
		}

		@Override
		protected ServletRequestDataBinder createBinder(ServletRequest request, Object command, String name) {
			return new ServletRequestDataBinder(command, name);
		}

		@Override
		protected String getCommandName(Object command) {
			return "filter";
		}

		@Override public ModelAndView doList(WebRequestContext request, ListViewFilter filter) { return null; }
		@Override public ModelAndView doForm(WebRequestContext request, Object form) { return null; }
		@Override public ModelAndView doCreate(WebRequestContext request, Object form) { return null; }
		@Override public ModelAndView doUpdate(WebRequestContext request, Object form) { return null; }
		@Override public ModelAndView doSave(WebRequestContext request, Object form) { return null; }
		@Override public ModelAndView doDelete(WebRequestContext request, Object form) { return null; }
	}
}
