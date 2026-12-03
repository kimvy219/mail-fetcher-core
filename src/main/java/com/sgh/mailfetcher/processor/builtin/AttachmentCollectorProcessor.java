package com.sgh.mailfetcher.processor.builtin;

import java.io.IOException;

import org.springframework.stereotype.Component;

import com.sgh.mailfetcher.processor.AbstractMailProcessor;
import com.sgh.mailfetcher.processor.MailContext;
import com.sgh.mailfetcher.processor.ProcessingResult;

import lombok.RequiredArgsConstructor;

/**
 * {@code attachment-collector}: generic processor. After the rule chain, every attachment with a configured
 * handler is collected by {@link AttachmentCollector} (data folder, optional EML, signal file).
 */
@Component
@RequiredArgsConstructor
public class AttachmentCollectorProcessor extends AbstractMailProcessor<AttachmentCollectorSettings> {

	public static final String TYPE = "attachment-collector";

	private final AttachmentCollector collector;

	@Override
	public String type() {
		return TYPE;
	}

	@Override
	public Class<AttachmentCollectorSettings> settingsType() {
		return AttachmentCollectorSettings.class;
	}

	@Override
	protected ProcessingResult doProcess(final MailContext context, final AttachmentCollectorSettings settings)
			throws IOException {
		return collector.collect(context, settings);
	}
}
