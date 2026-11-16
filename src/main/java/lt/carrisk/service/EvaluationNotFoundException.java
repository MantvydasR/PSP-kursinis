package lt.carrisk.service;

public class EvaluationNotFoundException extends RuntimeException {
    public EvaluationNotFoundException(long id) {
        super("Vertinimas #" + id + " nerastas");
    }
}