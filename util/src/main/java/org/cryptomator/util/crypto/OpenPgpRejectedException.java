/*
 * Copyright (C) 2026 Quoinlatch contributors.
 * GPLv3. See LICENSE.txt. This exception carries no key material.
 */
package org.cryptomator.util.crypto;

public class OpenPgpRejectedException extends Exception {

	public OpenPgpRejectedException() {
		super("OpenPGP key was rejected");
	}
}
