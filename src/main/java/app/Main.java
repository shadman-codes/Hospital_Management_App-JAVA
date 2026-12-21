package app;

import exceptions.HospitalException;
import login.FileSave;
import management.Hospital;
import people.Administrator;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.*;
import java.util.Arrays;
import java.util.NoSuchElementException;

public class Main {
    public static void main(String[] args) {
        Path directory = Path.of("data");
        try {
            Files.createDirectories(directory);
            try (FileChannel channel = FileChannel.open(directory.resolve("hospital.lock"),
                    StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                 FileLock lock = channel.tryLock()) {
                if (lock == null) {
                    System.out.println("Hospital is already open in another application window.");
                    return;
                }

                ConsoleInput input = new ConsoleInput();
                FileSave file = new FileSave(directory.resolve("hospital.bin"));
                Hospital hospital;
                try {
                    hospital = file.load();
                } catch (NoSuchFileException e) {
                    if (!file.isFirstSetup()) throw e;
                    hospital = firstAdminSignup(input, file);
                    if (hospital == null) return;
                }

                new HospitalMenu(hospital, file, input).run();
            }
        } catch (NoSuchElementException e) {
            System.out.println("\nInput ended. Previously saved changes are kept.");
        } catch (IOException e) {
            System.err.println("Storage error: " + e.getMessage());
            System.err.println("Application stopped. Check the data folder before restarting.");
        }
    }

    private static Hospital firstAdminSignup(ConsoleInput input, FileSave file) throws IOException {
        System.out.println("Hospital");
        while (true) {
            try {
                int choice = HospitalMenu.accountChoice(input);
                if (choice == 0) return null;
                if (choice != 4) {
                    System.out.println("The hospital owner must sign up first using option 4.");
                    continue;
                }
                String name = input.line("Administrator name (blank to cancel): ");
                if (name.isBlank()) continue;
                String email = input.text("Email: ");
                Hospital hospital = new Hospital("H1");
                Administrator administrator = new Administrator(hospital.nextID(Administrator.class), name);
                administrator.setEmail(email);
                char[] password = input.newPassword();
                try {
                    hospital.initialize(administrator, password);
                } finally {
                    Arrays.fill(password, '\0');
                }
                file.saveFirst(hospital);
                System.out.println("Administrator ID: " + administrator.getID());
                System.out.println("Sign in to add your hospital.");
                return hospital;
            } catch (IllegalArgumentException | HospitalException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }
}
