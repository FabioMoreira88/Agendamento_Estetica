package com.agendamentoestetica.shared;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PhoneFormatTests {

    @ParameterizedTest
    @CsvSource({
        "(11) 98765-4321, 11987654321",
        "+55 11 98765-4321, 11987654321",
        "5511987654321, 11987654321",
        "(55) 99123-4567, 55991234567",
        "+351 912 345 678, +351912345678",
        "0800 777 1234, 08007771234",
        "4004-1234, 40041234",
        "' ', ",
    })
    void keepsOnlyTheNumbers(String typed, String stored) {
        assertThat(PhoneFormat.normalize(typed)).isEqualTo(stored);
    }
}
