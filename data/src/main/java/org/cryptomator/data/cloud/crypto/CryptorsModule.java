package org.cryptomator.data.cloud.crypto;

import android.content.Context;

import org.cryptomator.util.crypto.KeyFileUnlockStore;

import java.io.File;

import javax.inject.Singleton;

import dagger.Module;
import dagger.Provides;

@Module
public class CryptorsModule {

	private final Cryptors cryptors;

	public CryptorsModule(Cryptors cryptors) {
		this.cryptors = cryptors;
	}

	@Singleton
	@Provides
	public Cryptors provideCryptors() {
		return cryptors;
	}

	@Singleton
	@Provides
	public KeyFileUnlockStore provideKeyFileUnlockStore(Context context) {
		return new KeyFileUnlockStore(new File(context.getFilesDir(), "keyfile-unlock"));
	}

}
