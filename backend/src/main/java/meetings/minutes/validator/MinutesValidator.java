package meetings.minutes.validator;

import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

@Component
public class MinutesValidator {

    public List<String> validateSectionOrders(List<String> sectionOrders) {
        if (sectionOrders == null) {
            return null;
        }

        LinkedHashSet<String> normalizedSectionOrders = new LinkedHashSet<>();
        for (String sectionOrder : sectionOrders) {
            String trimmedSectionOrder = sectionOrder == null ? "" : sectionOrder.trim();
            if (trimmedSectionOrder.isBlank()) {
                throw new ClientException(ErrorCode.BAD_REQUEST,
                        "sectionOrders entry cannot be blank.");
            }
            normalizedSectionOrders.add(trimmedSectionOrder);
        }

        return new ArrayList<>(normalizedSectionOrders);
    }
}
