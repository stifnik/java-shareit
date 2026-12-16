package ru.practicum.shareit;

import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.validation.ValidationAutoConfiguration;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;
import ru.practicum.shareit.booking.dto.BookingCreateDto;
import ru.practicum.shareit.item.dto.ItemCreateDto;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@JsonTest
@ImportAutoConfiguration(ValidationAutoConfiguration.class)
class GatewayDtoJsonTest {
    @Autowired
    private JacksonTester<BookingCreateDto> bookingJson;
    @Autowired
    private JacksonTester<ItemCreateDto> itemJson;
    @Autowired
    private Validator validator;

    @Test
    void deserializesLocalBookingDatesAndExcludesValidationPropertyFromJson() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(1).withHour(9).withMinute(30).withSecond(15).withNano(0);
        LocalDateTime end = start.plusHours(1);
        BookingCreateDto parsed = bookingJson.parseObject("{\"itemId\":8,\"start\":\"%s\",\"end\":\"%s\"}".formatted(start, end));

        assertThat(parsed.getItemId()).isEqualTo(8L);
        assertThat(parsed.getStart()).isEqualTo(start);
        assertThat(parsed.getEnd()).isEqualTo(end);
        assertThat(validator.validate(parsed)).isEmpty();
        assertThat(bookingJson.write(parsed)).hasJsonPathStringValue("$.start")
                .extractingJsonPathStringValue("$.start").isEqualTo(start.toString());
        assertThat(bookingJson.write(parsed)).doesNotHaveJsonPath("$.endAfterStart");
    }

    @Test
    void readsAvailabilityAsTextFromPostman() throws Exception {
        ItemCreateDto item = itemJson.parseObject("{\"available\":\"true\",\"requestId\":12}");

        assertThat(item.getAvailable()).isTrue();
        assertThat(item.getRequestId()).isEqualTo(12L);
    }

    @Test
    void requestIdIsOptionalAndCanBeDeserializedWhenProvided() throws Exception {
        ItemCreateDto linked = itemJson.parseObject("{\"id\":99,\"name\":\"Drill\",\"description\":\"Cordless\",\"available\":true,\"requestId\":12}");
        ItemCreateDto standalone = itemJson.parseObject("{\"name\":\"Drill\",\"description\":\"Cordless\",\"available\":false}");

        assertThat(linked.getRequestId()).isEqualTo(12L);
        assertThat(itemJson.write(linked)).doesNotHaveJsonPath("$.id");
        assertThat(standalone.getRequestId()).isNull();
        assertThat(validator.validate(standalone)).isEmpty();
    }
}
