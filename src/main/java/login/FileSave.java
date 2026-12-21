package login;

import management.Hospital;
import java.io.*;
import java.nio.file.*;

public final class FileSave {
    private final Path file;

    public FileSave(Path file) {
        this.file = file.toAbsolutePath();
    }

    public void save(Hospital hospital) throws IOException {
        if (hospital == null) throw new IllegalArgumentException("Hospital required");
        Files.createDirectories(file.getParent());
        Path temp = Files.createTempFile(file.getParent(), "hospital-", ".tmp");
        try {
            try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(temp))) {
                out.writeObject(hospital);
            }
            try {
                new FileSave(temp).load();
            } catch (IOException e) {
                throw new IOException("The new save could not be reopened. The last saved data was kept. This change was not saved.", e);
            }
            File marker = new File(file.toFile().getParentFile(), file.getFileName() + ".initialized");
            boolean newMarker = marker.createNewFile();
            try {
                Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                if (newMarker) marker.delete();
                throw e;
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    public Hospital load() throws IOException {
        File marker = new File(file.toFile().getParentFile(), file.getFileName() + ".initialized");
        if (marker.exists() && !file.toFile().exists())
            throw new IOException("Hospital data is missing. Restore the saved file before opening this hospital.");
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(file))) {
            in.setObjectInputFilter(ObjectInputFilter.Config.createFilter(
                    "maxdepth=100;maxrefs=100000;maxbytes=20000000;maxarray=100000;"
                    + "people.*;management.**;storage.*;login.*;java.lang.*;java.util.*;"
                    + "java.math.*;java.time.*;!*"));
            if (in.readObject() instanceof Hospital hospital) return hospital;
            throw new InvalidObjectException("Expected hospital data");
        } catch (ClassNotFoundException e) {
            throw new IOException("Incompatible save file", e);
        }
    }

    public String writeReport(String content, boolean receipt) throws IOException {
        String prefix = receipt ? "receipt-" : "summary-";
        File folder = file.toFile().getParentFile();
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
        File data = file.toFile();
        String[] names = data.getParentFile().list();
        if (names == null) return false;
        for (String name : names) {
            if (name.equalsIgnoreCase(data.getName()) || name.equalsIgnoreCase(data.getName() + ".initialized"))
                return false;
        }
        return true;
    }

    public void saveFirst(Hospital hospital) throws IOException {
        if (!isFirstSetup()) throw new IOException("Hospital files already exist. Restart to load them.");
        save(hospital);
    }
}
