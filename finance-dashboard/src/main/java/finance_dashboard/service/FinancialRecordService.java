package finance_dashboard.service;

import finance_dashboard.dto.request.FinancialRecordRequest;
import finance_dashboard.dto.response.FinancialRecordResponse;
import finance_dashboard.enums.RecordType;
import finance_dashboard.exception.AccessDeniedException;
import finance_dashboard.exception.ResourceNotFoundException;
import finance_dashboard.model.FinancialRecord;
import finance_dashboard.model.User;
import finance_dashboard.repository.FinancialRecordRepository;
import finance_dashboard.security.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class FinancialRecordService {
    private final FinancialRecordRepository recordRepository;

    @Transactional
    public FinancialRecordResponse createRecord(FinancialRecordRequest request) {

        if (!UserContext.isAdmin()) {
            throw new AccessDeniedException(
                    "Only ADMIN users can create financial records"
            );
        }
        User currentUser = UserContext.getCurrentUser();

        FinancialRecord record = FinancialRecord.builder()
                .amount(request.getAmount())
                .type(request.getType())
                .category(request.getCategory().trim())
                .date(request.getDate())
                .description(request.getDescription())
                .createdBy(currentUser)
                .build();

        FinancialRecord saved = recordRepository.save(record);

        log.info("Record created: {} {} | Category: {} | By: {}",
                saved.getType(),
                saved.getAmount(),
                saved.getCategory(),
                currentUser.getEmail());

        return mapToResponse(saved);
    }
    @Transactional(readOnly = true)
    public List<FinancialRecordResponse> getRecords(
            RecordType type,
            String category,
            LocalDate startDate,
            LocalDate endDate) {
        List<FinancialRecord> records = recordRepository.findWithFilters(
                type,
                category,
                startDate,
                endDate
        );

        return records.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public FinancialRecordResponse getRecordById(Long id) {

        // ALL roles can view a single record
        FinancialRecord record = findRecordById(id);
        return mapToResponse(record);
    }

    @Transactional
    public FinancialRecordResponse updateRecord(
            Long id,
            FinancialRecordRequest request) {

        if (!UserContext.isAdmin()) {
            throw new AccessDeniedException(
                    "Only ADMIN users can update financial records"
            );
        }

        FinancialRecord record = findRecordById(id);

        record.setAmount(request.getAmount());
        record.setType(request.getType());
        record.setCategory(request.getCategory().trim());
        record.setDate(request.getDate());
        record.setDescription(request.getDescription());

        FinancialRecord updated = recordRepository.save(record);

        log.info("Record updated: id={} | By: {}",
                updated.getId(),
                UserContext.getCurrentUser().getEmail());

        return mapToResponse(updated);
    }

    @Transactional
    public void deleteRecord(Long id) {

        if (!UserContext.isAdmin()) {
            throw new AccessDeniedException(
                    "Only ADMIN users can delete financial records"
            );
        }
        FinancialRecord record = findRecordById(id);

        recordRepository.delete(record);

        log.info("Record deleted: id={} | By: {}",
                id,
                UserContext.getCurrentUser().getEmail());
    }
    private FinancialRecord findRecordById(Long id) {
        return recordRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "FinancialRecord", "id", id
                ));
    }
    public FinancialRecordResponse mapToResponse(FinancialRecord record) {
        return FinancialRecordResponse.builder()
                .id(record.getId())
                .amount(record.getAmount())
                .type(record.getType())
                .category(record.getCategory())
                .date(record.getDate())
                .description(record.getDescription())
                .createdById(record.getCreatedBy().getId())
                .createdByName(record.getCreatedBy().getName())
                .createdAt(record.getCreatedAt())
                .updatedAt(record.getUpdatedAt())
                .build();
    }
}
