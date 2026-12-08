package br.com.all.zip.domain.viaCep;

public class ViaCepUnavailableException extends RuntimeException {
    public ViaCepUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
