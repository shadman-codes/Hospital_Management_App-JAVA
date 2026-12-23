package storage;

import java.io.Serializable;
import java.time.*;
import storage.Checks;

public abstract class StoreItem implements interfaces.Record, Serializable {
    private final String id;
    protected StoreItem(String id) {
        this.id = Checks.text(id, "id");
    }

    public String getID() { return id; }

    private final LocalDateTime createdAt = LocalDateTime.now();

    @Override
    public LocalDateTime getCreatedAt() { return createdAt; }

    @Override
    public abstract String getSummary();
}
