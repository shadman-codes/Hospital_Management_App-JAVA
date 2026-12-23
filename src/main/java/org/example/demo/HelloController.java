package org.example.demo;

import exceptions.HospitalException;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Window;
import login.FileSave;
import management.*;
import management.billings.*;
import management.records.*;
import people.*;
import services.HospitalService;
import services.AuthService;
import login.AccountRequest;

import java.io.IOException;
import java.math.BigDecimal;
import java.io.File;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;

import org.example.demo.FormDialog.Action;

public class HelloController {
    public HelloController() {}

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm");

    @FXML private BorderPane root;
    @FXML private StackPane screen;

    private FileSave file;
    private Hospital hospital;
    private HospitalService service;
    private AuthService auth;
    private Person current;
    private String currentPage;
    private BorderPane workspace;
    private VBox page;
    private Label status;
    private final ArrayList<Button> navigation = new ArrayList<>();

    public void open(File directory) {
        try {
            file = new FileSave(new File(directory, "hospital.bin"));
            if (!file.isFirstSetup()) {
                hospital = file.load();
                auth = new AuthService(hospital);
                service = new HospitalService(hospital, auth);
            }
            landingScreen("");
        } catch (Exception e) {
            VBox error = new VBox(14, label("Unable to open hospital", "title"),
                    label(message(e), "error-text"),
                    label("Your data was left unchanged. Close the application and check the data folder.", "muted"),
                    action("Close", "close-app", Platform::exit, true));
            error.setAlignment(Pos.CENTER);
            error.setPadding(new Insets(30));
            screen.getChildren().setAll(error);
        }
    }

    private Label label(String text, String style) {
        Label value = new Label(text);
        if (style != null) value.getStyleClass().add(style);
        value.setWrapText(true);
        return value;
    }

    private Button action(String title, String id, Action handler, boolean primary) {
        Button button = new Button(title);
        button.setId(id);
        if (primary) button.getStyleClass().add("primary-button");
        button.setOnAction(e -> run(handler));
        return button;
    }

    private void run(Action handler) {
        try {
            handler.run();
        } catch (IOException e) {
            alert(Alert.AlertType.ERROR, "Storage error",
                    message(e) + "\nThe application will close. The previous saved file will be preserved where possible.");
            Platform.exit();
        } catch (Exception e) {
            alert(Alert.AlertType.WARNING, "Unable to complete action", message(e));
        }
    }

    private String message(Exception e) {
        return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
    }

    private Window window() {
        return root.getScene().getWindow();
    }

