package com.sgh.mailfetcher.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * Root configuration, bound from mailfetcher. Jobs are only read at startup: changing them needs a
 * restart, after which the Quartz job store is synchronized with this list.
 */
@Getter
@Setter
@ToString
@Validated
@ConfigurationProperties(prefix = MailFetcherProperties.PREFIX)
public class MailFetcherProperties {

	public static final String PREFIX = "mailfetcher";

	@NotBlank
	private String workspace = "./workspace";

	@NotBlank
	private String defaultZone = "Asia/Ho_Chi_Minh";

	@Valid
	@NotNull
	private ManagementSettings management = new ManagementSettings();

	@Valid
	@NotNull
	private List<JobDefinition> jobs = new ArrayList<>();

	public Optional<JobDefinition> findJob(final String name) {
		return jobs.stream().filter(job -> job.getName().equals(name)).findFirst();
	}

	public int indexOf(final JobDefinition job) {
		return jobs.indexOf(job);
	}

	@Getter
	@Setter
	public static class ManagementSettings {
		/** key expected in the {@code X-API-Key} header of /api/** calls; blank disables the API */
		private String apiKey;

		@Override
		public String toString() {
			return "ManagementSettings(apiKey=" + (apiKey == null || apiKey.isBlank() ? "<none>" : "****") + ")";
		}
	}
}
