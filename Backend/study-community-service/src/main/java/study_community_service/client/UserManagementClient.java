package study_community_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import study_community_service.dto.EtudiantDto;

@FeignClient(
        name = "user-management-service",
        url = "${mock.s6.base-url}"
)
public interface UserManagementClient {

    @GetMapping("/api/users/{id}")
    EtudiantDto getEtudiantById(
            @PathVariable("id") Long id
    );
}