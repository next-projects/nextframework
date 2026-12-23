package org.nextframework.test.controller;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Proxy;
import java.security.SecureRandom;

import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;
import org.nextframework.controller.crud.AbstractCrudController;
import org.nextframework.controller.crud.ListViewFilter;
import org.nextframework.controller.crud.OrderBySignature;
import org.nextframework.controller.crud.OrderBySigningKeyProvider;
import org.nextframework.core.web.WebRequestContext;
import org.nextframework.service.StaticServiceProvider;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BindException;
import org.springframework.web.bind.ServletRequestDataBinder;
import org.springframework.web.servlet.ModelAndView;

public class CrudOrderByValidationTest {

	private static OrderBySigningKeyProvider keyProvider;

	@BeforeClass
	public static void registerKey() {
		byte[] key = new byte[32];
		new SecureRandom().nextBytes(key);
		keyProvider = () -> key;
		StaticServiceProvider.registerService(OrderBySigningKeyProvider.class, keyProvider);
	}

	@AfterClass
	public static void unregisterKey() {
		StaticServiceProvider.unregisterService(keyProvider);
	}

	@Test
	public void signedOrderIsAccepted() {
		String path = "/expedicao/DocumentoTransporte";
		String order = "documentoTransporte.dataEmissao";
		ListViewFilter filter = new ListViewFilter();
		filter.setOrderBy(order);
		BindException errors = validate(filter, path, order, OrderBySignature.sign(path, order));
		assertFalse(errors.hasErrors());
		assertEquals(order, filter.getOrderBy());
	}

	@Test
	public void missingOrAlteredSignatureIsRejected() {
		String path = "/expedicao/DocumentoTransporte";
		String order = "documentoTransporte.dataEmissao";
		assertRejected(path, order, null);
		assertRejected(path, order + " DESC", OrderBySignature.sign(path, order));
		assertRejected(path, order, OrderBySignature.sign("/expedicao/Other", order));
	}

	@Test
	public void unsignedDefaultOrderIsAllowed() {
		ListViewFilter filter = new ListViewFilter();
		BindException errors = validate(filter, "/expedicao/DocumentoTransporte", null, null);
		assertFalse(errors.hasErrors());
		assertEquals("", filter.getOrderBy());
	}

	@Test
	public void duplicateOrderParametersCannotUseASignatureForOneValue() {
		String path = "/expedicao/DocumentoTransporte";
		MockHttpServletRequest servletRequest = new MockHttpServletRequest();
		servletRequest.setParameter("orderBy", "documentoTransporte.dataEmissao", "otherField");
		servletRequest.setParameter(OrderBySignature.SIGNATURE_PARAMETER,
				OrderBySignature.sign(path, "documentoTransporte.dataEmissao"));
		ListViewFilter filter = new ListViewFilter();
		ServletRequestDataBinder binder = new ServletRequestDataBinder(filter, "filter");
		binder.bind(servletRequest);
		assertFalse(binder.getBindingResult().hasErrors());
		assertEquals("documentoTransporte.dataEmissao,otherField", filter.getOrderBy());
		BindException errors = validateRequest(filter, path, servletRequest);
		assertTrue(errors.hasFieldErrors("orderBy"));
		assertNull(filter.getOrderBy());
	}

	private void assertRejected(String path, String order, String signature) {
		ListViewFilter filter = new ListViewFilter();
		filter.setOrderBy(order);
		BindException errors = validate(filter, path, order, signature);
		assertTrue(errors.hasFieldErrors("orderBy"));
		assertNull(filter.getOrderBy());
	}

	private BindException validate(ListViewFilter filter, String path, String order, String signature) {
		MockHttpServletRequest servletRequest = new MockHttpServletRequest();
		if (order != null) servletRequest.setParameter("orderBy", order);
		if (signature != null) servletRequest.setParameter(OrderBySignature.SIGNATURE_PARAMETER, signature);
		return validateRequest(filter, path, servletRequest);
	}

	private BindException validateRequest(ListViewFilter filter, String path, MockHttpServletRequest servletRequest) {
		WebRequestContext request = (WebRequestContext) Proxy.newProxyInstance(
				WebRequestContext.class.getClassLoader(), new Class<?>[] { WebRequestContext.class },
				(proxy, method, args) -> {
					if (method.getName().equals("getServletRequest")) return servletRequest;
					if (method.getName().equals("getRequestQuery")) return path;
					if (method.getName().equals("getParameter")) return servletRequest.getParameter((String) args[0]);
					throw new UnsupportedOperationException(method.getName());
				});
		BindException errors = new BindException(filter, "filter");
		new TestController().validateOrder(request, filter, errors);
		return errors;
	}

	private static class TestController extends AbstractCrudController<ListViewFilter, Object> {
		void validateOrder(WebRequestContext request, ListViewFilter filter, BindException errors) {
			customValidation(request, filter, errors, "list");
		}
		@Override public ModelAndView doList(WebRequestContext request, ListViewFilter filter) { return null; }
		@Override public ModelAndView doForm(WebRequestContext request, Object form) { return null; }
		@Override public ModelAndView doCreate(WebRequestContext request, Object form) { return null; }
		@Override public ModelAndView doUpdate(WebRequestContext request, Object form) { return null; }
		@Override public ModelAndView doSave(WebRequestContext request, Object form) { return null; }
		@Override public ModelAndView doDelete(WebRequestContext request, Object form) { return null; }
	}
}
