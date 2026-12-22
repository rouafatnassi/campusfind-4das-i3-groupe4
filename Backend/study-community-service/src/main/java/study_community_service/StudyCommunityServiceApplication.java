package study_community_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * MS5 - Study Community Service.
 *
 * @EnableDiscoveryClient : le service s'enregistre dans Eureka (atelier Eureka).
 * @EnableFeignClients    : active les interfaces @FeignClient du package client (atelier 3).
 */
@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients
public class StudyCommunityServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(StudyCommunityServiceApplication.class, args);
	}

}
