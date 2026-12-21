package management.records;

import java.time.*;
import java.math.BigDecimal;
import java.util.*;
import static storage.Checks.*;
import storage.StoreItem;
import people.*;
import exceptions.*;

public final class Appointment extends StoreItem {
    private static final long serialVersionUID = 1L;
    private final Patient patient;
    private final Doctor doctor;
    private LocalDateTime start;
    private final int durationMinutes;
    private final String reason;
    private final BigDecimal consultationRate;

    public Appointment(String id, Patient patient, Doctor doctor, LocalDateTime start, int durationMinutes, String reason) throws AppointmentConflictException {
        super(id);
        this.patient = Objects.requireNonNull(patient);
        this.doctor = Objects.requireNonNull(doctor);
        this.start = Objects.requireNonNull(start);
        this.durationMinutes = positive(durationMinutes);
        this.reason = text(reason, "reason");
        consultationRate = doctor.getConsultationFee();
        validateSlot(start);
        if (doctor.getAppointments().stream().anyMatch(a -> a.getID().equals(id.strip()))
                || patient.getAppointments().stream().anyMatch(a -> a.getID().equals(id.strip())))
            throw new AppointmentConflictException("Duplicate appointment ID");
        doctor.addAppointment(this);
        patient.addAppointment(this);
    }

    public Patient getPatient() { return patient; }
    public Doctor getDoctor() { return doctor; }
    public LocalDateTime getStart() { return start; }
    public int getDurationMinutes() { return durationMinutes; }
    public BigDecimal getConsultationRate() { return consultationRate; }
    public String getReason() { return reason; }

    public enum Status { SCHEDULED, COMPLETED, CANCELLED }
    private Status status = Status.SCHEDULED;

    public Status getStatus() { return status; }
    public LocalDateTime getEndTime() { return start.plusMinutes(durationMinutes); }
    public boolean isUpcoming() { return status == Status.SCHEDULED && start.isAfter(LocalDateTime.now()); }

    public boolean overlaps(LocalDateTime from, LocalDateTime to) {
        return status != Status.CANCELLED && start.isBefore(to) && from.isBefore(getEndTime());
    }

    private void validateSlot(LocalDateTime time) throws AppointmentConflictException {
        if (!time.isAfter(LocalDateTime.now()) || !doctor.isActive())
            throw new AppointmentConflictException("Choose a future time and an active doctor");
        LocalDateTime end = time.plusMinutes(durationMinutes);
        for (Appointment other : doctor.getAppointments())
            if (other != this && other.overlaps(time, end))
                throw new AppointmentConflictException("Doctor already booked");
        for (Appointment other : patient.getAppointments())
            if (other != this && other.overlaps(time, end))
                throw new AppointmentConflictException("Patient already booked");
    }

    private void requireScheduled() {
        if (status != Status.SCHEDULED) throw new IllegalStateException("Appointment already closed");
    }

    public void reschedule(LocalDateTime time) throws AppointmentConflictException {
        requireScheduled();
        validateSlot(time);
        start = time;
    }

    public void cancel() {
        requireScheduled();
        status = Status.CANCELLED;
    }

    public void complete() {
        requireScheduled();
        if (isUpcoming()) throw new IllegalStateException("Visit has not started");
        status = Status.COMPLETED;
    }

    @Override
    public String getSummary() {
        return getID() + " " + start + " " + doctor.getName() + " " + status;
    }
}
