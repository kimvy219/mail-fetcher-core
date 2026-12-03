package com.sgh.mailfetcher.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * Selects the processor of a job and its rule chain / attachment handlers.
 * <p>
 * Processor specific options live under {@code processor.settings} and are bound to the processor's own
 * settings class (see {@code MailProcessor#settingsType()}), so they are not declared here.
 */
@Getter
@Setter
@ToString
public class ProcessorDefinition {

	/** {@code MailProcessor#type()} of the processor bean, e.g. {@code attachment-collector} */
	@NotBlank
	private String type;

	/** rules checked in order before processing; the first violation rejects the mail */
	@Valid
	@NotNull
	private List<RuleDefinition> rules = new ArrayList<>();

	/** attachment extension (lower case, without dot) to {@code AttachmentHandler#type()} */
	@NotNull
	private Map<String, String> handlers = new LinkedHashMap<>();

	@Getter
	@Setter
	@ToString
	public static class RuleDefinition {
		/** {@code MailRuleFactory#type()}, e.g. {@code has-attachment} */
		@NotBlank
		private String type;

		/** code reported when the rule rejects a mail; selects the bounce template */
		@NotBlank
		private String rejectCode;

		/** rule specific parameters, e.g. {@code extension: pdf} */
		@NotNull
		private Map<String, String> params = new LinkedHashMap<>();
	}
}
