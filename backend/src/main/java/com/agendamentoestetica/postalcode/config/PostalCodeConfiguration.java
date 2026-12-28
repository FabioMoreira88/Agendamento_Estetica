package com.agendamentoestetica.postalcode.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(PostalCodeSettings.class)
public class PostalCodeConfiguration {}
