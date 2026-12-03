package com.sgh.mailfetcher.notification;

import java.net.URI;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import lombok.extern.slf4j.Slf4j;

/** Sends notifications to generic-email-sender ({@code POST /api/email/send}). */
@Slf4j
@Component
public class EmailRestNotifier implements Notifier {

	private final RestClient restClient;

	/** timeouts come from {@code spring.http.client.connect-timeout / read-timeout} (application.yml) */
	public EmailRestNotifier(final RestClient.Builder builder) {
		this.restClient = builder.build();
	}

	@Override
	public void send(final NotificationMessage message) {
		try {
			restClient.post()
					.uri(URI.create(message.getEndpoint()))
					.contentType(MediaType.APPLICATION_JSON)
					.body(message.getRequest())
					.retrieve()
					.toBodilessEntity();
			log.info("{} sent to {} (profile '{}')", message.getKind(), message.getRequest().getRecipients(),
					message.getRequest().getProfile());
		} catch (RestClientException | IllegalArgumentException e) {
			throw new NotificationException(String.format("cannot send %s to %s: %s", message.getKind(),
					message.getEndpoint(), e.getMessage()), e);
		}
	}
}
