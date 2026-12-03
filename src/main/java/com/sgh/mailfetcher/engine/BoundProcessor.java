package com.sgh.mailfetcher.engine;

import com.sgh.mailfetcher.processor.MailContext;
import com.sgh.mailfetcher.processor.MailProcessor;
import com.sgh.mailfetcher.processor.ProcessingResult;
import com.sgh.mailfetcher.processor.ProcessorSettingsBinder;

/** A processor together with the settings of one job, keeping the generic types consistent. */
final class BoundProcessor<S> {

	private final MailProcessor<S> processor;
	private final S settings;

	private BoundProcessor(final MailProcessor<S> processor, final S settings) {
		this.processor = processor;
		this.settings = settings;
	}

	static <S> BoundProcessor<S> bind(final MailProcessor<S> processor, final int jobIndex,
			final ProcessorSettingsBinder binder) {
		return new BoundProcessor<>(processor, binder.bind(jobIndex, processor.settingsType()));
	}

	ProcessingResult process(final MailContext context) throws Exception {
		return processor.process(context, settings);
	}

	String type() {
		return processor.type();
	}

	Object settings() {
		return settings;
	}
}
