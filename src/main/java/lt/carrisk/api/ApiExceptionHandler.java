package lt.carrisk.api;

import lt.carrisk.api.ApiDtos.ApiError;
import lt.carrisk.auth.ForbiddenException;
import lt.carrisk.auth.UnauthorizedException;
import lt.carrisk.domain.InvalidCarDataException;
import lt.carrisk.service.EvaluationNotFoundException;
import lt.carrisk.tenant.InvalidSettingsException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(InvalidCarDataException.class)
    public ResponseEntity<ApiError> invalidCar(InvalidCarDataException e) {
        return error(HttpStatus.BAD_REQUEST, "Neteisingi automobilio duomenys", e.errors());
    }

    @ExceptionHandler(InvalidSettingsException.class)
    public ResponseEntity<ApiError> invalidSettings(InvalidSettingsException e) {
        return error(HttpStatus.BAD_REQUEST, "Neteisingi nustatymai", e.errors());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiError> badFormat(Exception e) {
        return error(HttpStatus.BAD_REQUEST, "Netinkamas užklausos formatas", List.of());
    }

    @ExceptionHandler(EvaluationNotFoundException.class)
    public ResponseEntity<ApiError> notFound(EvaluationNotFoundException e) {
        return error(HttpStatus.NOT_FOUND, e.getMessage(), List.of());
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ApiError> unauthorized(UnauthorizedException e) {
        return error(HttpStatus.UNAUTHORIZED, e.getMessage(), List.of());
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ApiError> forbidden(ForbiddenException e) {
        return error(HttpStatus.FORBIDDEN, e.getMessage(), List.of());
    }

    private static ResponseEntity<ApiError> error(HttpStatus status, String message, List<String> details) {
        return ResponseEntity.status(status).body(new ApiError(message, details));
    }
}
