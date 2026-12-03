package com.sgh.mailfetcher.processor;

public interface MailProcessor<S> {

	String type();

	Class<S> settingsType();

	ProcessingResult process(MailContext context, S settings) throws Exception;
}
