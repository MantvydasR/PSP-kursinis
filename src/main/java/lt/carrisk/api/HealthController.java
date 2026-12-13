package lt.carrisk.api;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class HealthController {

    private final String instanceName;

    public HealthController(@Value("${app.instance-name}") String instanceName) {
        this.instanceName = instanceName;
    }

    @GetMapping("/api/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "servedBy", instanceName);
    }
}
