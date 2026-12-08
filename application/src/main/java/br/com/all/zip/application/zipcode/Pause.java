package br.com.all.zip.application.zipcode;

/**
 * Espera entre chamadas ao ViaCEP, para não sobrecarregar o serviço público.
 */
@FunctionalInterface
public interface Pause {
    void await();
}
