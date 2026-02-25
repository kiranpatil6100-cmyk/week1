package nimblix.in.HealthCareHub.service;

import lombok.RequiredArgsConstructor;
import nimblix.in.HealthCareHub.dto.PatientCreateRequest;
import nimblix.in.HealthCareHub.dto.PatientCreateResponse;
import nimblix.in.HealthCareHub.dto.PatientExportResponse;
import nimblix.in.HealthCareHub.model.Patient;
import nimblix.in.HealthCareHub.repository.PatientRepository;
import nimblix.in.HealthCareHub.security.DataEncryptionService;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class PatientService {

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.ENGLISH);

    private final PatientRepository patientRepository;
    private final DataEncryptionService dataEncryptionService;

    public PatientCreateResponse createPatient(PatientCreateRequest request) {
        if (!StringUtils.hasText(request.getName())) {
            throw new IllegalArgumentException("Patient name is required");
        }
        if (request.getAge() == null || request.getAge() <= 0) {
            throw new IllegalArgumentException("Valid patient age is required");
        }

        Patient patient = Patient.builder()
                .name(request.getName())
                .age(request.getAge())
                .gender(request.getGender())
                .phone(request.getPhone())
                .disease(request.getDisease())
                .email(request.getEmail())
                .address(request.getAddress())
                .dateOfBirth(request.getDateOfBirth())
                .governmentId(dataEncryptionService.encrypt(request.getGovernmentId()))
                .medicalHistory(dataEncryptionService.encrypt(request.getMedicalHistory()))
                .insuranceNumber(dataEncryptionService.encrypt(request.getInsuranceNumber()))
                .emergencyContact(dataEncryptionService.encrypt(request.getEmergencyContact()))
                .build();

        Patient saved = patientRepository.save(patient);
        return PatientCreateResponse.builder()
                .patientId(saved.getId())
                .message("Patient created successfully. Sensitive data stored in encrypted format.")
                .build();
    }

    public PatientExportResponse exportPatientData(Long patientId) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with id " + patientId));

        return PatientExportResponse.builder()
                .patientId(patient.getId())
                .name(patient.getName())
                .age(patient.getAge())
                .gender(patient.getGender())
                .phone(patient.getPhone())
                .disease(patient.getDisease())
                .email(patient.getEmail())
                .address(patient.getAddress())
                .dateOfBirth(patient.getDateOfBirth())
                .governmentId(dataEncryptionService.decrypt(patient.getGovernmentId()))
                .medicalHistory(dataEncryptionService.decrypt(patient.getMedicalHistory()))
                .insuranceNumber(dataEncryptionService.decrypt(patient.getInsuranceNumber()))
                .emergencyContact(dataEncryptionService.decrypt(patient.getEmergencyContact()))
                .exportedAt(LocalDateTime.now().format(FORMATTER))
                .build();
    }

    public byte[] exportPatientDataAsExcel(Long patientId) throws IOException {
        PatientExportResponse data = exportPatientData(patientId);

        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Patient Data");

            Row headerRow = sheet.createRow(0);
            headerRow.createCell(0).setCellValue("Patient ID");
            headerRow.createCell(1).setCellValue("Name");
            headerRow.createCell(2).setCellValue("Age");
            headerRow.createCell(3).setCellValue("Gender");
            headerRow.createCell(4).setCellValue("Phone");
            headerRow.createCell(5).setCellValue("Disease");
            headerRow.createCell(6).setCellValue("Email");
            headerRow.createCell(7).setCellValue("Address");
            headerRow.createCell(8).setCellValue("Date Of Birth");
            headerRow.createCell(9).setCellValue("Government ID");
            headerRow.createCell(10).setCellValue("Medical History");
            headerRow.createCell(11).setCellValue("Insurance Number");
            headerRow.createCell(12).setCellValue("Emergency Contact");
            headerRow.createCell(13).setCellValue("Exported At");

            Row dataRow = sheet.createRow(1);
            dataRow.createCell(0).setCellValue(data.getPatientId() != null ? data.getPatientId() : 0L);
            dataRow.createCell(1).setCellValue(defaultString(data.getName()));
            dataRow.createCell(2).setCellValue(data.getAge() != null ? data.getAge() : 0);
            dataRow.createCell(3).setCellValue(defaultString(data.getGender()));
            dataRow.createCell(4).setCellValue(defaultString(data.getPhone()));
            dataRow.createCell(5).setCellValue(defaultString(data.getDisease()));
            dataRow.createCell(6).setCellValue(defaultString(data.getEmail()));
            dataRow.createCell(7).setCellValue(defaultString(data.getAddress()));
            dataRow.createCell(8).setCellValue(defaultString(data.getDateOfBirth()));
            dataRow.createCell(9).setCellValue(defaultString(data.getGovernmentId()));
            dataRow.createCell(10).setCellValue(defaultString(data.getMedicalHistory()));
            dataRow.createCell(11).setCellValue(defaultString(data.getInsuranceNumber()));
            dataRow.createCell(12).setCellValue(defaultString(data.getEmergencyContact()));
            dataRow.createCell(13).setCellValue(defaultString(data.getExportedAt()));

            for (int i = 0; i <= 13; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(outputStream);
            return outputStream.toByteArray();
        }
    }

    private String defaultString(String value) {
        return value == null ? "" : value;
    }
}
