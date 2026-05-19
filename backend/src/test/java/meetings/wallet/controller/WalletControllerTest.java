package meetings.wallet.controller;

import io.jsonwebtoken.Claims;
import meetings.accounts.entity.Company;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.repository.MembershipRepository;
import meetings.common.controller.PageResponse;
import meetings.common.controller.RestResponse;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.wallet.controller.model.WalletResponse;
import meetings.wallet.controller.model.WalletTransactionResponse;
import meetings.wallet.service.WalletService;
import meetings.wallet.service.model.WalletDto;
import meetings.wallet.service.model.WalletTransactionDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@DisplayName("Wallet Controller Tests")
@ExtendWith(MockitoExtension.class)
class WalletControllerTest {

        @Mock
        private WalletService walletService;

        @Mock
        private MembershipRepository membershipRepository;

        @Mock
        private Authentication authentication;

        @InjectMocks
        private WalletController walletController;

        private Long userId;
        private Long companyId;
        private Company company;
        private Membership membership;
        private WalletDto walletDto;
        private WalletTransactionDto transactionDto;

        @BeforeEach
        void setUp() {
                userId = 1L;
                companyId = 100L;

                company = Company.builder()
                                .name("Test Company")
                                .build();
                company.setId(companyId);

                membership = Membership.builder()
                                .company(company)
                                .status(MembershipStatus.ACTIVE)
                                .build();
                membership.setId(1L);

                walletDto = WalletDto.builder()
                                .id(1L)
                                .companyId(companyId)
                                .creditBalance(5000L)
                                .storageBytes(1073741824L)
                                .storageExpiresAt(null)
                                .createdAt(LocalDateTime.now())
                                .updatedAt(LocalDateTime.now())
                                .build();

                transactionDto = WalletTransactionDto.builder()
                                .id(1L)
                                .userWalletId(1L)
                                .transactionType(meetings.wallet.enums.WalletTransactionType.PURCHASE)
                                .resourceType(meetings.global.enums.ResourceType.CREDIT)
                                .amount(new BigDecimal("1000.00"))
                                .orderId(1L)
                                .description("Purchased 1000 credits")
                                .createdAt(LocalDateTime.now())
                                .build();
        }

        @Test
        @DisplayName("getWallet: Should return wallet balance for authenticated user")
        void testGetWallet_Success() {
                // Given
                Claims claims = mock(Claims.class);
                when(claims.get("user_id", Long.class)).thenReturn(userId);
                when(authentication.getDetails()).thenReturn(claims);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(walletService.getWallet(companyId)).thenReturn(walletDto);

                // When
                ResponseEntity<RestResponse<WalletResponse>> response = walletController.getWallet(authentication);

                // Then
                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
                assertThat(response.getBody()).isNotNull();
                assertThat(response.getBody().getBody()).isNotNull();
                assertThat(response.getBody().getBody().getCompanyId()).isEqualTo(companyId);
                assertThat(response.getBody().getBody().getCreditBalance()).isEqualTo(5000L);
                assertThat(response.getBody().getBody().getStorageBytes()).isEqualTo(1073741824L);

                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(walletService, times(1)).getWallet(companyId);
        }

        @Test
        @DisplayName("getWallet: Should throw exception when user has no active membership")
        void testGetWallet_NoActiveMembership() {
                // Given
                Claims claims = mock(Claims.class);
                when(claims.get("user_id", Long.class)).thenReturn(userId);
                when(authentication.getDetails()).thenReturn(claims);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.empty());

                // When & Then
                ClientException exception = assertThrows(ClientException.class,
                                () -> walletController.getWallet(authentication));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED);
                assertThat(exception.getMessage()).contains("User does not have an active membership");

                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(walletService, never()).getWallet(anyLong());
        }

        @Test
        @DisplayName("getTransactionHistory: Should return paginated transaction history")
        void testGetTransactionHistory_Success() {
                // Given
                Claims claims = mock(Claims.class);
                when(claims.get("user_id", Long.class)).thenReturn(userId);
                when(authentication.getDetails()).thenReturn(claims);

                Pageable pageable = PageRequest.of(0, 20);
                Page<WalletTransactionDto> transactionPage = new PageImpl<>(List.of(transactionDto), pageable, 1);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(walletService.getTransactionHistory(companyId, pageable)).thenReturn(transactionPage);

                // When
                ResponseEntity<RestResponse<PageResponse<WalletTransactionResponse>>> response = walletController
                                .getTransactionHistory(pageable, authentication);

                // Then
                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
                assertThat(response.getBody()).isNotNull();
                assertThat(response.getBody().getBody()).isNotNull();
                assertThat(response.getBody().getBody().getCount()).isEqualTo(1);
                assertThat(response.getBody().getBody().getResults()).hasSize(1);
                assertThat(response.getBody().getBody().getResults().get(0).getTransactionType())
                                .isEqualTo(meetings.wallet.enums.WalletTransactionType.PURCHASE);

                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(walletService, times(1)).getTransactionHistory(companyId, pageable);
        }

        @Test
        @DisplayName("getTransactionHistory: Should throw exception when user has no active membership")
        void testGetTransactionHistory_NoActiveMembership() {
                // Given
                Claims claims = mock(Claims.class);
                when(claims.get("user_id", Long.class)).thenReturn(userId);
                when(authentication.getDetails()).thenReturn(claims);

                Pageable pageable = PageRequest.of(0, 20);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.empty());

                // When & Then
                ClientException exception = assertThrows(ClientException.class,
                                () -> walletController.getTransactionHistory(pageable, authentication));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED);
                assertThat(exception.getMessage()).contains("User does not have an active membership");

                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(walletService, never()).getTransactionHistory(anyLong(), any(Pageable.class));
        }
}
