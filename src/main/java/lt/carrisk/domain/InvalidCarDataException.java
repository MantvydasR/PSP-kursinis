package lt.carrisk.domain;

import java.util.List;

public class InvalidCarDataException extends RuntimeException {

    private final List<String> errors;

    public InvalidCarDataException(List<String> errors) {
        super(String.join("; ", errors));
        this.errors = List.copyOf(errors);
    }

    public List<String> errors() {
        return errors;
    }
}