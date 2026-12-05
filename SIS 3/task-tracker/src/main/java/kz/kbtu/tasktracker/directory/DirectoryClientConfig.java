package kz.kbtu.tasktracker.directory;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.client.ClientHttpRequestFactories;
import org.springframework.boot.web.client.ClientHttpRequestFactorySettings;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.client.RestClient;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(DirectoryProperties.class)
public class DirectoryClientConfig {

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    RestClientCustomizer directoryTimeoutCustomizer(DirectoryProperties props) {
        ClientHttpRequestFactorySettings settings = ClientHttpRequestFactorySettings.DEFAULTS
                .withConnectTimeout(props.connectTimeout())
                .withReadTimeout(props.readTimeout());
        return builder -> builder.requestFactory(ClientHttpRequestFactories.get(settings));
    }

    @Bean
    RestClient directoryRestClient(RestClient.Builder builder, DirectoryProperties props) {
        return builder
                .baseUrl(props.baseUrl())
                .defaultHeader("X-Client", "task-tracker")
                .build();
    }
}

