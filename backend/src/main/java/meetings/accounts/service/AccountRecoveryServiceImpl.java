package meetings.accounts.service;

import lombok.RequiredArgsConstructor;
import meetings.accounts.entity.User;
import meetings.accounts.repository.UserRepository;
import meetings.accounts.service.model.FindIdRequestDto;
import meetings.accounts.service.model.FindIdResultDto;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AccountRecoveryServiceImpl implements AccountRecoveryService {

    private final UserRepository userRepository;

    @Override
    public FindIdResultDto findId(FindIdRequestDto requestDto) {
        Optional<User> userOptional = userRepository.findByEmailIgnoreCase(requestDto.getEmail());
        if (userOptional.isEmpty()) {
            throw new ClientException(ErrorCode.ACCOUNT_NOT_FOUND, "Matching account not found for find-id request");
        }

        User user = userOptional.get();
        String requestedPhoneDigits = requestDto.getPhoneNumber().replaceAll("\\D", "");
        String storedPhoneDigits = user.getPhoneNumber() == null ? "" : user.getPhoneNumber().replaceAll("\\D", "");
        if (!Boolean.TRUE.equals(user.getIsActive()) || !storedPhoneDigits.equals(requestedPhoneDigits)) {
            throw new ClientException(ErrorCode.ACCOUNT_NOT_FOUND, "Matching account not found for find-id request");
        }

        String email = user.getEmail();
        int atIndex = email.indexOf("@");
        String localPart = email.substring(0, atIndex);
        String domainPart = email.substring(atIndex);
        String maskedLocalPart;
        if (localPart.length() <= 1) {
            maskedLocalPart = "*";
        } else if (localPart.length() == 2) {
            maskedLocalPart = localPart.substring(0, 1) + "*";
        } else {
            maskedLocalPart = localPart.substring(0, 1)
                    + "*".repeat(localPart.length() - 2)
                    + localPart.substring(localPart.length() - 1);
        }

        return FindIdResultDto.builder()
                .maskedEmail(maskedLocalPart + domainPart)
                .build();
    }
}
