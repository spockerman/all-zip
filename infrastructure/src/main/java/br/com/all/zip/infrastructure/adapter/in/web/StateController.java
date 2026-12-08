package br.com.all.zip.infrastructure.adapter.in.web;

import br.com.all.zip.application.state.port.in.FindStateUseCase;
import br.com.all.zip.application.state.port.in.ListStatesUseCase;
import br.com.all.zip.domain.states.State;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/states")
public class StateController {

    private final ListStatesUseCase listStates;
    private final FindStateUseCase findState;

    public StateController(ListStatesUseCase listStates, FindStateUseCase findState) {
        this.listStates = listStates;
        this.findState = findState;
    }

    @GetMapping
    public List<StateResponse> list() {
        return listStates.list().stream().map(StateResponse::from).toList();
    }

    @GetMapping("/{id}")
    public StateResponse find(@PathVariable Integer id) {
        return StateResponse.from(findState.find(id));
    }

    public record StateResponse(Integer id, String ibgeCode, String initials, String name) {
        static StateResponse from(State s) {
            return new StateResponse(s.id(), s.ibgeCode(), s.initials(), s.name());
        }
    }
}
