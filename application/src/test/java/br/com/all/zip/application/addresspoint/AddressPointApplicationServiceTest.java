package br.com.all.zip.application.addresspoint;

import br.com.all.zip.domain.AddressPoint.AddressPoint;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

class AddressPointApplicationServiceTest {

    @Test
    void savesAddressPoint() {
        var saved = new ArrayList<AddressPoint>();
        var now = new Date();
        new AddressPointApplicationService(saved::add).save(
                AddressPoint.with(null, 44276, "120", null, null, "06010-010", "-23.5", "-46.7", now, now));
        assertThat(saved).hasSize(1);
    }
}
