package meetings.template.service;

import meetings.accounts.entity.Company;
import meetings.accounts.repository.DepartmentRepository;
import meetings.accounts.repository.MembershipRepository;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.template.entity.MinutesTemplate;
import meetings.template.repository.DefaultTemplateRepository;
import meetings.template.repository.MinutesTemplateRepository;
import meetings.storage.entity.File;
import meetings.storage.entity.FileStatus;
import meetings.storage.service.FileLifecycleService;
import meetings.storage.service.FileStorageService;
import meetings.storage.service.model.FileDto;
import meetings.template.service.model.TemplateDto;
import meetings.template.service.model.TemplateUpdateRequestDto;
import meetings.template.validator.TemplateValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipStatus;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Requirement-driven tests for TemplateServiceImpl update logic.
 * Requirements:
 * 1. Partial Update: Only provided fields are updated.
 * 2. Logo Preservation: If logoFile is null, preserve existing logo (do NOT
 * delete).
 * 3. Logo Update: If logoFile is provided, delete old logo and save new one.
 * 4. Validation: Verify ownership and name uniqueness specific to update
 * context.
 */
@ExtendWith(MockitoExtension.class)
class TemplateServiceRequirementsTest {

    @Mock
    private MinutesTemplateRepository templateRepository;
    @Mock
    private DefaultTemplateRepository defaultTemplateRepository;
    @Mock
    private DepartmentRepository departmentRepository;
    @Mock
    private MembershipRepository membershipRepository;
    @Mock
    private TemplateValidator templateValidator;
    @Mock
    private FileLifecycleService fileLifecycleService;
    @Mock
    private FileStorageService fileStorageService;

    @InjectMocks
    private TemplateServiceImpl templateService;

    private Long userId = 1L;
    private Long companyId = 1L;
    private Long templateId = 1L;
    private MinutesTemplate existingTemplate;
    private Company company;

