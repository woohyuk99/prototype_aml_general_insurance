package com.prototype.aml.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("aml")
public record AmlProperties(boolean allowSelfApproval, String bootstrapAdminPassword) { }
