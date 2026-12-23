package org.nextframework.controller.crud;

/**
 * Supplies the secret used to sign sorting links rendered by CRUD list views.
 * Register one implementation with Next's service system. The same key must be
 * available to every server that renders or handles the same list links.
 */
public interface OrderBySigningKeyProvider {

	/** Returns at least 32 unpredictable bytes. */
	byte[] getSigningKey();

}
