package org.nextframework.test.controller;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.nextframework.controller.ServletRequestDataBinderNext;
import org.nextframework.controller.TempFileUtils;
import org.nextframework.controller.TempFileTokenSupport;
import org.nextframework.core.standard.DefaultApplicationContext;
import org.nextframework.core.standard.Next;
import org.nextframework.exception.NextException;
import org.nextframework.types.File;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockServletContext;

public class TempFileTokenSessionOwnershipTest {

	private MockServletContext servletContext;
	private MockHttpSession ownerSession;
	private final List<String> tokens = new ArrayList<>();

	@Before
	public void setUp() {
		DefaultApplicationContext.setApplicationName("temp-file-token-session-test");
		Next.setApplicationContext(new DefaultApplicationContext());
		servletContext = new MockServletContext();
		ownerSession = new MockHttpSession(servletContext);
	}

	@After
	public void tearDown() {
		for (String token : tokens) {
			TempFileTokenSupport.delete(token);
		}
		Next.remove();
	}

	@Test
	public void ownerSessionCanLoadToken() throws Exception {
		MockHttpServletRequest ownerRequest = request(ownerSession);
		String token = persist(ownerRequest, "invoice.pdf");

		assertEquals("invoice.pdf", TempFileTokenSupport.load(token, ownerRequest).getName());
	}

	@Test
	public void anotherSessionCannotLoadToken() throws Exception {
		MockHttpServletRequest ownerRequest = request(ownerSession);
		String token = persist(ownerRequest, "invoice.pdf");

		expectRejected(new Operation() {

			@Override
			public void run() {
				TempFileTokenSupport.load(token, request(new MockHttpSession(servletContext)));
			}

		});
	}

	@Test
	public void expiredTokenCannotBeLoaded() throws Exception {
		MockHttpServletRequest ownerRequest = request(ownerSession);
		String token = UUID.randomUUID().toString() + "_" + (System.currentTimeMillis() - 25L * 60L * 60L * 1000L);
		TempFileTokenSupport.persist(file("invoice.pdf"), token, ownerRequest);
		tokens.add(token);

		expectRejected(new Operation() {

			@Override
			public void run() {
				TempFileTokenSupport.load(token, ownerRequest);
			}

		});
	}

	@Test
	public void cleanupDeletesExpiredFileAndPreservesRecentFile() throws Exception {
		MockHttpServletRequest ownerRequest = request(ownerSession);
		long now = System.currentTimeMillis();
		String expiredToken = UUID.randomUUID().toString() + "_" + (now - 25L * 60L * 60L * 1000L);
		String recentToken = UUID.randomUUID().toString() + "_" + (now - 23L * 60L * 60L * 1000L);
		TempFileTokenSupport.persist(file("expired.pdf"), expiredToken, ownerRequest);
		TempFileTokenSupport.persist(file("recent.pdf"), recentToken, ownerRequest);
		tokens.add(expiredToken);
		tokens.add(recentToken);

		java.io.File expiredFile = temporaryFile(expiredToken);
		java.io.File recentFile = temporaryFile(recentToken);
		assertTrue(expiredFile.exists());
		assertTrue(recentFile.exists());

		new TempFileTokenSupport().deleteExpired(24L * 60L * 60L * 1000L);

		assertFalse(expiredFile.exists());
		assertTrue(recentFile.exists());
	}

	@Test
	public void binderAcceptsOwnerTokenAndRejectsAnotherSession() throws Exception {
		MockHttpServletRequest ownerRequest = request(ownerSession);
		String token = persist(ownerRequest, "invoice.pdf");

		UploadCommand ownerCommand = new UploadCommand();
		ownerRequest.setParameter("invoice_tempFileToken", token);
		new ServletRequestDataBinderNext(ownerCommand, "command").bind(ownerRequest);
		assertEquals("invoice.pdf", ownerCommand.getInvoice().getName());

		MockHttpServletRequest otherRequest = request(new MockHttpSession(servletContext));
		otherRequest.setParameter("invoice_tempFileToken", token);
		expectRejected(new Operation() {

			@Override
			public void run() {
				new ServletRequestDataBinderNext(new UploadCommand(), "command").bind(otherRequest);
			}

		});
	}

	private String persist(MockHttpServletRequest request, String fileName) throws Exception {
		String token = TempFileTokenSupport.persist(file(fileName), request);
		tokens.add(token);
		return token;
	}

	private MockHttpServletRequest request(MockHttpSession session) {
		MockHttpServletRequest request = new MockHttpServletRequest(servletContext);
		request.setSession(session);
		return request;
	}

	private java.io.File temporaryFile(String token) {
		return TempFileUtils.getApplicationTempFile("tempFiles", token + ".next");
	}

	private TestFile file(String name) {
		TestFile file = new TestFile();
		file.setName(name);
		file.setContenttype("application/pdf");
		file.setContent(new byte[] { 1, 2, 3 });
		file.setSize(3);
		return file;
	}

	private void expectRejected(Operation operation) {
		try {
			operation.run();
			fail("Expected token from another session to be rejected");
		} catch (NextException expected) {
		}
	}

	private interface Operation {

		void run();

	}

	public static class UploadCommand {

		private File invoice;

		public File getInvoice() {
			return invoice;
		}

		public void setInvoice(File invoice) {
			this.invoice = invoice;
		}

	}

	public static class TestFile implements File {

		private static final long serialVersionUID = 1L;

		private Long cdfile;
		private String name;
		private String contenttype;
		private byte[] content;
		private long size;

		@Override
		public Long getCdfile() {
			return cdfile;
		}

		@Override
		public String getName() {
			return name;
		}

		@Override
		public String getContenttype() {
			return contenttype;
		}

		@Override
		public byte[] getContent() {
			return content;
		}

		@Override
		public long getSize() {
			return size;
		}

		@Override
		public void setCdfile(Long cdfile) {
			this.cdfile = cdfile;
		}

		@Override
		public void setName(String name) {
			this.name = name;
		}

		@Override
		public void setContenttype(String contenttype) {
			this.contenttype = contenttype;
		}

		@Override
		public void setContent(byte[] content) {
			this.content = content;
		}

		@Override
		public void setSize(long size) {
			this.size = size;
		}

	}

}
