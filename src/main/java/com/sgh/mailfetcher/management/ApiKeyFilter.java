package com.sgh.mailfetcher.management;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import com.sgh.mailfetcher.config.MailFetcherProperties;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Requires header {@code X-API-Key} equal to {@code mailfetcher.management.api-key} on /api/**. Without a
 * configured key the API is closed.
 */
public class ApiKeyFilter extends OncePerRequestFilter {

	public static final String HEADER = "X-API-Key";

	private final byte[] expectedKey;

	public ApiKeyFilter(final MailFetcherProperties properties) {
		final String key = properties.getManagement().getApiKey();
		this.expectedKey = key == null || key.isBlank() ? null : key.getBytes(StandardCharsets.UTF_8);
	}

	@Override
	protected void doFilterInternal(final HttpServletRequest request, final HttpServletResponse response,
			final FilterChain chain) throws ServletException, IOException {
		if (expectedKey == null) {
			reject(response, HttpStatus.SERVICE_UNAVAILABLE, "management API is disabled: no api key configured");
			return;
		}
		final String provided = request.getHeader(HEADER);
		if (provided == null || !MessageDigest.isEqual(expectedKey, provided.getBytes(StandardCharsets.UTF_8))) {
			reject(response, HttpStatus.UNAUTHORIZED, "missing or wrong " + HEADER + " header");
			return;
		}
		chain.doFilter(request, response);
	}

	private static void reject(final HttpServletResponse response, final HttpStatus status, final String detail)
			throws IOException {
		response.setStatus(status.value());
		response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		response.getWriter().write("{\"status\":" + status.value() + ",\"detail\":\"" + detail + "\"}");
	}
}
