package app;

import exceptions.HospitalException;
import login.FileSave;
import management.Hospital;
import people.Administrator;

import java.io.IOException;
import java.io.File;
import java.util.Arrays;
import java.util.NoSuchElementException;

public class Main {
    public static void main(String[] args) {
        try {
            System.out.println("Hospital Management System");
            ConsoleInput input = new ConsoleInput();
            FileSave file = new FileSave(new File("data", "hospital.bin"));
            Hospital hospital;
            if (file.isFirstSetup()) {
                hospital = firstAdminSignup(input, file);
                if (hospital == null) return;
            } else {
                hospital = file.load();
            }
            new HospitalMenu(hospital, file, input).run();
        } catch (NoSuchElementException e) {
            System.out.println("\nInput ended. Previously saved changes are kept.");
        } catch (IOException e) {
            System.err.println("Storage error: " + e.getMessage());
            System.err.println("Application stopped. Check the data folder before restarting.");
        }
    }

    private static Hospital firstAdminSignup(ConsoleInput input, FileSave file) throws IOException {
        System.out.println("\nManage appointments, admissions, staff and billing in one workplace");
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
                Administrator administrator = new Administrator(hospital.nextID("Administrator"), name);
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
