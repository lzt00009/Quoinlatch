/*
 * Copyright (C) 2026 Quoinlatch contributors.
 * GPLv3. See LICENSE.txt.
 *
 * Detects a local Baidu Netdisk sync folder. This is not a Baidu API client.
 */
package org.cryptomator.common.locationpresets;

import org.cryptomator.integrations.common.CheckAvailability;
import org.cryptomator.integrations.common.OperatingSystem;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.cryptomator.integrations.common.OperatingSystem.Value.WINDOWS;

@OperatingSystem(WINDOWS)
@CheckAvailability
public final class BaiduNetdiskWindowsLocationPresetsProvider implements LocationPresetsProvider {

	private static final List<Path> LOCATIONS = List.of( //
			LocationPresetsProvider.resolveLocation("~/BaiduNetdiskDownload"), //
			LocationPresetsProvider.resolveLocation("~/BaiduNetdisk"), //
			LocationPresetsProvider.resolveLocation("~/Documents/BaiduNetdisk") //
	);

	@CheckAvailability
	public static boolean isPresent() {
		return LOCATIONS.stream().anyMatch(Files::isDirectory);
	}

	@Override
	public Stream<LocationPreset> getLocations() {
		return LOCATIONS.stream().filter(Files::isDirectory).findFirst().map(location -> new LocationPreset("Baidu Netdisk", location)).stream();
	}
}
