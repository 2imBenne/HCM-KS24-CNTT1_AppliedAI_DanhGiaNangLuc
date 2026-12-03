package vn.rikkei.helpdesk.ai;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import vn.rikkei.helpdesk.common.BusinessException;

@Service
public class AiTriageService {

    public TriageResponse triage(TriageRequest request) {
        // The LLM client is added in the next implementation step.
        throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "AI_UNAVAILABLE",
                "Dịch vụ AI hiện chưa sẵn sàng");
    }
}
