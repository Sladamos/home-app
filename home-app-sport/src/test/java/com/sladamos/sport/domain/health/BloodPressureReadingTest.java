package com.sladamos.sport.domain.health;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class BloodPressureReadingTest {

    @Test
    void keepsAReadingWithOrWithoutThePulse() {
        BloodPressureReading reading = new BloodPressureReading(128, 82, Optional.of(64));

        assertThat(reading.pulse()).contains(64);
        assertThat(new BloodPressureReading(128, 82, Optional.empty()).pulse()).isEmpty();
        assertThat(new BloodPressureReading(128, 82, null).pulse()).isEmpty();
    }

    @Test
    void refusesADiastolicPressureNotBelowTheSystolic() {
        assertThatThrownBy(() -> new BloodPressureReading(120, 120, Optional.empty()))
                .isInstanceOf(InvalidSportValueException.class)
                .hasMessage("sport.validation.diastolic");
        assertThat(new BloodPressureReading(120, 119, Optional.empty()).diastolic())
                .isEqualTo(119);
    }

    @Test
    void keepsTheLimitsOfEveryPart() {
        assertThatThrownBy(() -> new BloodPressureReading(49, 40, Optional.empty()))
                .hasMessage("sport.validation.systolic");
        assertThatThrownBy(() -> new BloodPressureReading(120, 29, Optional.empty()))
                .hasMessage("sport.validation.diastolic");
        assertThatThrownBy(() -> new BloodPressureReading(120, 80, Optional.of(251)))
                .hasMessage("sport.validation.pulse");
        assertThat(new BloodPressureReading(50, 30, Optional.of(25)).systolic()).isEqualTo(50);
        assertThat(new BloodPressureReading(300, 200, Optional.of(250)).pulse()).contains(250);
    }
}
