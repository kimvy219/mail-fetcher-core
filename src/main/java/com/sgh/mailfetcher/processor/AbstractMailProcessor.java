package com.sgh.mailfetcher.processor;

import java.util.Optional;

import com.sgh.mailfetcher.processor.rule.RuleViolation;

import lombok.extern.slf4j.Slf4j;

/**
 * Template Method for processors: the job's rule chain runs first and rejects the mail on the first violation,
 * then {@link #doProcess(MailContext, Object)} does the actual work.
 */
@Slf4j
public abstract class AbstractMailProcessor<S> implements MailProcessor<S> {

	@Override
	public final ProcessingResult process(final MailContext context, final S settings) throws Exception {
		final Optional<RuleViolation> violation = context.getRules().check(context.getMail());
		if (violation.isPresent()) {
			final RuleViolation rejected = violation.get();
			log.info("[{}] mail {} rejected by rule {}: {}", context.getJobName(), context.getMail().describe(),
					rejected.getRuleType(), rejected.getMessage());
			return ProcessingResult.rejected(rejected.getCode(), rejected.getMessage());
		}
		return doProcess(context, settings);
	}

	/** called only for mails that passed all rules */
	protected abstract ProcessingResult doProcess(MailContext context, S settings) throws Exception;
}
