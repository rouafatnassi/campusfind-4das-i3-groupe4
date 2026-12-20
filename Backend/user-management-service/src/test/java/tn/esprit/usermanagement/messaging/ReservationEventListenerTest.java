package tn.esprit.usermanagement.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

@ExtendWith(OutputCaptureExtension.class)
class ReservationEventListenerTest {

    private final ReservationEventListener listener = new ReservationEventListener(new ObjectMapper());

    @Test
    void logsReservationTypeAndIdWithoutLoggingStudentData(CapturedOutput output) {
        listener.receive("""
                {
                  "eventType": "reservation.confirmed",
                  "reservationId": 42,
                  "studentId": "student-private"
                }
                """);

        assertThat(output)
                .contains("reservation.confirmed")
                .contains("reservationId=42")
                .doesNotContain("student-private");
    }

    @Test
    void rejectsMalformedReservationEvent() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> listener.receive("{\"eventType\":\"reservation.cancelled\"}"))
                .withMessageContaining("eventType and reservationId");
    }
}
