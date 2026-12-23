package people;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import storage.Checks;
import management.records.Appointment;

public class Doctor extends Staff {
    private String specialization;
    private BigDecimal consultationFee;

    public Doctor(String id, String name, String specialization, BigDecimal consultationFee) {
        super(id, name);
        this.specialization = Checks.text(specialization, "specialization");
        this.consultationFee = Checks.money(consultationFee);
    }

    public String getSpecialization() { return specialization; }
    public BigDecimal getConsultationFee() { return consultationFee; }

    @Override
    public String getRole() { return "Doctor"; }

    private transient ArrayList<Appointment> appointments = new ArrayList<>();

    private void readObject(java.io.ObjectInputStream input) throws java.io.IOException, ClassNotFoundException {
        input.defaultReadObject();
        appointments = new ArrayList<>();
    }

    public List<Appointment> getAppointments() { return List.copyOf(appointments); }

    public void addAppointment(Appointment appointment) {
        if (appointment.getDoctor() != this || appointments.contains(appointment))
            throw new IllegalArgumentException("Incorrect or duplicate appointment");
        appointments.add(appointment);
    }

    public void setSpecialization(String value) { specialization = Checks.text(value, "specialization"); }
    public void setConsultationFee(BigDecimal fee) { consultationFee = Checks.money(fee); }

    public boolean isAvailable(LocalDateTime time) { return isAvailable(time, 30); }

    public boolean isAvailable(LocalDateTime time, int minutes) {
        LocalDateTime end = time.plusMinutes(Checks.positive(minutes));
        if (!isActive() || !time.isAfter(LocalDateTime.now())) return false;
        for (Appointment visit : appointments) {
            if (visit.overlaps(time, end)) return false;
        }
        return true;
    }
}
