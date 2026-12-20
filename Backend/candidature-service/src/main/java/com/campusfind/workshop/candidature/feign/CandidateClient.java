package com.campusfind.workshop.candidature.feign;

import com.campusfind.workshop.candidature.dto.CandidateDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "CANDIDAT")
public interface CandidateClient {
    @GetMapping("/mic1/candidates/{id}")
    CandidateDto findById(@PathVariable("id") long id);
}
