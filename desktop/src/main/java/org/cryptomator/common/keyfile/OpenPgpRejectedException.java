/*
 * Copyright (C) 2026 Quoinlatch contributors.
 * GPLv3. See LICENSE.txt. This exception carries no key material.
 */
package org.cryptomator.common.keyfile;

public class OpenPgpRejectedException extends Exception {

	public OpenPgpRejectedException() {
		super("OpenPGP key was rejected");
	}
}
