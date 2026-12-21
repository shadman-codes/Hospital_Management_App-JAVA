package management;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import interfaces.ID;
import static storage.Checks.*;
import people.*;
import exceptions.*;

public final class Admission implements ID, Serializable {
    private static final long serialVersionUID = 1L;
    private final String id;
    private final Patient patient;
    private final Doctor doctor;
    private final Room room;
    private final LocalDateTime admissionDate;

    public Admission(String id, Patient patient, Doctor doctor, Room room, LocalDateTime admissionDate) throws RoomUnavailableException {
        this.id = text(id, "id");
        this.patient = Objects.requireNonNull(patient);
        this.doctor = Objects.requireNonNull(doctor);
        this.room = Objects.requireNonNull(room);
        this.admissionDate = Objects.requireNonNull(admissionDate);
        if (admissionDate.isAfter(LocalDateTime.now()) || !doctor.isActive())
            throw new IllegalArgumentException("Invalid date or inactive doctor");
        if (!room.isAvailable()) throw new RoomUnavailableException("No beds available");
        for (Admission old : patient.getAdmissionHistory()) {
            if (old.isActive() || old.getDischargeDate().isAfter(admissionDate) || old.id.equals(this.id))
                throw new IllegalStateException("Duplicate or overlapping admission");
        }
        dailyRoomRate = room.getDailyCharge();
        consultationRate = doctor.getConsultationFee();
        patient.addAdmission(this);
        room.occupy(this);
    }

    public String getID() { return id; }
    public Patient getPatient() { return patient; }
    public Doctor getDoctor() { return doctor; }
    public Room getRoom() { return room; }
    public LocalDateTime getAdmissionDate() { return admissionDate; }

    private final BigDecimal dailyRoomRate;
    private final BigDecimal consultationRate;
    private LocalDateTime dischargeDate;

    public LocalDateTime getDischargeDate() { return dischargeDate; }
    public BigDecimal getConsultationRate() { return consultationRate; }
    public BigDecimal getDailyRoomRate() { return dailyRoomRate; }
    public boolean isActive() { return dischargeDate == null; }

    public void discharge(LocalDateTime when) {
        if (!isActive()) throw new IllegalStateException("Already discharged");
        if (when.isBefore(admissionDate) || when.isAfter(LocalDateTime.now()))
            throw new IllegalArgumentException("Invalid discharge date");
        dischargeDate = when;
        room.release(this);
    }

    public long calculateStayDuration() {
        LocalDateTime end = isActive() ? LocalDateTime.now() : dischargeDate;
        Duration stay = Duration.between(admissionDate, end);
        long days = stay.toDays();
        return Math.max(1, days + (stay.minusDays(days).isZero() ? 0 : 1));
    }

    public BigDecimal calculateRoomCharge() {
        return dailyRoomRate.multiply(BigDecimal.valueOf(calculateStayDuration()));
    }
}
