package study_community_service;


import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class StudyCommunityServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(
				StudyCommunityServiceApplication.class,
				args
		);
	}

}

