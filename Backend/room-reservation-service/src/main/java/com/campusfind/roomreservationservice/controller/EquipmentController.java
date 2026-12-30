package com.campusfind.roomreservationservice.controller;

import com.campusfind.roomreservationservice.dto.request.EquipmentRequest;
import com.campusfind.roomreservationservice.dto.response.EquipmentResponse;
import com.campusfind.roomreservationservice.service.EquipmentService;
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
@RequestMapping("/api/equipments")
@Tag(name = "Equipment", description = "Manage equipment available to study spaces.")
@ApiResponse(responseCode = "401", description = "Missing or invalid token (API Gateway)", content = @Content)
public class EquipmentController {
    private static final String PROBLEM = "application/problem+json";

    private final EquipmentService equipmentService;

    public EquipmentController(EquipmentService equipmentService) {
        this.equipmentService = equipmentService;
    }

    @GetMapping
    @Operation(summary = "List equipment")
    @ApiResponse(responseCode = "200", description = "Equipment list")
    public List<EquipmentResponse> findAll() {
        return equipmentService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get equipment")
    @ApiResponse(responseCode = "200", description = "Equipment found")
    @ApiResponse(responseCode = "404", description = "Equipment not found",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    public EquipmentResponse findById(@PathVariable Long id) {
        return equipmentService.findById(id);
    }

    @PostMapping
    @Operation(summary = "Create equipment")
    @ApiResponse(responseCode = "201", description = "Equipment created")
    @ApiResponse(responseCode = "403", description = "ADMIN role required (API Gateway)", content = @Content)
    @ApiResponse(responseCode = "400", description = "Invalid request data",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<EquipmentResponse> create(@Valid @RequestBody EquipmentRequest request) {
        EquipmentResponse response = equipmentService.create(request);
        return ResponseEntity.created(URI.create("/api/equipments/" + response.id())).body(response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update equipment")
    @ApiResponse(responseCode = "200", description = "Equipment updated")
    @ApiResponse(responseCode = "403", description = "ADMIN role required (API Gateway)", content = @Content)
    @ApiResponse(responseCode = "400", description = "Invalid request data",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Equipment not found",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    public EquipmentResponse update(@PathVariable Long id, @Valid @RequestBody EquipmentRequest request) {
        return equipmentService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete equipment")
    @ApiResponse(responseCode = "204", description = "Equipment deleted")
    @ApiResponse(responseCode = "403", description = "ADMIN role required (API Gateway)", content = @Content)
    @ApiResponse(responseCode = "404", description = "Equipment not found",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Equipment is assigned to a study space",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        equipmentService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
