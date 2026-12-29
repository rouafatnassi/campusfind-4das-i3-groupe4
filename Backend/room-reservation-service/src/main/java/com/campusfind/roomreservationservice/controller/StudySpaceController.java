package com.campusfind.roomreservationservice.controller;

import com.campusfind.roomreservationservice.dto.request.StudySpaceRequest;
import com.campusfind.roomreservationservice.dto.response.StudySpaceResponse;
import com.campusfind.roomreservationservice.service.StudySpaceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/study-spaces")
@Tag(name = "Study spaces", description = "Manage study spaces and their equipment.")
@ApiResponse(responseCode = "401", description = "Missing or invalid token (API Gateway)", content = @Content)
public class StudySpaceController {
    private static final String PROBLEM = "application/problem+json";

    private final StudySpaceService studySpaceService;

    public StudySpaceController(StudySpaceService studySpaceService) {
        this.studySpaceService = studySpaceService;
    }

    @GetMapping
    @Operation(summary = "List study spaces")
    @ApiResponse(responseCode = "200", description = "Study space list")
    public List<StudySpaceResponse> findAll() {
        return studySpaceService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a study space")
    @ApiResponse(responseCode = "200", description = "Study space found")
    @ApiResponse(responseCode = "404", description = "Study space not found",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    public StudySpaceResponse findById(@PathVariable Long id) {
        return studySpaceService.findById(id);
    }

    @PostMapping
    @Operation(summary = "Create a study space")
    @ApiResponse(responseCode = "201", description = "Study space created")
    @ApiResponse(responseCode = "403", description = "ADMIN role required (API Gateway)", content = @Content)
    @ApiResponse(responseCode = "400", description = "Invalid request data",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Equipment not found",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<StudySpaceResponse> create(@Valid @RequestBody StudySpaceRequest request) {
        StudySpaceResponse response = studySpaceService.create(request);
        return ResponseEntity.created(URI.create("/api/study-spaces/" + response.id())).body(response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a study space")
    @ApiResponse(responseCode = "200", description = "Study space updated")
    @ApiResponse(responseCode = "403", description = "ADMIN role required (API Gateway)", content = @Content)
    @ApiResponse(responseCode = "400", description = "Invalid request data",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Study space or equipment not found",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    public StudySpaceResponse update(@PathVariable Long id, @Valid @RequestBody StudySpaceRequest request) {
        return studySpaceService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a study space")
    @ApiResponse(responseCode = "204", description = "Study space deleted")
    @ApiResponse(responseCode = "403", description = "ADMIN role required (API Gateway)", content = @Content)
    @ApiResponse(responseCode = "404", description = "Study space not found",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Study space has reservations",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        studySpaceService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
