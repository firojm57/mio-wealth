package com.greenboard.investman.controller.saving;

import com.greenboard.investman.service.saving.SavingService;
import com.greenboard.investman.vo.saving.SavingRequestVO;
import com.greenboard.investman.vo.saving.SavingVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/savings")
@Tag(name = "Savings", description = "Saving accounts such as EPF, PPF, FD and savings bank accounts")
public class SavingController {

    private final SavingService savingService;

    public SavingController(SavingService savingService) {
        this.savingService = savingService;
    }

    @GetMapping
    @Operation(summary = "List Savings", description = "All saving accounts, latest balance date first.")
    public ResponseEntity<List<SavingVO>> getSavings() {
        return ResponseEntity.ok(savingService.getSavings());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get Saving")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Saving found"),
            @ApiResponse(responseCode = "404", description = "Saving not found")
    })
    public ResponseEntity<SavingVO> getSaving(@PathVariable String id) {
        return ResponseEntity.ok(savingService.getSaving(id));
    }

    @PostMapping
    @Operation(summary = "Create Saving")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Saving created"),
            @ApiResponse(responseCode = "400", description = "Invalid field or not a saving category")
    })
    public ResponseEntity<SavingVO> createSaving(@Valid @RequestBody SavingRequestVO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(savingService.createSaving(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update Saving")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Saving updated"),
            @ApiResponse(responseCode = "400", description = "Invalid field or not a saving category"),
            @ApiResponse(responseCode = "404", description = "Saving not found")
    })
    public ResponseEntity<SavingVO> updateSaving(@PathVariable String id, @Valid @RequestBody SavingRequestVO request) {
        return ResponseEntity.ok(savingService.updateSaving(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete Saving")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Saving deleted"),
            @ApiResponse(responseCode = "404", description = "Saving not found")
    })
    public ResponseEntity<Void> deleteSaving(@PathVariable String id) {
        savingService.deleteSaving(id);
        return ResponseEntity.noContent().build();
    }
}
