package lt.carrisk.api;

import lt.carrisk.api.ApiDtos.EvaluationRequest;
import lt.carrisk.api.ApiDtos.EvaluationResponse;
import lt.carrisk.auth.AuthService;
import lt.carrisk.auth.CurrentUser;
import lt.carrisk.auth.Role;
import lt.carrisk.domain.CarEvaluation;
import lt.carrisk.service.CarEvaluationService;
import lt.carrisk.service.ReportGenerator;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/evaluations")
public class EvaluationController {

    private static final MediaType TEXT_UTF8 = new MediaType(MediaType.TEXT_PLAIN, StandardCharsets.UTF_8);

    private final AuthService authService;
    private final CarEvaluationService evaluationService;
    private final ReportGenerator reportGenerator;

    public EvaluationController(AuthService authService, CarEvaluationService evaluationService,
                                ReportGenerator reportGenerator) {
        this.authService = authService;
        this.evaluationService = evaluationService;
        this.reportGenerator = reportGenerator;
    }

    @PostMapping
    public ResponseEntity<EvaluationResponse> create(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestBody EvaluationRequest request) {
        CurrentUser user = authService.authenticate(authorization);
        CarEvaluation evaluation = evaluationService.evaluateAndSave(
                user.tenantId(), request.toCar(), request.toDetails(user));
        return ResponseEntity.status(HttpStatus.CREATED).body(EvaluationResponse.from(evaluation));
    }

    @GetMapping
    public List<EvaluationResponse> list(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        CurrentUser user = authService.authenticate(authorization);
        return evaluationService.listEvaluations(user.tenantId()).stream()
                .map(EvaluationResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public EvaluationResponse get(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable long id) {
        CurrentUser user = authService.authenticate(authorization);
        return EvaluationResponse.from(evaluationService.getEvaluation(user.tenantId(), id));
    }

    @GetMapping("/{id}/report")
    public ResponseEntity<String> report(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable long id) {
        CurrentUser user = authService.authenticate(authorization);
        CarEvaluation evaluation = evaluationService.getEvaluation(user.tenantId(), id);
        String report = reportGenerator.generate(evaluation, user.organizationName());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"ataskaita-" + id + ".txt\"")
                .contentType(TEXT_UTF8)
                .body(report);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable long id) {
        CurrentUser user = authService.authenticate(authorization);
        user.requireRole(Role.ADMIN);
        evaluationService.deleteEvaluation(user.tenantId(), id);
        return ResponseEntity.noContent().build();
    }
}
