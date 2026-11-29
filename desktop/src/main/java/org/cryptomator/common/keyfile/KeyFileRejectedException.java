package org.cryptomator.common.keyfile;

/**
 * The key file did not authenticate the on-device masterkey wrap.
 * The exception carries no key material.
 */
public class KeyFileRejectedException extends Exception {

	public KeyFileRejectedException() {
		super("Key file was rejected");
	}
}
