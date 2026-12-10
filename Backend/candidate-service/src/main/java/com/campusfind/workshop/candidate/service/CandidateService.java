package com.campusfind.workshop.candidate.service;

import com.campusfind.workshop.candidate.dto.CandidateCreateRequest;
import com.campusfind.workshop.candidate.dto.CandidateAddressRequest;
import com.campusfind.workshop.candidate.dto.CandidateResponse;
import com.campusfind.workshop.candidate.entity.Candidate;
import com.campusfind.workshop.candidate.entity.CandidateAddress;
import com.campusfind.workshop.candidate.repository.CandidateRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class CandidateService {
    private final CandidateRepository candidateRepository;

    public CandidateService(CandidateRepository candidateRepository) {
        this.candidateRepository = candidateRepository;
    }

    @Transactional(readOnly = true)
    public List<CandidateResponse> findAll() {
        return candidateRepository.findAll().stream().map(CandidateResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public CandidateResponse findById(long id) {
        return candidateRepository.findById(id)
                .map(CandidateResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Candidate not found"));
    }

    public CandidateResponse create(CandidateCreateRequest request) {
        CandidateAddressRequest address = request.address();
        Candidate candidate = new Candidate(request.firstname(), request.lastname(), request.email(),
                new CandidateAddress(address.street(), address.houseNumber(), address.zipCode()));
        return CandidateResponse.from(candidateRepository.save(candidate));
    }
}
