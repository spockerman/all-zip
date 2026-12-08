package br.com.all.zip.application.state.port.in;

import br.com.all.zip.domain.states.State;

public interface FindStateUseCase {
    State find(Integer id);
}
