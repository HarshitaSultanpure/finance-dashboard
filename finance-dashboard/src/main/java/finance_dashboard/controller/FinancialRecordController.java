package finance_dashboard.controller;

import finance_dashboard.dto.request.FinancialRecordRequest;
import finance_dashboard.dto.response.ApiResponse;
import finance_dashboard.dto.response.FinancialRecordResponse;
import finance_dashboard.enums.RecordType;
import finance_dashboard.service.FinancialRecordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/records")
@RequiredArgsConstructor
@Slf4j
public class FinancialRecordController {
    private final FinancialRecordService recordService;

    @PostMapping
    public ResponseEntity<ApiResponse<FinancialRecordResponse>> createRecord(
            @Valid @RequestBody FinancialRecordRequest request) {

        FinancialRecordResponse created = recordService.createRecord(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Financial record created successfully", created
                ));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<FinancialRecordResponse>>> getRecords(

            @RequestParam(required = false) RecordType type,

            @RequestParam(required = false) String category,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        List<FinancialRecordResponse> records =
                recordService.getRecords(type, category, startDate, endDate);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Records retrieved successfully", records
                )
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<FinancialRecordResponse>> getRecordById(
            @PathVariable Long id) {

        FinancialRecordResponse record = recordService.getRecordById(id);

        return ResponseEntity.ok(
                ApiResponse.success("Record retrieved successfully", record)
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<FinancialRecordResponse>> updateRecord(
            @PathVariable Long id,
            @Valid @RequestBody FinancialRecordRequest request) {

        FinancialRecordResponse updated = recordService.updateRecord(id, request);

        return ResponseEntity.ok(
                ApiResponse.success("Financial record updated successfully", updated)
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteRecord(
            @PathVariable Long id) {

        recordService.deleteRecord(id);

        return ResponseEntity.ok(
                ApiResponse.success("Financial record deleted successfully")
        );
    }
}
