package br.com.all.zip.application.state.port.in;

import br.com.all.zip.domain.states.State;

import java.util.List;

public interface ListStatesUseCase {
    List<State> list();
}
