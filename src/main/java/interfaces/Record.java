package interfaces;

import java.time.LocalDateTime;

public interface Record extends ID {
        LocalDateTime getCreatedAt();
        String getSummary();
}

