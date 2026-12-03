package com.sgh.mailfetcher.processor.rule;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Rule types available to every job. Plugins add their own {@link MailRuleFactory} beans the same way. */
@Configuration(proxyBeanMethods = false)
public class BuiltinRules {

	@Bean
	MailRuleFactory hasAttachmentRuleFactory() {
		return new SimpleMailRuleFactory(HasAttachmentRule.TYPE, HasAttachmentRule::new);
	}

	@Bean
	MailRuleFactory requiredExtensionRuleFactory() {
		return new SimpleMailRuleFactory(RequiredExtensionRule.TYPE, RequiredExtensionRule::new);
	}

	@Bean
	MailRuleFactory allowedExtensionsRuleFactory() {
		return new SimpleMailRuleFactory(AllowedExtensionsRule.TYPE, AllowedExtensionsRule::new);
	}
}
