package meetings.admin.minutes.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import meetings.admin.minutes.controller.model.VendorConfigCreateRequest;
import meetings.admin.minutes.controller.model.VendorConfigUpdateRequest;
import meetings.minutes.entity.VendorConfig;
import meetings.minutes.repository.VendorConfigRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AdminVendorConfigControllerTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private ObjectMapper objectMapper;

        @Autowired
        private VendorConfigRepository vendorConfigRepository;

        @MockBean
        private JavaMailSender javaMailSender;

        @BeforeEach
        void setUp() {
                vendorConfigRepository.deleteAll();
        }

        @Test
        @DisplayName("Create Active config - Should Deactivate Others")
        @WithMockUser(roles = "ADMIN")
        void createActiveConfig_ShouldDeactivateOthers() throws Exception {
                // GIVEN: Exists an active config
                vendorConfigRepository.save(VendorConfig.builder()
                                .vendorName("Google")
                                .configAlias("google-v1")
                                .baseUrl("https://google.com")
                                .apiKey("test-api-key")
                                .isActive(true)
                                .build());

                VendorConfigCreateRequest request = VendorConfigCreateRequest.builder()
                                .vendorName("OpenAI")
                                .configAlias("openai-v1")
                                .baseUrl("https://api.openai.com")
                                .apiKey("sk-...")
                                .isActive(true) // Create as Active
                                .build();

                // WHEN: Create new active config
                mockMvc.perform(post("/api/v1/admin/minutes/vendors")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andDo(print())
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.body.vendorName").value("OpenAI"))
                                .andExpect(jsonPath("$.body.isActive").value(true));

                // THEN: Old config should be inactive, New config active
                assertThat(vendorConfigRepository.findAll()).hasSize(2);
                VendorConfig oldConfig = vendorConfigRepository.findByConfigAlias("google-v1").orElseThrow();
                assertThat(oldConfig.isActive()).isFalse();

                VendorConfig newConfig = vendorConfigRepository.findByConfigAlias("openai-v1").orElseThrow();
                assertThat(newConfig.isActive()).isTrue();
        }

        @Test
        @DisplayName("Activate Endpoint - Should mutually exclude others")
        @WithMockUser(roles = "ADMIN")
        void activateEndpoint_ShouldMutuallyExclude() throws Exception {
                // GIVEN: Two Configs
                VendorConfig activeOne = vendorConfigRepository.save(VendorConfig.builder()
                                .vendorName("Active One")
                                .configAlias("active-one")
                                .baseUrl("https://active.com")
                                .apiKey("active-key")
                                .isActive(true)
                                .build());
                VendorConfig inactiveOne = vendorConfigRepository.save(VendorConfig.builder()
                                .vendorName("Inactive One")
                                .configAlias("inactive-one")
                                .baseUrl("https://inactive.com")
                                .apiKey("inactive-key")
                                .isActive(false)
                                .build());

                // WHEN: Activate the inactive one
                mockMvc.perform(post("/api/v1/admin/minutes/vendors/" + inactiveOne.getId() + "/activate"))
                                .andDo(print())
                                .andExpect(status().isOk());

                // THEN: Active one becomes inactive, Inactive one becomes active
                assertThat(vendorConfigRepository.findById(activeOne.getId()).get().isActive()).isFalse();
                assertThat(vendorConfigRepository.findById(inactiveOne.getId()).get().isActive()).isTrue();
        }
}
