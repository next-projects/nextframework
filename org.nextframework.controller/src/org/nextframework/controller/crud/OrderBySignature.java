package org.nextframework.controller.crud;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.nextframework.service.ServiceFactory;
import org.nextframework.web.WebUtils;

import jakarta.servlet.http.HttpServletRequest;

/** Signs a sort expression for one controller path without storing server-side state. */
public final class OrderBySignature {

	public static final String ORDERBY_PARAMETER = "orderBy";
	public static final String SIGNATURE_PARAMETER = "orderBySignature";
	private static final String ALGORITHM = "HmacSHA256";

	private OrderBySignature() {
	}

	public static String createLink(HttpServletRequest request, String controllerPath, String orderBy) {
		String signature = sign(controllerPath, orderBy);
		String link = request.getContextPath() + controllerPath
				+ "?" + ORDERBY_PARAMETER + "=" + URLEncoder.encode(orderBy, StandardCharsets.UTF_8)
				+ "&" + SIGNATURE_PARAMETER + "=" + signature;
		return WebUtils.rewriteUrl(link);
	}

	public static String sign(String controllerPath, String orderBy) {
		return sign(controllerPath, orderBy, signingKey());
	}

	private static String sign(String controllerPath, String orderBy, byte[] key) {
		if (controllerPath == null || controllerPath.isBlank() || orderBy == null || orderBy.isBlank()) {
			throw new IllegalArgumentException("A controller path and orderBy are required");
		}
		if (key == null || key.length < 32) {
			throw new IllegalStateException("OrderBySigningKeyProvider must supply at least 32 secret bytes");
		}
		try {
			Mac mac = Mac.getInstance(ALGORITHM);
			mac.init(new SecretKeySpec(key, ALGORITHM));
			mac.update(controllerPath.getBytes(StandardCharsets.UTF_8));
			mac.update((byte) 0);
			mac.update(orderBy.getBytes(StandardCharsets.UTF_8));
			return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal());
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("Cannot sign list order", e);
		}
	}

	private static byte[] signingKey() {
		OrderBySigningKeyProvider provider = ServiceFactory.getService(OrderBySigningKeyProvider.class);
		return provider.getSigningKey();
	}

	public static boolean verify(String controllerPath, String orderBy, String signature) {
		if (signature == null || signature.length() != 43 || orderBy == null || orderBy.isBlank()) {
			return false;
		}
		String expected = sign(controllerPath, orderBy);
		return MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII),
				signature.getBytes(StandardCharsets.US_ASCII));
	}

}
