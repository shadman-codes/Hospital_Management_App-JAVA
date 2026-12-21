package storage;

import java.io.Serializable;
import java.time.*;
import static storage.Checks.*;

public abstract class StoreItem implements interfaces.Record, Serializable {
    private static final long serialVersionUID = 1L;
    private final String id;

    protected StoreItem(String id) {
        this.id = text(id, "id");
    }

    public String getID() { return id; }

    private final LocalDateTime createdAt = LocalDateTime.now();

    @Override
    public LocalDateTime getCreatedAt() { return createdAt; }

    @Override
    public abstract String getSummary();
}
