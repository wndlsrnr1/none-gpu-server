package meetings.accounts.service;

import meetings.accounts.service.model.FindIdRequestDto;
import meetings.accounts.service.model.FindIdResultDto;

public interface AccountRecoveryService {

    FindIdResultDto findId(FindIdRequestDto requestDto);
}
