package br.com.all.zip.application.state;

import br.com.all.zip.domain.exception.StateNotFoundException;
import br.com.all.zip.domain.states.State;
import br.com.all.zip.domain.states.StateRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StateApplicationServiceTest {

    private final State sp = new State(26, "São Paulo", "SP", "35");

    private final StateApplicationService service = new StateApplicationService(new StateRepository() {
        public List<State> findAll() { return List.of(sp); }
        public Optional<State> findById(Integer id) { return id == 26 ? Optional.of(sp) : Optional.empty(); }
    });

    @Test
    void listsAndFindsStates() {
        assertThat(service.list()).containsExactly(sp);
        assertThat(service.find(26)).isEqualTo(sp);
        assertThatThrownBy(() -> service.find(1)).isInstanceOf(StateNotFoundException.class);
    }
}