    private void alert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.initOwner(window());
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private boolean confirm(String title, String text) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, text, ButtonType.OK, ButtonType.CANCEL);
        alert.initOwner(window());
        alert.setTitle(title);
        alert.setHeaderText(title);
        return alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    private FormDialog form(String title) {
        return new FormDialog(window(), title);
    }

    private VBox labeled(String caption, Control input) {
        Label label = label(caption, "field-label");
        label.setLabelFor(input);
        input.setMaxWidth(Double.MAX_VALUE);
        return new VBox(6, label, input);
    }

    private TextField textField(String id, String prompt) {
        TextField field = new TextField();
        field.setId(id);
        field.setPromptText(prompt);
        return field;
    }

    private PasswordField passwordField(String id, String prompt) {
        PasswordField field = new PasswordField();
        field.setId(id);
        field.setPromptText(prompt);
        return field;
    }

    private String pendingPage = "overview";

    private void openService(String target) {
        if (hospital == null || hospital.needsHospital()) {
            loginScreen("", "The first administrator must finish hospital setup before you can use this service.");
            return;
        }
        pendingPage = target;
        loginScreen("", "Sign in or choose Sign up as a patient to continue.");
    }

    private void landingScreen(String notice) {
        pendingPage = "overview";

        Label plus = new Label("+");
        plus.setId("landing-plus");
        plus.getStyleClass().add("landing-plus");

        String titleText = hospital == null ? "Hospital Management System" : hospital.getName();
        Label title = label(titleText, "landing-title");
        title.setAlignment(Pos.CENTER);

        Label subtitle = label("Find a doctor, book a visit or order medicine.", "landing-subtitle");
        subtitle.setAlignment(Pos.CENTER);

        Label note = label(notice, "landing-subtitle");
        note.setManaged(!notice.isEmpty());
        note.setVisible(!notice.isEmpty());

        Button browseBtn = new Button("Browse");
        browseBtn.setId("landing-browse");
        browseBtn.getStyleClass().add("landing-secondary-btn");
        browseBtn.setOnAction(e -> run(() -> browseScreen()));

        Button signInBtn = new Button("Sign in");
        signInBtn.setId("landing-sign-in");
        signInBtn.getStyleClass().add("landing-primary-btn");
        signInBtn.setOnAction(e -> loginScreen("", ""));

        HBox buttons = new HBox(18, browseBtn, signInBtn);
        buttons.setAlignment(Pos.CENTER);

        VBox center = new VBox(20, plus, title, subtitle, note, buttons);
        center.setAlignment(Pos.CENTER);
        center.getStyleClass().add("landing-stage");

        screen.getChildren().setAll(center);
    }


    private void browseScreen() {
        Label brand = label(hospital == null ? "Hospital" : hospital.getName(), "section-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button backBtn = action("Back", "browse-back", () -> landingScreen(""), false);
        Button signInBtn = action("Sign in", "browse-sign-in", () -> loginScreen("", ""), true);
        HBox top = new HBox(10, brand, spacer, backBtn, signInBtn);
        top.setAlignment(Pos.CENTER_LEFT);
        top.getStyleClass().add("topbar");

        Label heading = label("Browse services", "title");
        Label hint = label(
                "Choose a service, then sign in or register as a patient.",
                "muted");
        hint.setAlignment(Pos.CENTER);

        VBox doctorsCard = browseOptionCard(
                "Find a doctor",
                "View active doctors, specialties and consultation fees.",
                "Open doctors", "browse-doctors", "doctors");

        VBox medicinesCard = browseOptionCard(
                "Order medicines",
                "Check prices and order from the medicine catalogue.",
                "Open medicines", "browse-medicines", "medicines");

        VBox appointmentCard = browseOptionCard(
                "Book a visit",
                "Pick a doctor, date and time for your visit.",
                "Book visit", "browse-appointment", "appointments");

        HBox cards = new HBox(18, doctorsCard, medicinesCard, appointmentCard);
        cards.setAlignment(Pos.CENTER);

        VBox content = new VBox(20, heading, hint, cards);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(40));

        BorderPane layout = new BorderPane();
        layout.setTop(top);
        layout.setCenter(content);
        screen.getChildren().setAll(layout);
    }


    private VBox browseOptionCard(String title, String description, String buttonText,
                                  String buttonId, String targetPage) {
        Label cardTitle = label(title, "section-title");
        Label cardCopy = label(description, "muted");
        cardCopy.setMaxWidth(240);

        Button openBtn = action(buttonText, buttonId, () -> openService(targetPage), true);
        openBtn.setMaxWidth(Double.MAX_VALUE);

        Region push = new Region();
        VBox.setVgrow(push, Priority.ALWAYS);

        VBox card = new VBox(12, cardTitle, cardCopy, push, openBtn);
        card.getStyleClass().add("browse-card");
        card.setPrefWidth(290);
        card.setPrefHeight(200);
        card.setMaxHeight(Region.USE_PREF_SIZE);

        return card;
    }

    private void authLayout(VBox card) {
        Label cross = label("+", "brand-mark");
        HBox logo = new HBox(12, cross, label("Hospital", "brand"));
        logo.setAlignment(Pos.CENTER_LEFT);
        Label title = label("Hospital management\nsystem", "hero-title");
        Label copy = label("Manage appointments, admissions, staff and billing in one workspace.", "hero-copy");
        copy.setMaxWidth(350);
        VBox hero = new VBox(24, logo, title, copy);
        hero.getStyleClass().add("hero");
        hero.setAlignment(Pos.CENTER_LEFT);
        hero.setPrefWidth(420);
        hero.setMinWidth(320);
        card.getStyleClass().add("login-card");
        card.setMaxWidth(465);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        StackPane right = new StackPane(card);
        right.getStyleClass().add("login-stage");
        ScrollPane area = new ScrollPane(right);
        area.setFitToWidth(true);
        area.setFitToHeight(true);
        HBox.setHgrow(area, Priority.ALWAYS);
        HBox container = new HBox(hero, area);
        screen.getChildren().setAll(container);
    }

    private void firstAdminSignup() throws IOException {
        if (hospital != null || !file.isFirstSetup())
            throw new IOException("Hospital data already exists. Restart to load it.");
        FormDialog form = form("Administrator sign-up");
        form.notice("Only the hospital owner should create the first administrator. Later requests need approval.");
        TextField name = form.text("Full name", "setup-admin", "");
        TextField email = form.text("Email", "setup-email", "");
        PasswordField password = form.password("Password (8+ characters)", "setup-password");
        PasswordField repeat = form.password("Confirm password", "setup-repeat");
        form.show("Sign up", () -> {
            Hospital candidate = new Hospital("H1");
            Administrator admin = new Administrator(candidate.nextID("Administrator"), FormDialog.required(name, "Name"));
            admin.setEmail(FormDialog.required(email, "Email"));
            char[] pass = FormDialog.confirmed(password, repeat);
            try {
                candidate.initialize(admin, pass);
            } finally {
                Arrays.fill(pass, '\0');
            }
            file.saveFirst(candidate);
            hospital = candidate;
            auth = new AuthService(hospital);
            service = new HospitalService(hospital, auth);
            loginScreen(admin.getID(), "Account created. Sign in with ID " + admin.getID() + " to add your hospital.");
        });
    }

    private void loginScreen(String id, String notice) {
        if (auth != null) auth.signOut();
        current = null;
        currentPage = null;
        workspace = null;
        page = null;
        status = null;
        navigation.clear();
        TextField field = textField("login-id", "Your numeric ID");
        field.setText(id);
        PasswordField password = passwordField("login-password", "Your password");
        TextField visible = textField("visible-password", "Your password");
        visible.setVisible(false);
        visible.setManaged(false);
        Button toggle = new Button("Show");
        toggle.setId("toggle-password");
        toggle.setOnAction(event -> {
            boolean show = password.isVisible();
            if (show) {
                visible.setText(password.getText());
                password.clear();
            } else {
                password.setText(visible.getText());
                visible.clear();
            }
            visible.setVisible(show);
            visible.setManaged(show);
            password.setVisible(!show);
            password.setManaged(!show);
            toggle.setText(show ? "Hide" : "Show");
        });
        HBox.setHgrow(password, Priority.ALWAYS);
        HBox.setHgrow(visible, Priority.ALWAYS);
        Label note = label(notice, "success-text");
        note.setManaged(!notice.isEmpty());
        Label error = label("", "error-text");
        Button login = new Button("Sign in");
        login.setId("login-submit");
        login.getStyleClass().add("primary-button");
        login.setMaxWidth(Double.MAX_VALUE);
        login.setDefaultButton(true);
        String guidance = "The hospital owner must sign up first using Request administrator access.";
        login.setOnAction(e -> {
            if (hospital == null) {
                password.clear();
                visible.clear();
                error.setText(guidance);
                return;
            }
            char[] pass = (visible.isVisible() ? visible : password).getText().toCharArray();
            visible.clear();
            try {
                current = auth.signIn(FormDialog.required(field, "User ID"), pass);
                password.clear();
                if (hospital.needsHospital()) addHospitalScreen();
                else showWorkspace();
            } catch (Exception ex) {
                auth.signOut();
                current = null;
                error.setText(message(ex));
                password.clear();
            } finally {
                Arrays.fill(pass, '\0');
            }
        });
        Button signup = action("Sign up as a patient", "sign-up", () -> registerPatient(), false);
        Button staff = action("Request staff account", "request-staff", () -> chooseRole(), false);
        Button admin = action("Request administrator access", "request-admin", () -> {
            if (hospital == null) firstAdminSignup();
            else requestForm("Administrator");
        }, false);
        Button track = action("Request status", "request-status", () -> lookup(true), false);
        for (Button b : new Button[]{signup, staff, admin, track}) b.setMaxWidth(Double.MAX_VALUE);
        Button forgotPassword = action("Forgot password?", "forgot-password", () -> passwordHelp(), false);
        Button forgotID = action("Forgot user ID?", "forgot-id", () -> lookup(false), false);
        FlowPane help = new FlowPane(8, 6, forgotPassword, forgotID);
        if (hospital == null) {
            for (Button button : new Button[]{signup, staff, forgotPassword, forgotID}) {
                button.setOnAction(event -> error.setText(guidance));
            }
        } else if (hospital.needsHospital()) {
            for (Button button : new Button[]{signup, staff, admin}) {
                button.setOnAction(event -> error.setText("The first administrator must sign in and add the hospital."));
            }
        }
        String title = hospital == null ? "Hospital" : hospital.getName();
        VBox card = new VBox(10, label(title, "section-title"),
                label("Sign in", "title"), note, labeled("User ID", field),
                new VBox(5, label("Password", "field-label"), new HBox(8, password, visible, toggle)),
                error, login, help, new Separator(), signup, staff, admin, track,
                action("Back to home", "login-home", () -> landingScreen(""), false));
        authLayout(card);
    }

    private boolean admin() { return current instanceof Administrator; }
    private boolean desk() { return admin() || current instanceof Receptionist; }

    private void addHospitalScreen() {
        auth.requireAdministrator();
        TextField name = textField("hospital-name", "Hospital name");
        Label error = label("", "error-text");
        Button add = action("Add hospital", "add-hospital", () -> {
            if (name.getText().isBlank()) {
                error.setText("Enter the hospital name.");
                return;
            }
            hospital.addHospital(auth, name.getText());
            file.save(hospital);
            showWorkspace();
        }, true);
        add.setDefaultButton(true);
        add.setMaxWidth(Double.MAX_VALUE);
        Button logout = action("Sign out", "logout", () -> loginScreen("", ""), false);
        logout.setMaxWidth(Double.MAX_VALUE);
        authLayout(new VBox(12, label("Welcome, " + current.getName(), "section-title"),
                label("Add hospital", "title"),
                label("After adding your hospital, you can create departments, add rooms and register staff.", "muted"),
                labeled("Hospital name", name), error, add, logout));
    }

    private void showWorkspace() {
        workspace = new BorderPane();
        navigation.clear();
        VBox side = new VBox(7);
        side.setPrefWidth(214);
        side.setMinWidth(214);
        side.getStyleClass().add("sidebar");
        HBox logo = new HBox(9, label("+", "brand-mark"), label("Hospital", "brand"));
        logo.setAlignment(Pos.CENTER_LEFT);
        VBox.setMargin(logo, new Insets(0, 0, 13, 0));
        side.getChildren().add(logo);
        nav(side, "overview", "Overview");
        if (admin()) {
            nav(side, "departments", "Departments");
            nav(side, "rooms", "Rooms");
            nav(side, "staff", "Staff management");
            nav(side, "requests", "Account requests");
        }
        if (desk()) {
            nav(side, "patients", "Patients");
            if (!admin()) nav(side, "rooms", "Rooms");
            nav(side, "appointments", "Appointments");
            nav(side, "admissions", "Admissions");
            nav(side, "assignments", "Nurse assignments");
            nav(side, "bills", "Billing & payments");
        } else if (current instanceof Doctor) {
            nav(side, "appointments", "My appointments");
            nav(side, "admissions", "My admissions");
            nav(side, "records", "Medical records");
        } else if (current instanceof Nurse) {
            nav(side, "records", "Assigned patients");
            nav(side, "admissions", "Assigned admissions");
        } else if (current instanceof Patient) {
            nav(side, "doctors", "Browse doctors");
            nav(side, "medicines", "Order medicines");
            nav(side, "appointments", "My appointments");
            nav(side, "admissions", "My admissions");
            nav(side, "records", "My medical record");
            nav(side, "bills", "My bills");
        }
        nav(side, "profile", "My profile");
        Region fill = new Region();
        VBox.setVgrow(fill, Priority.ALWAYS);
        Button logout = action("Sign out", "logout", () -> loginScreen("", ""), false);
        logout.getStyleClass().add("nav-button");
        logout.setMaxWidth(Double.MAX_VALUE);
        side.getChildren().addAll(fill, label(current.getRole() + " · " + current.getID(), "sidebar-footer"), logout);
        ScrollPane sideScroll = new ScrollPane(side);
        sideScroll.setFitToWidth(true);
        sideScroll.setFitToHeight(true);
        sideScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sideScroll.setPrefWidth(214);
        sideScroll.setMinWidth(214);
        workspace.setLeft(sideScroll);

        Label institution = label(hospital.getName(), "section-title");
        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        HBox top = new HBox(13, institution, space, label(current.getName(), "identity"),
                label(current.getRole(), "muted"));
        top.setAlignment(Pos.CENTER_LEFT);
        top.getStyleClass().add("topbar");
        workspace.setTop(top);

        page = new VBox(17);
        page.getStyleClass().add("page");
        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        workspace.setCenter(scroll);

        status = label("Local hospital data · changes saved automatically", "muted");
        HBox footer = new HBox(status);
        footer.getStyleClass().add("statusbar");
        workspace.setBottom(footer);
        screen.getChildren().setAll(workspace);
        String destination = current instanceof Patient ? pendingPage : "overview";
        pendingPage = "overview";
        go(destination);
    }

    private void nav(VBox side, String key, String title) {
        Button button = new Button(title);
        button.setId("nav-" + key);
        button.setMaxWidth(Double.MAX_VALUE);
        button.getStyleClass().add("nav-button");
        button.setOnAction(event -> run(() -> go(key)));
        navigation.add(button);
        side.getChildren().add(button);
    }

    private void go(String key) {
        Button selected = null;
        for (Button button : navigation) {
            if (button.getId().equals("nav-" + key)) selected = button;
        }
        if (selected == null) throw new IllegalStateException("This page is unavailable for your account");
        currentPage = key;
        for (Button button : navigation) button.getStyleClass().remove("nav-selected");
        selected.getStyleClass().add("nav-selected");
        page.getChildren().clear();
        switch (key) {
            case "overview" -> overview();
            case "departments" -> departments();
            case "rooms" -> rooms();
            case "staff" -> staff();
            case "requests" -> requests();
            case "patients" -> patients();
            case "appointments" -> appointments();
            case "admissions" -> admissions();
            case "assignments" -> assignments();
            case "bills" -> bills();
            case "records" -> records();
            case "doctors" -> doctors();
            case "medicines" -> medicines();
            case "profile" -> profile();
            default -> throw new IllegalArgumentException("Unknown page");
        }
    }

    private void heading(String title, String subtitle) {
        page.getChildren().add(new VBox(5, label(title, "title"), label(subtitle, "muted")));
    }

    private void save(String text) throws IOException {
        file.save(hospital);
        status.setText(text);
        status.getStyleClass().setAll("label", "success-text");
        go(currentPage);
    }

    private VBox metric(String name, String value, String extra) {
        VBox box = new VBox(7, label(name, "muted"), label(value, "metric-value"), label(extra, "muted"));
        box.getStyleClass().add("metric");
        box.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private String money(BigDecimal amount) {
        return "BDT " + amount.setScale(2).toPlainString();
    }

    private String date(LocalDateTime value) {
        return value == null ? "—" : value.format(TIME);
    }

    private void overview() {
        heading("Overview", "Welcome, " + current.getName());
        HBox cards = new HBox(13);
        if (desk()) {
            int capacity = 0;
            int occupied = 0;
            for (Room room : allRooms()) {
                capacity += room.getCapacity();
                occupied += room.getActiveAdmissions().size();
            }
            BigDecimal due = totalDue(hospital.getBills());
            cards.getChildren().addAll(metric("Patients", "" + hospital.getPatients().size(), "Registered accounts"),
                    metric("Staff", "" + hospital.getStaffMembers().size(), "All staff roles"),
                    metric("Occupied beds", occupied + " / " + capacity, "Active admissions"),
                    metric("Outstanding", money(due), "Unpaid balance"));
        } else if (current instanceof Patient patient) {
            BigDecimal due = totalDue(visibleBills());
            cards.getChildren().addAll(metric("Appointments", "" + upcomingCount(), "Upcoming"),
                    metric("Admission", patient.isAdmitted() ? "Admitted" : "Outpatient", "Current status"),
                    metric("Balance", money(due), "Outstanding bills"));
        } else {
            cards.getChildren().addAll(metric("Patients", "" + clinicalPatients().size(), "Linked patients"),
                    metric("Admissions", "" + activeStayCount(), "Active"));
            if (current instanceof Doctor) cards.getChildren().add(metric("Appointments",
                    "" + upcomingCount(), "Upcoming"));
        }
        page.getChildren().add(cards);
        if (desk()) page.getChildren().add(label("Available beds excluding maintenance: " + service.freeBeds(), "field-label"));
        if (admin()) page.getChildren().add(action("Export summary (.txt)", "export-summary",
                () -> exportText(service.reportText(), false), false));
        if (desk() || current instanceof Doctor || current instanceof Patient) {
            ArrayList<Appointment> upcoming = new ArrayList<>();
            for (Appointment visit : sortedAppointments()) {
                if (visit.isUpcoming()) upcoming.add(visit);
                if (upcoming.size() == 6) break;
            }
            TablePage<Appointment> table = appointmentTable(upcoming);
            table.table.setPrefHeight(255);
            table.table.setMinHeight(190);
            page.getChildren().addAll(label("Upcoming appointments", "section-title"), table.view);
        }
    }

    private List<Room> allRooms() {
        ArrayList<Room> rooms = new ArrayList<>();
        for (Department department : hospital.getDepartments()) {
            rooms.addAll(department.getRooms());
        }
        return rooms;
    }

    private String departmentName(Staff staff) {
        if (staff instanceof Receptionist) return "—";
        return staff.getDepartment() == null ? "Unassigned" : staff.getDepartment().getName();
    }

    private String departmentOf(Room room) {
        for (Department department : hospital.getDepartments()) {
            if (department.findRoom(room.getID()) == room) return department.getName();
        }
        return "Unassigned";
    }

    private String personName(Person p) { return p.getID() + " · " + p.getName(); }

    private List<Doctor> activeDoctors() {
        ArrayList<Doctor> doctors = new ArrayList<>();
        for (Doctor doctor : hospital.getDoctors()) {
            if (doctor.isActive()) doctors.add(doctor);
        }
        return doctors;
    }

    private List<Appointment> visibleAppointments() {
        if (current instanceof Patient p) return p.getAppointments();
        if (current instanceof Doctor d) return d.getAppointments();
        if (desk()) {
            ArrayList<Appointment> visits = new ArrayList<>();
            for (Patient patient : hospital.getPatients()) visits.addAll(patient.getAppointments());
            return visits;
        }
        return List.of();
    }

    private List<Admission> visibleAdmissions() {
        if (current instanceof Patient p) return p.getAdmissionHistory();
        ArrayList<Admission> result = new ArrayList<>();
        if (current instanceof Nurse nurse) {
            for (Patient patient : nurse.getAssignedPatients()) {
                for (Admission stay : patient.getAdmissionHistory()) {
                    if (stay.isActive()) result.add(stay);
                }
            }
        } else {
            for (Patient patient : hospital.getPatients()) {
                for (Admission stay : patient.getAdmissionHistory()) {
                    if (desk() || stay.getDoctor() == current) result.add(stay);
                }
            }
        }
        return result;
    }

    private BigDecimal totalDue(List<Bill> bills) {
        BigDecimal total = BigDecimal.ZERO;
        for (Bill bill : bills) total = total.add(bill.calculateDueAmount());
        return total;
    }

    private int upcomingCount() {
        int count = 0;
        for (Appointment visit : visibleAppointments()) {
            if (visit.isUpcoming()) count++;
        }
        return count;
    }

    private int activeStayCount() {
        int count = 0;
        for (Admission stay : visibleAdmissions()) {
            if (stay.isActive()) count++;
        }
        return count;
    }

    private List<Appointment> sortedAppointments() {
        ArrayList<Appointment> sorted = new ArrayList<>();
        for (Appointment visit : visibleAppointments()) {
            int position = sorted.size();
            while (position > 0 && sorted.get(position - 1).getStart().isAfter(visit.getStart())) {
                position--;
            }
            sorted.add(position, visit);
        }
        return sorted;
    }

    private List<Bill> visibleBills() {
        if (desk()) return hospital.getBills();
        if (current instanceof Patient p) return service.billsFor(p);
        return List.of();
    }

    private List<Patient> clinicalPatients() {
        if (current instanceof Nurse n) return n.getAssignedPatients();
        if (current instanceof Patient p) return List.of(p);
        if (current instanceof Doctor) return service.patientsFor((Doctor) current);
        return List.of();
    }

    private void departments() {
        heading("Departments", "Manage departments and assign their heads.");
        TablePage<Department> table = new TablePage<>("departments", hospital.getDepartments(), "Search departments");
        table.column("ID", Department::getID).column("Name", Department::getName)
                .column("Head doctor", d -> d.headName())
                .column("Rooms", d -> String.valueOf(d.getRooms().size()))
                .column("Staff", d -> String.valueOf(hospital.getStaffIn(d).size()));
        table.add(action("Add department", "add-department", this::addDepartment, true),
                action("Assign head", "assign-head", () -> assignHead(table.selected()), false));
        page.getChildren().add(table.view);
    }

    private void addDepartment() throws IOException {
        FormDialog form = form("Add department");
        TextField id = form.text("Department ID (00–99)", "department-id", "");
        TextField name = form.text("Department name", "department-name", "");
        form.show(() -> {
            hospital.addDepartment(new Department(FormDialog.required(id, "Department ID"), FormDialog.required(name, "Department name")));
            save("Department added");
        });
    }

    private void assignHead(Department department) throws IOException {
        FormDialog form = form("Assign department head");
        ArrayList<Doctor> members = new ArrayList<>();
        for (Doctor item : activeDoctors()) {
            if (item.getDepartment() == department) members.add(item);
        }
        ComboBox<Doctor> doctor = form.choice("Doctor", "head-doctor",
                members, this::personName);
        form.show(() -> {
            department.assignHead(FormDialog.selected(doctor, "a doctor"));
            save("Department head assigned");
        });
    }

    private void rooms() {
        heading("Rooms", "View room capacity, availability and daily charges.");
        TablePage<Room> table = new TablePage<>("rooms", allRooms(), "Search rooms");
        table.column("ID", Room::getID).column("Room", Room::getRoomNumber)
                .column("Department", this::departmentOf)
                .column("Type", Room::getTypeName)
                .column("Free beds", r -> r.getAvailableBeds() + "/" + r.getCapacity())
                .column("Daily rate", r -> money(r.getDailyCharge()))
                .column("Status", r -> r.isUnderMaintenance() ? "Maintenance" : r.isFull() ? "Full" : "Available");
        table.add(action("Bed map", "bed-map", () -> {
            FlowPane map = new FlowPane(10, 10);
            for (Room room : allRooms()) {
                String state = room.isUnderMaintenance() ? "Maintenance" : room.isFull() ? "Full" : "Available";
                Label tile = label(departmentOf(room) + " / " + room.getRoomNumber() + "   " + state
                        + "   " + room.getAvailableBeds() + "/" + room.getCapacity() + " free", "field-label");
                tile.setStyle("-fx-padding: 10; -fx-background-color: " +
                        (room.isUnderMaintenance() ? "#e4e9ed" : room.isFull() ? "#ffd9d5" : "#cdede0"));
                map.getChildren().add(tile);
            }
            if (map.getChildren().isEmpty()) map.getChildren().add(label("No rooms registered", "muted"));
            go("rooms");
            page.getChildren().add(1, map);
        }, false));
        if (admin()) table.add(action("Add room", "add-room", this::addRoom, true),
                action("Delete room", "delete-room", () -> deleteRoom(table.selected()), false),
                action("Edit room", "edit-room", () -> editRoom(table.selected()), false),
                action("Maintenance status", "room-maintenance", () -> toggleMaintenance(table.selected()), false));
        page.getChildren().add(table.view);
    }

    private void addRoom() throws IOException {
        if (hospital.getDepartments().isEmpty()) throw new IllegalStateException("Add a department first");
        FormDialog form = form("Add room");
        ComboBox<Department> department = form.choice("Department", "room-department",
                hospital.getDepartments(), d -> d.getID() + " · " + d.getName());
        TextField id = form.text("Room ID", "room-id", "");
        TextField number = form.text("Room number", "room-number", "");
        ComboBox<String> type = roomTypeField(form);
        TextField beds = form.text("Bed capacity", "room-beds", "1");
        TextField rate = form.text("Daily rate (BDT)", "room-rate", "0");
        form.show(() -> {
            String key = FormDialog.required(id, "Room ID");
            for (Room room : allRooms()) {
                if (room.getID().equals(key)) throw new IllegalArgumentException("Room ID already exists");
            }
            Department target = FormDialog.selected(department, "a department");
            Room room = new Room(key, FormDialog.required(number, "Room number"), FormDialog.number(beds, 1, 1000), FormDialog.amount(rate));
            room.setTypeName(FormDialog.required(type.getEditor(), "Room type"));
            target.addRoom(room);
            save("Room added");
        });
    }

    private void editRoom(Room room) throws IOException {
        FormDialog form = form("Edit room " + room.getRoomNumber());
        TextField rate = form.text("Daily rate (BDT)", "room-rate", room.getDailyCharge().toPlainString());
        ComboBox<String> type = roomTypeField(form);
        type.setValue(room.getTypeName());
        if (!room.getActiveAdmissions().isEmpty()) type.setDisable(true);
        form.notice("Current capacity: " + room.getCapacity() + " beds. Occupied: " + room.getActiveAdmissions().size());
        TextField beds = form.text("Beds to add", "room-extra-beds", "0");
        form.show(() -> {
            int count = FormDialog.number(beds, 0, 1000 - room.getCapacity());
            String name = type.isDisabled() ? room.getTypeName() : FormDialog.required(type.getEditor(), "Room type");
            service.editRoom(room, name, FormDialog.amount(rate), count);
            save("Room updated · " + room.getCapacity() + " beds");
        });
    }

    private ComboBox<String> roomTypeField(FormDialog form) {
        ComboBox<String> type = form.editableChoice("Room type", "room-type");
        for (Room.Type preset : Room.Type.values()) type.getItems().add(preset.name());
        for (Room room : allRooms()) {
            if (!type.getItems().contains(room.getTypeName())) type.getItems().add(room.getTypeName());
        }
        type.setPromptText("Choose or type a room type");
        return type;
    }

    private void deleteRoom(Room room) throws IOException {
        if (!room.getActiveAdmissions().isEmpty())
            throw new IllegalStateException("Discharge all patients before deleting this room");
        if (confirm("Delete room", "Delete room " + room.getRoomNumber() + " from " + departmentOf(room)
                + "? This removes " + room.getCapacity() + " beds.")) {
            service.deleteRoom(room);
            save("Room deleted");
        }
    }

    private void toggleMaintenance(Room room) throws IOException {
        String title = room.isUnderMaintenance() ? "Make room available" : "Mark room under maintenance";
        if (confirm(title, "Change maintenance status for room " + room.getRoomNumber() + "?")) {
            room.setUnderMaintenance(!room.isUnderMaintenance());
            save("Room status changed");
        }
    }

    private void staff() {
        heading("Staff management", "Register staff and maintain their employment information.");
        TablePage<Staff> table = new TablePage<>("staff", hospital.getStaffMembers(), "Search ID, name or role");
        table.column("ID", Staff::getID).column("Name", Staff::getName).column("Role", Staff::getRole)
                .column("Department", this::departmentName).column("Status", s -> s.getStatus().name())
                .column("Shift", Staff::getShift).column("Salary", s -> money(s.getSalary()));
        table.add(action("Add doctor", "add-doctor", () -> registerStaff("Doctor"), true),
                action("Add nurse", "add-nurse", () -> registerStaff("Nurse"), true),
                action("Add receptionist", "add-receptionist", () -> registerStaff("Receptionist"), true),
                action("Edit staff", "edit-staff", () -> editStaff(table.selected()), false),
                action("Employment status", "staff-status", () -> staffStatus(table.selected()), false),
                action("Reset password", "staff-reset-password", () -> resetPassword(table.selected()), false));
        page.getChildren().add(table.view);
    }

    private static final class Contact {
        private final TextField phone;
        private final TextField address;
        private final TextField email;

        private Contact(TextField phone, TextField address, TextField email) {
            this.phone = phone;
            this.address = address;
            this.email = email;
        }
    }
    private static final class ContactValues {
        private final String phone;
        private final String address;
        private final String email;

        private ContactValues(String phone, String address, String email) {
            this.phone = phone;
            this.address = address;
            this.email = email;
        }
    }

    private Contact contactForm(FormDialog form, Person existing) {
        return new Contact(form.text("Phone", "phone", existing == null ? "" : existing.getPhoneNumber()),
                form.text("Address", "address", existing == null ? "" : existing.getAddress()),
                form.text("Email", "email", existing == null ? "" : existing.getEmail()));
    }

    private ContactValues contactValues(Contact contact) {
        return new ContactValues(Person.checkedPhone(contact.phone.getText()), FormDialog.required(contact.address, "Address"),
                Person.checkedEmail(contact.email.getText()));
    }

    private void setContact(Person person, ContactValues contact) {
        person.setPhoneNumber(contact.phone);
        person.setAddress(contact.address);
        person.setEmail(contact.email);
    }

    private void register(Person person, PasswordField password, PasswordField repeat) throws HospitalException {
        char[] pass = FormDialog.confirmed(password, repeat);
        try {
            auth.register(person, pass);
        } finally {
            Arrays.fill(pass, '\0');
        }
    }

    private void registerStaff(String role) throws IOException {
        boolean needsDepartment = !role.equals("Receptionist");
        if (needsDepartment && hospital.getDepartments().isEmpty()) throw new IllegalStateException("Add a department first");
        FormDialog form = form("Register " + role.toLowerCase());
        TextField name = form.text("Full name", "staff-name", "");
        TextField detail1 = form.text(role.equals("Doctor") ? "Specialization" : role.equals("Nurse") ? "Qualification" : "Desk number", "staff-detail", "");
        TextField detail2 = role.equals("Doctor") ? form.text("Consultation fee (BDT)", "doctor-fee", "0")
                : role.equals("Nurse") ? form.text("Registration number", "nurse-registration", "") : null;
        ComboBox<Department> department = needsDepartment ? form.choice("Department", "staff-department",
                hospital.getDepartments(), d -> d.getID() + " · " + d.getName()) : null;
        TextField shift = form.text("Shift", "staff-shift", "Day");
        TextField salary = form.text("Salary (BDT)", "staff-salary", "0");
        Contact contact = contactForm(form, null);
        PasswordField password = form.password("Password (8+ characters)", "new-password");
        PasswordField repeat = form.password("Confirm password", "repeat-password");
        form.show(() -> {
            String fullName = FormDialog.required(name, "Name");
            Staff staff;
            Department selected = needsDepartment ? FormDialog.selected(department, "a department") : null;
            if (role.equals("Doctor")) staff = new Doctor(hospital.nextID("Doctor", selected), fullName, FormDialog.required(detail1, "Specialization"), FormDialog.amount(detail2));
            else if (role.equals("Nurse")) staff = new Nurse(hospital.nextID("Nurse"), fullName, FormDialog.required(detail1, "Qualification"), FormDialog.required(detail2, "Registration number"));
            else staff = new Receptionist(hospital.nextID("Receptionist"), fullName, FormDialog.required(detail1, "Desk number"));
            if (needsDepartment) staff.setDepartment(selected);
            staff.setShift(FormDialog.required(shift, "Shift"));
            staff.updateSalary(FormDialog.amount(salary));
            setContact(staff, contactValues(contact));
            register(staff, password, repeat);
            save("Registered " + staff.getName() + " · Login ID " + staff.getID());
        });
    }

    private void editStaff(Staff staff) throws IOException {
        if (staff instanceof Administrator) throw new IllegalArgumentException("Use My profile to update your administrator account");
        boolean needsDepartment = !(staff instanceof Receptionist);
        FormDialog form = form("Edit staff " + staff.getName());
        TextField name = form.text("Name", "staff-name", staff.getName());
        ComboBox<Department> department = needsDepartment ? form.choice("Department", "staff-department",
                hospital.getDepartments(), d -> d.getID() + " · " + d.getName()) : null;
        if (needsDepartment) department.setValue(staff.getDepartment());
        if (staff instanceof Doctor) form.notice("Changing departments keeps the original login ID.");
        TextField shift = form.text("Shift", "staff-shift", staff.getShift());
        TextField salary = form.text("Salary (BDT)", "staff-salary", staff.getSalary().toPlainString());
        TextField detail = staff instanceof Doctor d ? form.text("Specialization", "staff-detail", d.getSpecialization())
                : staff instanceof Receptionist r ? form.text("Desk number", "staff-detail", r.getDeskNumber()) : null;
        TextField fee = staff instanceof Doctor d ? form.text("Consultation fee (BDT)", "doctor-fee", d.getConsultationFee().toPlainString()) : null;
        Contact contact = contactForm(form, staff);
        form.show(() -> {
            String fullName = FormDialog.required(name, "Name");
            Department dep = needsDepartment ? FormDialog.selected(department, "a department") : null;
            String shiftName = FormDialog.required(shift, "Shift");
            BigDecimal pay = FormDialog.amount(salary);
            ContactValues values = contactValues(contact);
            String details = detail == null ? null : FormDialog.required(detail, "Details");
            BigDecimal consultation = fee == null ? null : FormDialog.amount(fee);
            staff.setName(fullName);
            if (needsDepartment) staff.setDepartment(dep);
            staff.setShift(shiftName);
            staff.updateSalary(pay);
            setContact(staff, values);
            if (staff instanceof Doctor doctor) {
                doctor.setSpecialization(details);
                doctor.setConsultationFee(consultation);
            } else if (staff instanceof Receptionist receptionist) receptionist.setDeskNumber(details);
            save("Staff details updated");
        });
    }

    private void staffStatus(Staff staff) throws IOException {
        if (staff == current || hospital.isFounder(staff))
            throw new IllegalArgumentException("Your account and the founding administrator must stay active");
        FormDialog form = form("Employment status");
        ComboBox<EmploymentStatus> choice = form.choices("Status", "employment-status", EmploymentStatus.values());
        choice.setValue(staff.getStatus());
        form.show(() -> {
            service.changeStaffStatus(staff, FormDialog.selected(choice, "employment status"));
            save("Employment status updated");
        });
    }

    private void resetPassword(Person person) throws IOException {
        if (!admin() || person == current)
            throw new IllegalArgumentException("Use My profile to change your own password");
        FormDialog form = form("Reset password for " + person.getName());
        form.notice("Verify the account holder in person before resetting their password.");
        PasswordField proof = form.password("Your admin password", "admin-proof");
        PasswordField password = form.password("New password", "new-password");
        PasswordField repeat = form.password("Confirm password", "repeat-password");
        form.show(() -> {
            char[] value = FormDialog.confirmed(password, repeat);
            try {
                auth.resetOther(person.getID(), proof.getText().toCharArray(), value);
            } finally {
                Arrays.fill(value, '\0');
            }
            save("Password reset for " + person.getID());
        });
    }

    private TablePage<Patient> patientTable(String id, List<Patient> patients) {
        return new TablePage<Patient>(id, patients, "Search ID, name or phone")
                .column("ID", Patient::getID).column("Name", Patient::getName)
                .column("Age", p -> p.getAge() < 0 ? "Unknown" : Integer.toString(p.getAge()))
                .column("Blood group", Patient::getBloodGroup).column("Phone", Patient::getPhoneNumber)
                .column("Status", p -> p.isAdmitted() ? "Admitted" : "Outpatient");
    }

    private void patients() {
        heading("Patients", "Register patients and maintain contact information.");
        TablePage<Patient> table = patientTable("patients", hospital.getPatients());
        ComboBox<String> filter = new ComboBox<>();
        filter.setId("patients-blood-filter");
        filter.getItems().add("All blood groups");
        filter.getItems().addAll(bloodGroups());
        filter.getSelectionModel().selectFirst();
        filter.setOnAction(event -> {
            ArrayList<Patient> matches = new ArrayList<>();
            for (Patient patient : hospital.getPatients()) {
                if (filter.getSelectionModel().getSelectedIndex() == 0
                        || filter.getValue().equals(patient.getBloodGroup())) matches.add(patient);
            }
            table.setItems(matches);
        });
        HBox row = new HBox(10, label("Blood group", "muted"), filter);
        row.setAlignment(Pos.CENTER_LEFT);
        table.view.getChildren().add(0, row);
        table.add(action("Register patient", "add-patient", this::registerPatient, true),
                action("View patient", "view-patient", () -> patientDetails(table.selected()), false),
                action("Update patient", "edit-patient", () -> editPatient(table.selected()), false));
        table.add(action("Add/remove waiting", "toggle-wait", () -> {
            service.toggleWaiting(table.selected());
            detail("Waiting list • cleared at exit", service.waitingList());
        }, false), action("Waiting list", "show-wait", () -> detail("Waiting list • cleared at exit", service.waitingList()), false));
        if (admin()) table.add(action("Reset password", "patient-reset-password", () -> resetPassword(table.selected()), false));
        page.getChildren().add(table.view);
    }

    private List<String> bloodGroups() {
        return List.of("Unknown", "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-");
    }

    private void registerPatient() throws IOException {
        FormDialog form = form("Register patient");
        TextField name = form.text("Full name", "patient-name", "");
        DatePicker birth = form.calendar("Birth date", "patient-birth", null, true);
        ComboBox<String> group = form.choice("Blood group", "patient-blood", bloodGroups(), s -> s);
        TextField emergency = form.text("Emergency contact", "patient-emergency", "");
        Contact contact = contactForm(form, null);
        PasswordField password = form.password("Password (8+ characters)", "new-password");
        PasswordField repeat = form.password("Confirm password", "repeat-password");
        form.show(() -> {
            Patient patient = new Patient(hospital.nextID("Patient"), FormDialog.required(name, "Patient name"),
                    FormDialog.required(emergency, "Emergency contact"));
            patient.setDateOfBirth(FormDialog.selectedDate(birth));
            patient.setBloodGroup(FormDialog.selected(group, "a blood group"));
            setContact(patient, contactValues(contact));
            register(patient, password, repeat);
            if (current == null) {
                file.save(hospital);
                loginScreen(patient.getID(), "Registered. Your user ID is " + patient.getID());
            } else save("Registered " + patient.getName() + " · Login ID " + patient.getID());
        });
    }

    private void editPatient(Patient patient) throws IOException {
        FormDialog form = form("Edit patient");
        TextField name = form.text("Full name", "patient-name", patient.getName());
        DatePicker birth = form.calendar("Birth date", "patient-birth", patient.getDateOfBirth(), true);
        ComboBox<String> group = form.choice("Blood group", "patient-blood", bloodGroups(), s -> s);
        group.setValue(patient.getBloodGroup());
        TextField emergency = form.text("Emergency contact", "patient-emergency", patient.getEmergencyContact());
        Contact contact = contactForm(form, patient);
        form.show(() -> {
            String fullName = FormDialog.required(name, "Name");
            LocalDate date = FormDialog.selectedDate(birth);
            String blood = FormDialog.selected(group, "blood group");
            String ec = FormDialog.required(emergency, "Emergency contact");
            ContactValues values = contactValues(contact);
            patient.setDateOfBirth(date);
            patient.setName(fullName);
            patient.setBloodGroup(blood);
            patient.updateEmergencyContact(ec);
            setContact(patient, values);
            save("Patient details updated");
        });
    }

    private void patientDetails(Patient patient) {
        detail("Patient " + patient.getID(),
                patient.getName() + "\nDate of birth: " + patient.getDateOfBirth()
                        + "\nBlood group: " + patient.getBloodGroup()
                        + "\nPhone: " + patient.getPhoneNumber() + "\nEmail: " + patient.getEmail()
                        + "\nAddress: " + patient.getAddress() + "\nEmergency: " + patient.getEmergencyContact()
                        + "\nStatus: " + (patient.isAdmitted() ? "Admitted" : "Outpatient"));
    }

    private void doctors() {
        heading("Doctors", "Browse available doctors and consultation charges.");
        TablePage<Doctor> table = new TablePage<>("doctors", activeDoctors(), "Search doctors");
        table.column("ID", Doctor::getID).column("Name", Doctor::getName)
                .column("Specialization", Doctor::getSpecialization)
                .column("Department", this::departmentName).column("Fee", d -> money(d.getConsultationFee()));
        ComboBox<String> filter = new ComboBox<>();
        filter.setId("doctor-department-filter");
        filter.getItems().add("All departments");
        List<Department> departments = hospital.getDepartments();
        for (Department department : departments) {
            filter.getItems().add(department.getID() + " · " + department.getName());
        }
        filter.getSelectionModel().selectFirst();
        filter.setOnAction(event -> {
            int index = filter.getSelectionModel().getSelectedIndex();
            if (index <= 0) {
                table.setItems(activeDoctors());
                return;
            }
            String id = departments.get(index - 1).getID();
            ArrayList<Doctor> matches = new ArrayList<>();
            for (Doctor doctor : activeDoctors()) {
                Department department = doctor.getDepartment();
                if (department != null && department.getID().equals(id)) matches.add(doctor);
            }
            table.setItems(matches);
        });
        HBox filterRow = new HBox(10, label("Department", "muted"), filter);
        filterRow.setAlignment(Pos.CENTER_LEFT);
        table.view.getChildren().add(0, filterRow);
        if (current instanceof Patient patient)
            table.add(action("Book appointment", "book-doctor", () -> bookAppointment(patient, table.selected()), true));
        page.getChildren().add(table.view);
    }

    private TablePage<Appointment> appointmentTable(List<Appointment> visits) {
        return new TablePage<Appointment>("appointments", visits, "Search patient, doctor or date")
                .column("Date & time", a -> date(a.getStart()))
                .column("Patient", a -> a.getPatient().getName())
                .column("Doctor", a -> a.getDoctor().getName())
                .column("Duration", a -> a.getDurationMinutes() + " min")
                .column("Status", a -> a.getStatus().name())
                .column("Reason", Appointment::getReason);
    }

    private void appointments() {
        heading("Appointments", desk() ? "Book and manage patient visits." : "View your appointments and their status.");
        List<Appointment> visits = sortedAppointments();
        TablePage<Appointment> table = appointmentTable(visits);
        if (desk() || current instanceof Patient) table.add(
                action("Book appointment", "book-appointment", () -> bookAppointment(current instanceof Patient p ? p : null, null), true),
                action("Reschedule", "reschedule-appointment", () -> reschedule(table.selected()), false),
                action("Cancel appointment", "cancel-appointment", () -> cancelAppointment(table.selected()), false));
        if (current instanceof Doctor) table.add(action("Complete appointment", "complete-appointment", () -> completeAppointment(table.selected()), true));
        table.add(action("View details", "appointment-details", () -> {
            Appointment a = table.selected();
            detail("Appointment", "ID: " + a.getID() + "\nPatient: " + personName(a.getPatient()) +
                    "\nDoctor: " + personName(a.getDoctor()) + "\nDate: " + date(a.getStart()) +
                    "\nDuration: " + a.getDurationMinutes() + " minutes\nReason: " + a.getReason() + "\nStatus: " + a.getStatus());
        }, false));
        page.getChildren().add(table.view);
    }

    private void bookAppointment(Patient fixedPatient, Doctor fixedDoctor) throws IOException {
        if (activeDoctors().isEmpty()) throw new IllegalStateException("Register an active doctor first");
        if (hospital.getPatients().isEmpty()) throw new IllegalStateException("Register a patient first");
        FormDialog form = form("Book appointment");
        ComboBox<Patient> patient = fixedPatient == null ? form.choice("Patient", "appointment-patient",
                hospital.getPatients(), this::personName) : null;
        ComboBox<Doctor> doctor = fixedDoctor == null ? form.choice("Doctor", "appointment-doctor",
                activeDoctors(), d -> personName(d) + " · " + d.getSpecialization()) : null;
        DatePicker day = form.calendar("Visit date", "slot-date", LocalDate.now().plusDays(1), false);
        TextField start = form.text("Time (HH:mm)", "appointment-time", "10:00");
        TextField duration = form.text("Duration (minutes)", "appointment-duration", "30");
        TextArea reason = form.notes("Reason for visit", "appointment-reason", "");
        VBox options = form.options();
        day.getEditor().textProperty().addListener((obs, old, value) -> options.getChildren().clear());
        duration.textProperty().addListener((obs, old, value) -> options.getChildren().clear());
        if (doctor != null) doctor.setOnAction(event -> options.getChildren().clear());
        form.button("Find open times", "slot-find", () -> run(() -> {
            options.getChildren().clear();
            Doctor chosen = fixedDoctor == null ? FormDialog.selected(doctor, "a doctor") : fixedDoctor;
            int minutes = FormDialog.number(duration, 5, 240);
            LocalDate date = FormDialog.selectedDate(day);
            options.getChildren().add(label("Doctor availability only • 09:00–17:00 suggestions", "muted"));
            HBox times = new HBox(6);
            for (int i = 540; i + minutes <= 1020; i += 30) {
                String hour = (i < 600 ? "0" : "") + (i / 60) + (i % 60 == 0 ? ":00" : ":30");
                LocalDateTime slot = date.atTime(i / 60, i % 60);
                if (chosen.isAvailable(slot, minutes)) {
                    if (times.getChildren().size() == 4) {
                        options.getChildren().add(times);
                        times = new HBox(6);
                    }
                    Button pick = new Button(hour);
                    pick.setOnAction(event -> {
                        start.setText(hour);
                        options.getChildren().clear();
                    });
                    times.getChildren().add(pick);
                }
            }
            if (times.getChildren().isEmpty()) times.getChildren().add(label("No open times in this window", "muted"));
            options.getChildren().add(times);
        }));
        form.show(() -> {
            Patient p = fixedPatient == null ? FormDialog.selected(patient, "a patient") : fixedPatient;
            Doctor d = fixedDoctor == null ? FormDialog.selected(doctor, "a doctor") : fixedDoctor;
            service.bookAppointment(p, d, FormDialog.time(day, start), FormDialog.number(duration, 5, 240), FormDialog.required(reason, "Reason"));
            save("Appointment booked");
        });
    }

    private void checkPatientAppointment(Appointment appointment) {
        if (current instanceof Patient && !appointment.isUpcoming())
            throw new IllegalStateException("Only upcoming appointments may be changed");
    }

    private void reschedule(Appointment appointment) throws IOException {
        checkPatientAppointment(appointment);
        FormDialog form = form("Reschedule appointment");
        DatePicker day = form.calendar("New date", "slot-date", appointment.getStart().toLocalDate(), false);
        TextField start = form.text("New time (HH:mm)", "appointment-time",
                appointment.getStart().format(DateTimeFormatter.ofPattern("HH:mm")));
        form.show(() -> {
            service.reschedule(appointment, FormDialog.time(day, start));
            save("Appointment rescheduled");
        });
    }

    private void cancelAppointment(Appointment appointment) throws IOException {
        checkPatientAppointment(appointment);
        if (confirm("Cancel appointment", "Cancel the appointment for " + appointment.getPatient().getName() + "?")) {
            service.cancel(appointment);
            save("Appointment cancelled");
        }
    }

    private void completeAppointment(Appointment appointment) throws Exception {
        String question = appointment.isUpcoming()
                ? "Complete the visit for " + appointment.getPatient().getName() + " before its scheduled time ("
                    + date(appointment.getStart()) + ")? This frees the slot and creates a consultation bill."
                : "Complete this appointment and create the consultation bill?";
        if (confirm("Complete appointment", question)) {
            Bill bill = service.completeAppointment(appointment);
            save("Appointment completed · Bill " + money(bill.calculateTotal()));
        }
    }

    private void admissions() {
        heading("Admissions", desk() ? "Manage patient stays and available beds." : "View your linked admission history.");
        TablePage<Admission> table = new TablePage<>("admissions", visibleAdmissions(), "Search patient or room");
        table.column("Patient", a -> a.getPatient().getName())
                .column("Room", a -> a.getRoom().getRoomNumber())
                .column("Doctor", a -> a.getDoctor().getName())
                .column("Admitted", a -> date(a.getAdmissionDate()))
                .column("Discharged", a -> date(a.getDischargeDate()))
                .column("Status", a -> a.isActive() ? "Admitted" : "Discharged");
        if (desk()) table.add(action("Admit patient", "admit-patient", this::admitPatient, true),
                action("Discharge & create bill", "discharge-patient", () -> discharge(table.selected()), false),
                action("Assign nurse", "admission-assign-nurse", () -> assignNurse(table.selected()), false));
        table.add(action("View details", "admission-details", () -> {
            Admission a = table.selected();
            detail("Admission", "Patient: " + personName(a.getPatient()) + "\nDoctor: " + personName(a.getDoctor())
                    + "\nRoom: " + a.getRoom().getRoomNumber() + "\nIn: " + date(a.getAdmissionDate())
                    + "\nOut: " + date(a.getDischargeDate()) + "\nRoom rate: " + money(a.getDailyRoomRate())
                    + "\nStarted days: " + a.calculateStayDuration() + "\nRoom charge: " + money(a.calculateRoomCharge()));
        }, false));
        page.getChildren().add(table.view);
    }

    private void admitPatient() throws IOException {
        if (hospital.getPatients().isEmpty()) throw new IllegalStateException("Register a patient first");
        if (service.freeBeds() == 0) throw new IllegalStateException("No beds available");
        boolean outpatient = false;
        for (Patient person : hospital.getPatients()) {
            if (!person.isAdmitted()) outpatient = true;
        }
        if (!outpatient) throw new IllegalStateException("All registered patients are already admitted");
        if (activeDoctors().isEmpty()) throw new IllegalStateException("Register an active doctor first");
        FormDialog form = form("Admit patient");
        ArrayList<Patient> patients = new ArrayList<>();
        for (Patient item : hospital.getPatients()) {
            if (!item.isAdmitted()) patients.add(item);
        }
        ComboBox<Patient> patient = form.choice("Patient", "admit-patient-choice", patients, this::personName);
        ComboBox<Doctor> doctor = form.choice("Doctor", "admit-doctor", activeDoctors(), this::personName);
        ArrayList<Room> availableRooms = new ArrayList<>();
        for (Room item : allRooms()) {
            if (item.isAvailable()) availableRooms.add(item);
        }
        ComboBox<Room> room = form.choice("Available room", "admit-room", availableRooms,
                r -> r.getRoomNumber() + " · " + departmentOf(r) + " · " + r.getAvailableBeds() + " beds");
        form.show(() -> {
            service.admitPatient(FormDialog.selected(patient, "a patient"), FormDialog.selected(doctor, "a doctor"), FormDialog.selected(room, "a room"));
            save("Patient admitted");
        });
    }

    private void discharge(Admission stay) throws IOException {
        if (!stay.isActive()) throw new IllegalStateException("Patient has already been discharged");
        FormDialog form = form("Discharge " + stay.getPatient().getName());
        TextField extra = form.text("Other charges (BDT)", "discharge-extras", "0");
        form.show(() -> {
            Bill bill = service.dischargeAndBill(stay, FormDialog.amount(extra));
            save("Patient discharged · Total bill " + money(bill.calculateTotal()));
        });
    }

    private static final class Assignment {
        private final Nurse nurse;
        private final Patient patient;

        private Assignment(Nurse nurse, Patient patient) {
            this.nurse = nurse;
            this.patient = patient;
        }
    }

    private void assignments() {
        heading("Nurse assignments", "Assign active nurses to admitted patients.");
        List<Assignment> entries = new ArrayList<>();
        for (Nurse nurse : hospital.getNurses())
            for (Patient patient : nurse.getAssignedPatients()) entries.add(new Assignment(nurse, patient));
        TablePage<Assignment> table = new TablePage<>("assignments", entries, "Search nurse or patient");
        table.column("Nurse ID", a -> a.nurse.getID()).column("Nurse", a -> a.nurse.getName())
                .column("Patient ID", a -> a.patient.getID()).column("Patient", a -> a.patient.getName())
                .column("Department", a -> departmentName(a.nurse));
        table.add(action("Assign nurse", "assign-nurse", () -> assignNurse(null), true),
                action("Remove assignment", "remove-assignment", () -> {
                    Assignment a = table.selected();
                    if (confirm("Remove assignment", "Remove " + a.nurse.getName() + " from " + a.patient.getName() + "?")) {
                        service.removeAssignment(a.nurse, a.patient);
                        save("Assignment removed");
                    }
                }, false));
        page.getChildren().add(table.view);
    }

    private void assignNurse(Admission fixed) throws IOException {
        if (service.activeAdmissions().isEmpty()) throw new IllegalStateException("Admit a patient first");
        if (fixed != null && !fixed.isActive()) throw new IllegalStateException("Patient is no longer admitted");
        FormDialog form = form("Assign nurse");
        ComboBox<Admission> admission = fixed == null ? form.choice("Admitted patient", "assignment-patient", service.activeAdmissions(),
                a -> personName(a.getPatient()) + " · Room " + a.getRoom().getRoomNumber()) : null;
        ArrayList<Nurse> activeNurses = new ArrayList<>();
        for (Nurse item : hospital.getNurses()) {
            if (item.isActive()) activeNurses.add(item);
        }
        ComboBox<Nurse> nurse = form.choice("Nurse", "assignment-nurse", activeNurses,
                n -> personName(n) + " · " + n.getPatientCount() + " assigned");
        form.show(() -> {
            Admission stay = fixed == null ? FormDialog.selected(admission, "an admitted patient") : fixed;
            service.assignNurse(FormDialog.selected(nurse, "a nurse"), stay.getPatient());
            save("Nurse assigned");
        });
    }

    private void medicines() {
        heading("Order medicines", "Select an item to see the total before placing your order.");
        TablePage<String> table = new TablePage<>("medicines", service.availableMedicines(), "Search medicines");
        table.column("Medicine", name -> name)
                .column("Unit price", name -> money(service.medicinePrice(name)));
        table.add(action("Order medicine", "order-medicine", () -> orderMedicine(table.selected()), true));
        page.getChildren().add(table.view);
    }

    private void orderMedicine(String name) throws IOException {
        BigDecimal price = service.medicinePrice(name);
        FormDialog form = form(name);
        form.notice("Unit price " + money(price));
        TextField quantity = form.text("Quantity (1–100)", "medicine-quantity", "1");
        Label total = label("Total " + money(price), "section-title");
        form.options().getChildren().add(total);
        quantity.textProperty().addListener((obs, old, value) -> {
            try {
                int count = FormDialog.number(quantity, 1, 100);
                total.setText("Total " + money(price.multiply(BigDecimal.valueOf(count))));
            } catch (IllegalArgumentException error) {
                total.setText("Enter a whole number from 1 to 100.");
            }
        });
        form.show("Place order", () -> {
            int count = FormDialog.number(quantity, 1, 100);
            Bill bill = service.orderMedicine(name, count);
            save("Order " + bill.getID() + " placed. Amount due " + money(bill.calculateDueAmount()));
            go("bills");
        });
    }

    private void bills() {
        heading("Billing & payments", desk() ? "View bills, apply discounts and record payments received." : "View your bills and payment history.");
        TablePage<Bill> table = new TablePage<>("bills", visibleBills(), "Search bills or patients");
        table.column("Patient", b -> b.getPatient().getName())
                .column("Bill", Bill::getID)
                .column("Issued", b -> date(b.getIssuedAt()))
                .column("Total", b -> money(b.calculateTotal()))
                .column("Paid", b -> money(b.calculatePaidAmount()))
                .column("Due", b -> money(b.calculateDueAmount()))
                .column("Status", b -> b.statusLabel());
        table.add(action("View bill", "view-bill", () -> billDetails(table.selected()), false),
                action("Receipt (.txt)", "export-receipt", () -> exportText(receipt(table.selected()), true), false));
        if (desk()) table.add(action("Record payment", "record-payment", () -> recordPayment(table.selected()), true),
                action("Apply discount", "apply-discount", () -> discount(table.selected()), false));
        page.getChildren().add(table.view);
    }

    private void exportText(String content, boolean receipt) {
        try {
            status.setText("Saved " + file.writeReport(content, receipt));
        } catch (IOException e) {
            alert(Alert.AlertType.ERROR, "Export failed", message(e));
        }
    }

    private String receipt(Bill bill) {
        String text = hospital.getName() + "\nBill ID: " + bill.getID()
                + "\nPatient: " + personName(bill.getPatient())
                + "\nIssued: " + date(bill.getIssuedAt())
                + "\n\nConsultation: " + money(bill.getConsultationCharge())
                + "\nRoom: " + money(bill.getRoomCharge())
                + (bill.getOrderDetails().isEmpty() ? "\nOther charges: " : "\n" + bill.getOrderDetails() + ": ")
                + money(bill.getOtherCharges())
                + "\nDiscount: " + money(bill.getDiscount())
                + "\nTotal: " + money(bill.calculateTotal())
                + "\nPaid: " + money(bill.calculatePaidAmount())
                + "\nDue: " + money(bill.calculateDueAmount())
                + "\nStatus: " + bill.statusLabel() + "\n\nPayments\n";
        for (Payment payment : bill.getPayments()) {
            text += date(payment.getPaymentDate()) + " | " + payment.getMethod()
                    + " | " + money(payment.getAmount()) + "\nID: " + payment.getID() + "\n";
        }
        return text;
    }

    private void billDetails(Bill bill) {
        String details = receipt(bill);
        if (desk()) details += "\nRecorded changes since update\n" + bill.changeHistory();
        detail("Bill details", details);
    }

    private void recordPayment(Bill bill) throws IOException {
        if (bill.isFullyPaid()) throw new IllegalStateException("This bill is already paid");
        FormDialog form = form("Record payment");
        TextField amount = form.text("Amount received (BDT)", "payment-amount", bill.calculateDueAmount().toPlainString());
        ComboBox<Payment.Method> method = form.choices("Payment method", "payment-method", Payment.Method.values());
        form.show(() -> {
            Payment payment = new Payment(hospital.nextRecordID("PAY"), bill.getID(), FormDialog.amount(amount),
                    FormDialog.selected(method, "a payment method"));
            service.pay(bill, payment);
            save("Payment recorded · Due " + money(bill.calculateDueAmount()));
        });
    }

    private void discount(Bill bill) throws IOException {
        FormDialog form = form("Apply discount");
        TextField discount = form.text("Total discount (BDT)", "bill-discount", bill.getDiscount().toPlainString());
        form.show(() -> {
            service.discount(bill, FormDialog.amount(discount));
            save("Discount applied · Total " + money(bill.calculateTotal()));
        });
    }

    private void records() {
        if (current instanceof Patient p) {
            heading("My medical record", "View your recorded clinical information.");
            page.getChildren().add(recordPanel(p));
            return;
        }
        heading(current instanceof Nurse ? "Assigned patients" : "Medical records",
                current instanceof Nurse ? "Review assigned patients and record nursing notes."
                        : "Review records of patients linked to your visits and admissions.");
        TablePage<Patient> table = patientTable("records", clinicalPatients());
        table.add(action("View record", "view-record", () -> detail("Medical record", recordText(table.selected())), true));
        if (current instanceof Doctor) {
            table.add(action("Add clinical entry", "clinical-entry", () -> clinicalEntry(table.selected(), false), false),
                    action("Record prescription", "prescription", () -> prescription(table.selected()), false));
        } else if (current instanceof Nurse) {
            table.add(action("Add nursing note", "nursing-note", () -> clinicalEntry(table.selected(), true), false));
        }
        page.getChildren().add(table.view);
    }

    private String entry(String value) {
        return date(LocalDateTime.now()) + " | " + current.getName() + " (" + current.getID() + ") | " + value;
    }

    private void clinicalEntry(Patient patient, boolean nursing) throws IOException {
        if (!clinicalPatients().contains(patient)) throw new IllegalArgumentException("Patient is not linked to your account");
        FormDialog form = form(nursing ? "Add nursing note" : "Add clinical entry");
        ComboBox<String> type = nursing ? null : form.choice("Entry type", "clinical-type",
                List.of("Diagnosis", "Allergy", "Clinical note"), s -> s);
        TextArea text = form.notes("Record entry", "clinical-text", "");
        form.show(() -> {
            String value = entry(FormDialog.required(text, "Record entry"));
            String kind = nursing ? "Clinical note" : FormDialog.selected(type, "entry type");
            service.addEntry(patient, kind, value);
            save("Medical record updated");
        });
    }

    private static final class ItemFields {
        private final TextField name;
        private final TextField dosage;
        private final TextField frequency;
        private final TextField days;
        private final TextField instructions;

        private ItemFields(TextField name, TextField dosage, TextField frequency, TextField days, TextField instructions) {
            this.name = name;
            this.dosage = dosage;
            this.frequency = frequency;
            this.days = days;
            this.instructions = instructions;
        }
    }

    private ItemFields prescriptionItem(FormDialog form, int item) {
        String id = "rx-" + item;
        return new ItemFields(form.text("Item " + item + " name", id + "-name", ""),
                form.text("Recorded dosage", id + "-dosage", ""),
                form.text("Recorded frequency", id + "-frequency", ""),
                form.text("Recorded duration (days)", id + "-days", "1"),
                form.text("Recorded instructions", id + "-instructions", ""));
    }

    private void prescription(Patient patient) throws IOException {
        if (!(current instanceof Doctor doctor) || !clinicalPatients().contains(patient))
            throw new IllegalArgumentException("Patient is not linked to your account");
        FormDialog form = form("Record prescription");
        String warning = "Recorded allergies";
        if (service.recordFor(patient).getAllergies().isEmpty()) warning += ": none recorded";
        for (String allergy : service.recordFor(patient).getAllergies()) warning += "\n" + allergy;
        form.notice(warning);
        TextArea instructions = form.notes("General instructions", "rx-instructions", "");
        List<ItemFields> items = new ArrayList<>();
        items.add(prescriptionItem(form, 1));
        form.button("Add another item", "rx-add-item", () -> {
            if (items.size() < 20) items.add(prescriptionItem(form, items.size() + 1));
        });
        form.button("Remove last", "rx-remove-item", () -> {
            if (items.size() > 1) {
                items.remove(items.size() - 1);
                form.removeLastRows(5);
            }
        });
        form.show(() -> {
            Prescription rx = new Prescription(hospital.nextRecordID("RX"), patient, doctor,
                    FormDialog.required(instructions, "General instructions"));
            for (int i = 0; i < items.size(); i++) {
                ItemFields item = items.get(i);
                rx.addItem(new PrescriptionItem(Integer.toString(i + 1), FormDialog.required(item.name, "Item name"),
                        FormDialog.required(item.dosage, "Recorded dosage"), FormDialog.required(item.frequency, "Recorded frequency"),
                        FormDialog.number(item.days, 1, 3650), FormDialog.required(item.instructions, "Recorded instructions")));
            }
            service.prescribe(patient, rx);
            save("Prescription record saved");
        });
    }

    private String recordText(Patient patient) {
        MedicalRecord record = service.recordFor(patient);
        String text = "Patient: " + personName(patient)
                + "\nLast updated: " + date(record.getLastUpdated()) + "\n\n";
        text += entries("Allergies", record.getAllergies());
        text += entries("Diagnoses", record.getDiagnoses());
        text += entries("Clinical and nursing notes", record.getClinicalNotes());
        text += "Prescription records\n";
        if (record.getPrescriptions().isEmpty()) text += "No entries\n";
        for (Prescription rx : record.getPrescriptions()) {
            text += date(rx.getCreatedAt()) + " | " + rx.getDoctor().getName()
                    + "\n" + rx.getInstructions() + "\n";
            for (PrescriptionItem item : rx.getItems()) {
                text += "  " + item.getMedicineName() + " | " + item.getDosage()
                        + " | " + item.getFrequency() + " | " + item.getDurationDays()
                        + " days | " + item.getInstructions() + "\n";
            }
            text += "\n";
        }
        return text;
    }

    private String entries(String name, List<String> values) {
        String text = name + "\n";
        if (values.isEmpty()) text += "No entries\n";
        for (String value : values) text += value + "\n";
        return text + "\n";
    }

    private VBox recordPanel(Patient patient) {
        TextArea data = new TextArea(recordText(patient));
        data.setEditable(false);
        data.setWrapText(true);
        data.setPrefRowCount(22);
        VBox panel = new VBox(12, label(patient.getName() + " · " + patient.getID(), "section-title"), data);
        panel.getStyleClass().add("surface");
        return panel;
    }

    private void detail(String title, String data) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(window());
        dialog.setTitle(title);
        dialog.setHeaderText(title);
        dialog.getDialogPane().getStylesheets().add(getClass().getResource("hospital.css").toExternalForm());
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        TextArea content = new TextArea(data);
        content.setEditable(false);
        content.setWrapText(true);
        content.setPrefColumnCount(50);
        content.setPrefRowCount(17);
        dialog.getDialogPane().setContent(content);
        dialog.showAndWait();
    }

    private void profile() {
        heading("My profile", "Manage contact details and account password.");
        VBox info = new VBox(14);
        info.getStyleClass().add("surface");
        info.getChildren().add(label(current.getName(), "section-title"));
        GridPane fields = new GridPane();
        fields.setHgap(25);
        fields.setVgap(14);
        addInfo(fields, 0, "User ID", current.getID());
        addInfo(fields, 1, "Role", current.getRole());
        addInfo(fields, 2, "Phone", current.getPhoneNumber());
        addInfo(fields, 3, "Email", current.getEmail());
        addInfo(fields, 4, "Address", current.getAddress());
        if (current instanceof Staff staff) {
            if (staff instanceof Receptionist receptionist) addInfo(fields, 5, "Desk", receptionist.getDeskNumber());
            else addInfo(fields, 5, "Department", departmentName(staff));
            addInfo(fields, 6, "Shift", staff.getShift());
            addInfo(fields, 7, "Employment", staff.getStatus().name());
            addInfo(fields, 8, "Salary", money(staff.getSalary()));
        } else if (current instanceof Patient patient) {
            addInfo(fields, 5, "Birth date", patient.getDateOfBirth() == null ? "Unknown" : patient.getDateOfBirth().toString());
            addInfo(fields, 6, "Blood group", patient.getBloodGroup());
            addInfo(fields, 7, "Emergency contact", patient.getEmergencyContact());
        }
        HBox buttons = new HBox(10, action("Edit contact details", "profile-contact", this::editProfile, true),
                action("Change password", "profile-password", this::changePassword, false));
        if (admin()) buttons.getChildren().add(action("Edit name", "admin-name-edit", () -> {
            FormDialog form = form("Administrator name");
            TextField name = form.text("Full name", "admin-new-name", current.getName());
            form.show(() -> {
                current.setName(FormDialog.required(name, "Full name"));
                save("Administrator name updated");
                showWorkspace();
                go("profile");
            });
        }, false));
        info.getChildren().addAll(fields, buttons);
        page.getChildren().add(info);
    }

    private void addInfo(GridPane grid, int row, String caption, String value) {
        grid.add(label(caption, "muted"), 0, row);
        grid.add(label(value == null || value.isBlank() ? "Not provided" : value, "field-label"), 1, row);
    }

    private void editProfile() throws IOException {
        FormDialog form = form("Edit contact details");
        Contact contact = contactForm(form, current);
        TextField emergency = current instanceof Patient p
                ? form.text("Emergency contact", "patient-emergency", p.getEmergencyContact()) : null;
        form.show(() -> {
            ContactValues values = contactValues(contact);
            String ec = emergency == null ? null : FormDialog.required(emergency, "Emergency contact");
            setContact(current, values);
            if (current instanceof Patient patient) patient.updateEmergencyContact(ec);
            save("Contact details updated");
        });
    }

    private void changePassword() throws IOException {
        FormDialog form = form("Change password");
        PasswordField old = form.password("Current password", "current-password");
        PasswordField replacement = form.password("New password", "new-password");
        PasswordField repeat = form.password("Confirm password", "repeat-password");
        form.show(() -> {
            char[] currentPassword = old.getText().toCharArray();
            char[] next = FormDialog.confirmed(replacement, repeat);
            try {
                hospital.resetPassword(current.getID(), currentPassword, next);
            } finally {
                Arrays.fill(currentPassword, '\0');
                Arrays.fill(next, '\0');
            }
            save("Password changed");
        });
    }

    private void chooseRole() {
        VBox card = new VBox(12, label("Request staff account", "title"),
                label("Choose your role. An administrator must approve your request.", "muted"));
        for (String role : new String[]{"Doctor", "Nurse", "Receptionist"}) {
            Button button = action(role, "request-" + role, () -> requestForm(role), false);
            button.setMaxWidth(Double.MAX_VALUE);
            card.getChildren().add(button);
        }
        card.getChildren().add(action("Back", "back-login", () -> loginScreen("", ""), false));
        authLayout(card);
    }

    private void requestForm(String role) throws IOException {
        FormDialog form = form(role + " account request");
        form.notice("Keep your request ID. Use Request status with this password to see the decision and login ID.");
        TextField name = form.text("Full name", "request-name", "");
        Contact contact = contactForm(form, null);
        TextField detail = role.equals("Doctor") || role.equals("Nurse")
                ? form.text(role.equals("Doctor") ? "Specialization" : "Qualification", "request-detail", "") : null;
        TextField number = role.equals("Nurse") ? form.text("Registration number", "request-number", "") : null;
        PasswordField password = form.password("Password (8+ characters)", "new-password");
        PasswordField repeat = form.password("Confirm password", "repeat-password");
        form.show("Submit request", () -> {
            ContactValues values = contactValues(contact);
            char[] pass = FormDialog.confirmed(password, repeat);
            try {
                String id = auth.request(role, FormDialog.required(name, "Name"), values.phone, values.email, values.address,
                        detail == null ? "" : detail.getText(), number == null ? "" : number.getText(), pass);
                file.save(hospital);
                loginScreen("", "Pending review. Keep your request ID " + id + " to check the status.");
            } finally {
                Arrays.fill(pass, '\0');
            }
        });
    }

    private void lookup(boolean tracking) throws IOException {
        if (tracking && (hospital == null || hospital.needsHospital())) {
            String nextStep = hospital == null
                    ? "The first administrator can sign up directly using Request administrator access."
                    : "The first administrator needs to sign in and add the hospital.";
            alert(Alert.AlertType.INFORMATION, "Request status", "No requests yet. " + nextStep);
            return;
        }

        FormDialog form = form(tracking ? "Request status" : "Find my user ID");
        if (tracking) {
            form.notice("Enter your staff or administrator request ID (for example, R-1) and the password you chose when applying.");
        } else form.notice("Use your registered email and current password. For missing or shared emails, contact an administrator.");
        TextField key = form.text(tracking ? "Request ID" : "Email", "lookup-key", "");
        PasswordField password = form.password("Password", "lookup-password");
        form.show(tracking ? "Check status" : "Find ID", () -> {
            char[] pass = password.getText().toCharArray();
            try {
                if (tracking) {
                    String id = FormDialog.required(key, "Request ID").toUpperCase();
                    String status = auth.requestStatus(id, pass);
                    if (status.equals("Pending")) status = "Pending. An administrator needs to review your request.";
                    if (status.equals("Rejected")) status = "Rejected. Contact the hospital for details.";
                    loginScreen("", id + " — " + status);
                } else {
                    String id = auth.recoverID(FormDialog.required(key, "Email"), pass);
                    loginScreen(id, "Your user ID is " + id);
                }
            } finally {
                password.clear();
                Arrays.fill(pass, '\0');
            }
        });
    }

    private void passwordHelp() {
        alert(Alert.AlertType.INFORMATION, "Forgot password?",
                "Visit the hospital with identification. An administrator can verify your identity and set a new password in Patients or Staff management. Change it in My profile after signing in. An administrator needs another active administrator for a reset.");
    }

    private void requests() {
        auth.requireAdministrator();
        heading("Account requests", "Check identity and credentials in person before granting access.");
        ArrayList<AccountRequest> pending = auth.pending();
        if (pending.isEmpty()) page.getChildren().add(label("No pending requests.", "muted"));
        for (AccountRequest r : pending) {
            Button approve = action("Approve", "approve-" + r.getRequestID(), () -> review(r, true), true);
            Button reject = action("Reject", "reject-" + r.getRequestID(), () -> review(r, false), false);
            page.getChildren().addAll(label(r.summary(), "field-label"), new HBox(8, approve, reject), new Separator());
        }
    }

    private void review(AccountRequest r, boolean approve) throws IOException {
        boolean job = approve && !r.getRole().equals("Administrator");
        boolean needsDepartment = job && !r.getRole().equals("Receptionist");
        if (needsDepartment && hospital.getDepartments().isEmpty()) throw new IllegalStateException("Add a department first.");
        String decision = approve ? "Approve" : "Reject";
        FormDialog form = form(decision + " " + r.getRole() + " request");
        form.notice(r.summary());
        if (approve) form.notice("Approve only after checking identity, qualifications and authorization for this role.");
        ComboBox<Department> dept = needsDepartment ? form.choice("Department", "review-dept", hospital.getDepartments(), d -> d.getID() + " · " + d.getName()) : null;
        TextField shift = job ? form.text("Shift", "review-shift", "") : null;
        TextField salary = job ? form.text("Salary", "review-salary", "") : null;
        TextField detail = job && !r.getRole().equals("Nurse")
                ? form.text(r.getRole().equals("Doctor") ? "Consultation fee" : "Desk", "review-detail", "") : null;
        PasswordField password = form.password("Your administrator password", "admin-proof");
        form.show(decision, () -> {
            char[] proof = password.getText().toCharArray();
            try {
                if (approve) {
                    String id = auth.approve(r.getRequestID(), needsDepartment ? FormDialog.selected(dept, "a department").getID() : "",
                            job ? FormDialog.required(shift, "Shift") : "", job ? FormDialog.required(salary, "Salary") : "",
                            detail == null ? "" : detail.getText(), proof);
                    save("Approved. Login ID " + id);
                } else {
                    auth.reject(r.getRequestID(), proof);
                    save("Request rejected");
                }
            } finally {
                password.clear();
                Arrays.fill(proof, '\0');
            }
        });
    }
}
