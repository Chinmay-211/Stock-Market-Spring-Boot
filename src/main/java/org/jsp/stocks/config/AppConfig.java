package org.jsp.stocks.config;

import org.modelmapper.ModelMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * General Application Configuration (PHASE 1)
 * 
 * Provides beans for application-wide utilities:
 * - DTO mapping and conversion
 * - Common utilities
 */
@Configuration
public class AppConfig {

    /**
     * ModelMapper bean for DTO conversion
     * Used throughout the application for mapping between:
     * - Entity objects
     * - DTO objects
     * - API response objects
     */
    @Bean
    public ModelMapper modelMapper() {
        ModelMapper modelMapper = new ModelMapper();
        modelMapper.getConfiguration()
                .setSkipNullEnabled(true)
                .setAmbiguityIgnored(true);
        return modelMapper;
    }
}
