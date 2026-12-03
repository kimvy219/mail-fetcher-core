package com.sgh.mailfetcher.management;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.sgh.mailfetcher.config.MailFetcherProperties;

@Configuration(proxyBeanMethods = false)
public class ManagementApiConfig {

	@Bean
	FilterRegistrationBean<ApiKeyFilter> apiKeyFilter(final MailFetcherProperties properties) {
		final FilterRegistrationBean<ApiKeyFilter> registration = new FilterRegistrationBean<>(new ApiKeyFilter(properties));
		registration.addUrlPatterns("/api/*");
		registration.setName("apiKeyFilter");
		return registration;
	}
}
