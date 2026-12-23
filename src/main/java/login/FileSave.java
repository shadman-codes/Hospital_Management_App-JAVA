package login;

import management.Hospital;
import java.io.*;
import people.Doctor;

public final class FileSave {
    private final File file;
    private final File backup;

    public FileSave(File file) {
        this.file = file.getAbsoluteFile();
        backup = new File(this.file.getParentFile(), file.getName() + ".bak");
    }

    public void save(Hospital hospital) throws IOException {
        if (hospital == null) throw new IllegalArgumentException("Hospital required");
        File folder = file.getParentFile();
        if (!folder.isDirectory() && !folder.mkdirs()) throw new IOException("Cannot create demo folder");
        File draft = new File(folder, file.getName() + ".new");
        try {
            try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(draft))) {
                out.writeObject(hospital);
            }
            Hospital restored = readHospital(draft);
            for (Doctor doctor : hospital.getDoctors()) {
                Doctor copy = (Doctor) restored.findPerson(doctor.getID());
                if (doctor.getAppointments().size() != copy.getAppointments().size())
                    throw new IOException("Incomplete appointment data. The previous save was kept.");
            }
            if (file.exists()) {
                if (backup.exists() && !backup.delete()) throw new IOException("Cannot update backup");
                if (!file.renameTo(backup)) throw new IOException("Cannot back up the previous save");
            }
            if (!draft.renameTo(file)) {
                if (backup.exists() && !backup.renameTo(file))
                    throw new IOException("Save failed. Restore the .bak file before restarting.");
                throw new IOException("Could not save changes");
            }
            new File(folder, file.getName() + ".initialized").createNewFile();
        } finally {
            if (draft.exists()) draft.delete();
        }
    }

    private Hospital readHospital(File source) throws IOException {
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(source))) {
            Object saved = in.readObject();
            if (saved instanceof Hospital hospital) return hospital;
            throw new IOException("Expected hospital data");
        } catch (ClassNotFoundException e) {
            throw new IOException("Incompatible hospital data");
        }
    }

    public Hospital load() throws IOException {
        if (!file.isFile()) throw new IOException("Hospital data is missing. Restore the saved file.");
        return readHospital(file);
    }

    public String writeReport(String content, boolean receipt) throws IOException {
        String prefix = receipt ? "receipt-" : "summary-";
        File folder = file.getParentFile();
        int number = 1;
        File report = new File(folder, prefix + number + ".txt");
        while (!report.createNewFile()) {
            number++;
            report = new File(folder, prefix + number + ".txt");
        }
        FileWriter writer = new FileWriter(report);
        try {
            writer.write(content);
        } finally {
            writer.close();
        }
        return report.getAbsolutePath();
    }

    public boolean isFirstSetup() {
        File marker = new File(file.getParentFile(), file.getName() + ".initialized");
        return !file.exists() && !marker.exists() && !backup.exists();
    }

    public void saveFirst(Hospital hospital) throws IOException {
        if (!isFirstSetup()) throw new IOException("Hospital files already exist. Restart to load them.");
        save(hospital);
    }
}
