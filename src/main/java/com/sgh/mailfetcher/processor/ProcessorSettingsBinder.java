package com.sgh.mailfetcher.processor;

import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import com.sgh.mailfetcher.config.MailFetcherProperties;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

/**
 * Binds {@code mailfetcher.jobs[i].processor.settings} to the settings class of the job's processor (relaxed
 * names, e.g. {@code output-dir} to {@code outputDir}) and validates it.
 */
@Component
public class ProcessorSettingsBinder {

	private final Binder binder;
	private final Validator validator;

	public ProcessorSettingsBinder(final Environment environment, final Validator validator) {
		this.binder = Binder.get(environment);
		this.validator = validator;
	}

	/** throws {@link IllegalArgumentException} when the settings are invalid */
	public <S> S bind(final int jobIndex, final Class<S> settingsType) {
		final String name = MailFetcherProperties.PREFIX + ".jobs[" + jobIndex + "].processor.settings";
		final S settings = binder.bindOrCreate(name, Bindable.of(settingsType));
		final Set<ConstraintViolation<S>> violations = validator.validate(settings);
		if (!violations.isEmpty()) {
			throw new IllegalArgumentException("invalid processor.settings: " + violations.stream()
					.map(violation -> violation.getPropertyPath() + " " + violation.getMessage())
					.sorted()
					.collect(Collectors.joining(", ")));
		}
		return settings;
	}
}
