package org.cryptomator.domain;

import org.jetbrains.annotations.NotNull;

public class BaiduCloud implements Cloud {

	private final Long id;
	private final String userId;
	private final String username;

	private BaiduCloud(Builder builder) {
		this.id = builder.id;
		this.userId = builder.userId;
		this.username = builder.username;
	}

	public static Builder aBaiduCloud() {
		return new Builder();
	}

	public static Builder aCopyOf(BaiduCloud cloud) {
		return new Builder() //
				.withId(cloud.id()) //
				.withUserId(cloud.userId()) //
				.withUsername(cloud.username());
	}

	@Override
	public Long id() {
		return id;
	}

	/**
	 * Baidu account id ({@code uk}). Unlike the display name, it does not change.
	 */
	public String userId() {
		return userId;
	}

	public String username() {
		return username;
	}

	@Override
	public CloudType type() {
		return CloudType.BAIDU;
	}

	@Override
	public boolean configurationMatches(Cloud cloud) {
		return cloud instanceof BaiduCloud && configurationMatches((BaiduCloud) cloud);
	}

	private boolean configurationMatches(BaiduCloud cloud) {
		return userId != null && userId.equals(cloud.userId);
	}

	@Override
	public boolean persistent() {
		return true;
	}

	@Override
	public boolean requiresNetwork() {
		return true;
	}

	@Override
	public boolean isReadOnly() {
		return false;
	}

	@NotNull
	@Override
	public String toString() {
		return "BAIDU";
	}

	@Override
	public boolean equals(Object obj) {
		if (obj == null || getClass() != obj.getClass()) {
			return false;
		}
		if (obj == this) {
			return true;
		}
		return internalEquals((BaiduCloud) obj);
	}

	@Override
	public int hashCode() {
		return id == null ? 0 : id.hashCode();
	}

	private boolean internalEquals(BaiduCloud obj) {
		return id != null && id.equals(obj.id);
	}

	public static class Builder {

		private Long id;
		private String userId;
		private String username;

		private Builder() {
		}

		public Builder withId(Long id) {
			this.id = id;
			return this;
		}

		public Builder withUserId(String userId) {
			this.userId = userId;
			return this;
		}

		public Builder withUsername(String username) {
			this.username = username;
			return this;
		}

		public BaiduCloud build() {
			return new BaiduCloud(this);
		}

	}

}
