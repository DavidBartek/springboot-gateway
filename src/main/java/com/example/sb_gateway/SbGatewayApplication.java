package com.example.sb_gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.sb_gateway.SbGatewayApplication.UriConfiguration;

import reactor.core.publisher.Mono;

@SpringBootApplication
@RestController
@EnableConfigurationProperties(UriConfiguration.class)
public class SbGatewayApplication {

	public static void main(String[] args) {
		SpringApplication.run(SbGatewayApplication.class, args);
	}

	@Bean
	public RouteLocator myRoutes(RouteLocatorBuilder builder, UriConfiguration uriConfiguration) {
    
		String httpUri = uriConfiguration.getHttpbin();

		return builder.routes()
			// route 1: simple header addition
			// $ curl http://localhost:8080/get
			.route(p -> p
				.path("/get")
				.filters(f -> f.addRequestHeader("Hello", "World"))
				.uri(httpUri))
			// route 2: circuit breaker pattern. Takes too long -> returns fallback response instead of hanging
			// $ curl --dump-header - --header 'Host: www.circuitbreaker.com' http://localhost:8080/delay/3
			.route(p -> p
				// "only use this route if the incoming req has a "Host" header matching *.circuitbreaker.com" - just to demonstrate the behavior
				.host("*.circuitbreaker.com")
				.filters(f -> f
					.circuitBreaker(config -> config
						.setName("slowServiceCB")
						.setFallbackUri("forward:/fallback")))
				.uri(httpUri))
			.build();
		}

	// returns simple text "fallback" when circuit breaker trips
	@RequestMapping("/fallback")
	public Mono<String> fallback() {
		return Mono.just("fallback");
	}

	@ConfigurationProperties
	class UriConfiguration {

		private String httpbin = "http://httpbin.org:80";

		public String getHttpbin() {
			return httpbin;
		}

		public void setHttpbin(String httpbin) {
			this.httpbin = httpbin;
		}
	}

}
