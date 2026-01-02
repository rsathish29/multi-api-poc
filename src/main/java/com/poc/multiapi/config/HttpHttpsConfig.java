package com.poc.multiapi.config;

import org.apache.catalina.connector.Connector;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.embedded.tomcat.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration to enable both HTTP and HTTPS connectors.
 * 
 * With this configuration:
 * - HTTPS runs on the main port (8443) - configured in application.yml
 * - HTTP runs on an additional port (8080) - configured here
 * 
 * Both ports serve the same application, allowing:
 * - http://localhost:8080/api/products
 * - https://localhost:8443/api/products
 */
@Configuration
public class HttpHttpsConfig {

    @Value("${server.http.port:8080}")
    private int httpPort;

    /**
     * Adds an additional HTTP connector to Tomcat.
     * The HTTPS connector is configured automatically via application.yml.
     */
    @Bean
    public WebServerFactoryCustomizer<TomcatServletWebServerFactory> tomcatCustomizer() {
        return factory -> {
            Connector httpConnector = new Connector(TomcatServletWebServerFactory.DEFAULT_PROTOCOL);
            httpConnector.setScheme("http");
            httpConnector.setPort(httpPort);
            httpConnector.setSecure(false);
            
            factory.addAdditionalTomcatConnectors(httpConnector);
        };
    }
}

