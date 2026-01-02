package com.poc.multiapi.graphql;

import graphql.scalars.ExtendedScalars;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.execution.RuntimeWiringConfigurer;

/**
 * GraphQL Configuration.
 * Configures custom scalar types for GraphQL.
 */
@Configuration
public class GraphQLConfig {

    /**
     * Configure runtime wiring with custom scalar types.
     * - DateTime: For LocalDateTime fields
     * - BigDecimal: For price fields
     */
    @Bean
    public RuntimeWiringConfigurer runtimeWiringConfigurer() {
        return wiringBuilder -> wiringBuilder
                .scalar(ExtendedScalars.DateTime)
                .scalar(ExtendedScalars.GraphQLBigDecimal);
    }
}

