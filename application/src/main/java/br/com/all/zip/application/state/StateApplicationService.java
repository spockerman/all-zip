package br.com.all.zip.application.state;

import br.com.all.zip.application.state.port.in.FindStateUseCase;
import br.com.all.zip.application.state.port.in.ListStatesUseCase;
import br.com.all.zip.domain.exception.StateNotFoundException;
import br.com.all.zip.domain.states.State;
import br.com.all.zip.domain.states.StateRepository;

import java.util.List;

public class StateApplicationService implements ListStatesUseCase, FindStateUseCase {

    private final StateRepository repository;

    public StateApplicationService(StateRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<State> list() {
        return repository.findAll();
    }

    @Override
    public State find(Integer id) {
        return repository.findById(id).orElseThrow(() -> new StateNotFoundException(id));
    }
}