    @BeforeEach
    void setUp() {
        company = Company.builder().name("Test Company").build();
        company.setId(companyId);

        Membership membership = Membership.builder()
                .company(company)
                .status(MembershipStatus.ACTIVE)
                .build();

        // Common mocks
        lenient().when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));

        existingTemplate = MinutesTemplate.builder()
                .company(company)
                .name("Old Name")
                .description("Old Desc")
                .build();
        existingTemplate.setId(templateId);
        existingTemplate.setCreatedAt(LocalDateTime.now());
        existingTemplate.setUpdatedAt(LocalDateTime.now());

        lenient().when(fileLifecycleService.isAvailable(any(File.class)))
                .thenAnswer(invocation -> FileStatus.AVAILABLE.equals(invocation.<File>getArgument(0).getStatus()));
    }

    /**
     * Req 1: Partial Update
     * Given: Update request with only 'name' provided (non-null).
     * Then: Name is updated, Description is preserved (not set to null).
     */
    @Test
    void testPartialUpdate_UpdatesProvidedField_PreservesOthers() {
        // Given
        TemplateUpdateRequestDto request = TemplateUpdateRequestDto.builder()
                .name("New Name")
                .description(null) // Should be ignored
                .build();

        when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                .thenReturn(Optional.of(existingTemplate));
        when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(i -> i.getArguments()[0]);

        // When
        TemplateDto result = templateService.update(userId, templateId, request, null);

        // Then
        assertThat(result.getName()).isEqualTo("New Name");
        assertThat(result.getDescription()).isEqualTo("Old Desc"); // Preserved
    }

    /**
     * Req 2: Logo Preservation
     * Given: Existing template HAS a logo. Update request has 'logoFile' = null.
     * Then: Existing logo file is NOT deleted. Template still has the logo.
     */
    @Test
    void testLogoPreservation_WhenLogoFileIsNull() {
        // Given
        File existingLogo = File.builder().filePath("path/to/old").build();
        existingLogo.setId(100L);
        existingTemplate.setLogoFile(existingLogo);

        // Mock repo to return template with logo
        when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                .thenReturn(Optional.of(existingTemplate));
        when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(i -> i.getArguments()[0]);

        // When
        templateService.update(userId, templateId, TemplateUpdateRequestDto.builder().build(), null);

        // Then
        // Verify deleteFile was NOT called
        verify(fileStorageService, never()).deleteFile(anyLong());
        // Verify saveFile was NOT called
        verify(fileStorageService, never()).saveFile(any(), anyString());
        // Verify template still has the logo
        assertThat(existingTemplate.getLogoFile()).isEqualTo(existingLogo);
    }

    /**
     * Req 3: Logo Update
     * Given: Existing template HAS a logo. Update request has NEW 'logoFile'.
     * Then: Old logo deleted. New logo saved. Template has new logo.
     */
    @Test
    void testLogoUpdate_WhenLogoFileIsProvided() {
        // Given
        File existingLogo = File.builder().filePath("path/to/old").build();
        existingLogo.setId(100L);
        existingTemplate.setLogoFile(existingLogo);

        MockMultipartFile newLogo = new MockMultipartFile("logo", "new.png", "image/png", "data".getBytes());
        FileDto newFileDto = FileDto.builder().id(200L).filePath("path/to/new").build();
        File newFileEntity = File.builder().filePath("path/to/new").build();
        newFileEntity.setId(200L);

        when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                .thenReturn(Optional.of(existingTemplate));
        when(fileStorageService.saveFile(any(), anyString())).thenReturn(newFileDto);
        when(fileLifecycleService.requireAvailableFile(200L, "Logo file")).thenReturn(newFileEntity);
        when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(i -> i.getArguments()[0]);

        // When
        templateService.update(userId, templateId, TemplateUpdateRequestDto.builder().build(), newLogo);

        // Then
        // 1. Verify old logo deleted
        verify(fileStorageService).deleteFile(100L);
        // 2. Verify new logo saved
        verify(fileStorageService).saveFile(eq(newLogo), contains("new.png"));
        // 3. Verify template updated
        assertThat(existingTemplate.getLogoFile()).isEqualTo(newFileEntity);
    }

    /**
     * Req 4: Logo Upload on No Existing Logo
     * Given: Template has NO logo. Update request has NEW 'logoFile'.
     * Then: No delete called. New logo saved.
     */
    @Test
    void testLogoUpload_WhenNoExistingLogo() {
        // Given
        existingTemplate.setLogoFile(null);

        MockMultipartFile newLogo = new MockMultipartFile("logo", "new.png", "image/png", "data".getBytes());
        FileDto newFileDto = FileDto.builder().id(200L).filePath("path/to/new").build();
        File newFileEntity = File.builder().filePath("path/to/new").build();
        newFileEntity.setId(200L);

        when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                .thenReturn(Optional.of(existingTemplate));
        when(fileStorageService.saveFile(any(), anyString())).thenReturn(newFileDto);
        when(fileLifecycleService.requireAvailableFile(200L, "Logo file")).thenReturn(newFileEntity);
        when(templateRepository.save(any(MinutesTemplate.class))).thenAnswer(i -> i.getArguments()[0]);

        // When
        templateService.update(userId, templateId, TemplateUpdateRequestDto.builder().build(), newLogo);

        // Then
        verify(fileStorageService, never()).deleteFile(anyLong());
        verify(fileStorageService).saveFile(any(), anyString());
        assertThat(existingTemplate.getLogoFile()).isEqualTo(newFileEntity);
    }

    @Test
    void testPatchOrders_InvalidSpecialCharacter_ThrowsBadRequest() {
        // Given
        TemplateUpdateRequestDto request = TemplateUpdateRequestDto.builder()
                .orders(java.util.List.of("회의@개요"))
                .build();

        when(templateRepository.findWithLogoFileByIdAndCompanyId(templateId, companyId))
                .thenReturn(Optional.of(existingTemplate));
        when(templateValidator.prepareOrdersForPatch(java.util.List.of("회의@개요")))
                .thenThrow(new ClientException(ErrorCode.BAD_REQUEST,
                        "Order entry contains invalid characters. value=회의@개요"));

        // When
        ClientException exception = assertThrows(ClientException.class,
                () -> templateService.update(userId, templateId, request, null));

        // Then
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);
        verify(templateRepository, never()).save(any(MinutesTemplate.class));
    }
}
