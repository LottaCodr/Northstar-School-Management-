package edu.northstar.desktop;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** Native JavaFX desktop client for Northstar School Management. */
public class SchoolDeskApplication extends Application {
    private final ApiClient api = new ApiClient();
    private final ObservableList<Student> students = FXCollections.observableArrayList(Student.samples());
    private final BorderPane shell = new BorderPane();
    private final StackPane workspace = new StackPane();
    private final Label connectionLabel = new Label("Checking API…");
    private String activePage = "Overview";
    private Stage stage;

    @Override public void start(Stage stage) {
        this.stage = stage;
        stage.setTitle("Northstar | School Management");
        shell.getStyleClass().add("app-shell");
        shell.setLeft(buildSidebar());
        shell.setCenter(workspace);
        shell.setTop(buildTopbar());
        showOverview();
        Scene scene = new Scene(shell, 1360, 860);
        var css = getClass().getResource("/styles.css");
        if (css != null) scene.getStylesheets().add(css.toExternalForm());
        stage.setMinWidth(980);
        stage.setMinHeight(680);
        stage.setScene(scene);
        stage.show();
        refreshStudents();
    }

    private VBox buildSidebar() {
        VBox side = new VBox(14);
        side.getStyleClass().add("sidebar");
        side.setPrefWidth(244);
        HBox brand = new HBox(10, new Label("✦"), new VBox(new Label("northstar"), new Label("LEARNING ACADEMY")));
        brand.getStyleClass().add("brand");
        VBox brandText = (VBox) brand.getChildren().get(1);
        brandText.getChildren().get(0).getStyleClass().add("brand-name");
        brandText.getChildren().get(1).getStyleClass().add("brand-caption");
        Label school = new Label("N   Northstar Academy     ⌄\n      Academic year 2026–27");
        school.getStyleClass().add("school-switch");
        side.getChildren().addAll(brand, school, navGroup("WORKSPACE", List.of("Overview", "Students", "Staff", "Academics")), navGroup("SCHOOL OPERATIONS", List.of("Attendance", "Fees & finance", "Calendar", "Announcements")), navGroup("MORE", List.of("Settings")));
        Region spacer = new Region(); VBox.setVgrow(spacer, Priority.ALWAYS);
        Label help = new Label("◉  Need a hand?\n     Visit our help center"); help.getStyleClass().add("help-card");
        HBox profile = new HBox(10, new Label("SC"), new VBox(new Label("Sarah Collins"), new Label("School administrator")));
        profile.getStyleClass().add("profile-card");
        side.getChildren().addAll(spacer, help, profile);
        return side;
    }

    private VBox navGroup(String title, List<String> names) {
        VBox group = new VBox(5);
        Label heading = new Label(title); heading.getStyleClass().add("nav-heading"); group.getChildren().add(heading);
        for (String name : names) {
            Button button = new Button(navGlyph(name) + "    " + name);
            button.getStyleClass().add("nav-button"); button.setMaxWidth(Double.MAX_VALUE); button.setAlignment(Pos.CENTER_LEFT);
            if (name.equals(activePage)) button.getStyleClass().add("selected");
            button.setOnAction(e -> navigate(name)); group.getChildren().add(button);
        }
        return group;
    }

    private String navGlyph(String page) {
        return switch (page) { case "Overview" -> "▦"; case "Students" -> "♙"; case "Staff" -> "♧"; case "Academics" -> "▤"; case "Attendance" -> "✓"; case "Fees & finance" -> "＄"; case "Calendar" -> "▣"; case "Announcements" -> "◉"; default -> "⚙"; };
    }

    private HBox buildTopbar() {
        HBox top = new HBox(); top.getStyleClass().add("topbar"); top.setAlignment(Pos.CENTER_LEFT);
        Label crumb = new Label("School management   /   " + activePage); crumb.getStyleClass().add("breadcrumb");
        Region gap = new Region(); HBox.setHgrow(gap, Priority.ALWAYS);
        TextField search = new TextField(); search.setPromptText("Search anything..."); search.getStyleClass().add("global-search"); search.setPrefWidth(210);
        Button date = new Button("▣   Dec 21 – 25, 2026   ▾"); date.getStyleClass().add("quiet-button");
        Button bell = new Button("♧"); bell.getStyleClass().add("quiet-button");
        connectionLabel.getStyleClass().add("connection-badge");
        top.getChildren().addAll(crumb, gap, search, date, connectionLabel, bell);
        return top;
    }

    private void navigate(String page) {
        activePage = page;
        shell.setLeft(buildSidebar());
        HBox top = buildTopbar(); shell.setTop(top);
        switch (page) {
            case "Overview" -> showOverview();
            case "Students" -> showStudents();
            case "Attendance" -> showAttendance();
            case "Fees & finance" -> showFinance();
            default -> showModule(page);
        }
    }

    private VBox pageHeader(String eyebrow, String title, String subtitle, String action, Runnable onAction) {
        VBox header = new VBox(6); header.getStyleClass().add("page-header");
        Label eye = new Label(eyebrow); eye.getStyleClass().add("eyebrow");
        Label heading = new Label(title); heading.getStyleClass().add("page-title");
        Label sub = new Label(subtitle); sub.getStyleClass().add("page-subtitle");
        Region gap = new Region(); HBox row = new HBox(20); row.setAlignment(Pos.CENTER_LEFT);
        VBox text = new VBox(6, eye, heading, sub); HBox.setHgrow(text, Priority.ALWAYS);
        Button button = new Button("＋  " + action); button.getStyleClass().add("primary-button"); button.setOnAction(e -> onAction.run());
        row.getChildren().addAll(text, button); header.getChildren().add(row); return header;
    }

    private void showOverview() {
        VBox page = basePage();
        page.getChildren().add(pageHeader("MONDAY, DECEMBER 21, 2026", "Good morning, Sarah  👋", "Here’s what’s happening at your school today.", "Add student", this::showAddStudentDialog));
        HBox stats = new HBox(13,
                metric("Total students", "1,284", "+8.2%", "vs. last term", "♙"),
                metric("Staff members", "86", "3 new", "this semester", "♧"),
                metric("Attendance today", "94.8%", "+2.4%", "vs. last week", "✓"),
                metric("Fee collection", "₦8.42m", "+12.6%", "of ₦10.2m target", "＄"));
        stats.getChildren().forEach(n -> HBox.setHgrow(n, Priority.ALWAYS));
        HBox upper = new HBox(14, attendanceChart(), eventCard()); HBox.setHgrow(upper.getChildren().get(0), Priority.ALWAYS);
        HBox lower = new HBox(14, recentCard(), quickCard()); HBox.setHgrow(lower.getChildren().get(0), Priority.ALWAYS);
        page.getChildren().addAll(stats, upper, lower); VBox.setVgrow(upper, Priority.ALWAYS); VBox.setVgrow(lower, Priority.ALWAYS);
        setWorkspace(page);
    }

    private VBox basePage() { VBox page = new VBox(18); page.getStyleClass().add("page-content"); return page; }
    private VBox metric(String title, String value, String change, String note, String glyph) {
        VBox card = new VBox(8); card.getStyleClass().add("metric-card");
        HBox top = new HBox(); Label name = new Label(title); name.getStyleClass().add("metric-label"); Region gap = new Region(); HBox.setHgrow(gap, Priority.ALWAYS); Label icon = new Label(glyph); icon.getStyleClass().add("metric-icon"); top.getChildren().addAll(name,gap,icon);
        Label val = new Label(value); val.getStyleClass().add("metric-value"); HBox foot = new HBox(7,new Label("↗  "+change),new Label(note)); foot.getStyleClass().add("metric-foot"); card.getChildren().addAll(top,val,foot); return card;
    }

    private VBox panel(String title, String subtitle) {
        VBox box = new VBox(12); box.getStyleClass().add("panel");
        Label h = new Label(title); h.getStyleClass().add("panel-title"); Label sub = new Label(subtitle); sub.getStyleClass().add("panel-subtitle");
        box.getChildren().addAll(h,sub); return box;
    }

    private VBox attendanceChart() {
        VBox box = panel("Attendance overview", "Student attendance across the school");
        CategoryAxis x = new CategoryAxis(); x.setCategories(FXCollections.observableArrayList("Nov 30","Dec 2","Dec 4","Dec 8","Dec 10","Dec 15","Dec 18")); x.setLabel("");
        NumberAxis y = new NumberAxis(0,100,25); y.setLabel("Attendance %");
        LineChart<String,Number> chart = new LineChart<>(x,y); chart.setLegendVisible(false); chart.setCreateSymbols(true); chart.setAnimated(false); chart.setPrefHeight(250);
        XYChart.Series<String,Number> data = new XYChart.Series<>(); data.getData().addAll(new XYChart.Data<>("Nov 30",88),new XYChart.Data<>("Dec 2",92),new XYChart.Data<>("Dec 4",89),new XYChart.Data<>("Dec 8",95),new XYChart.Data<>("Dec 10",91),new XYChart.Data<>("Dec 15",97),new XYChart.Data<>("Dec 18",94)); chart.getData().add(data);
        Label avg = new Label("94.8%   ↗  2.4%   Average attendance"); avg.getStyleClass().add("chart-summary"); box.getChildren().addAll(avg,chart); VBox.setVgrow(chart,Priority.ALWAYS); return box;
    }

    private VBox eventCard() {
        VBox box = panel("Upcoming events", "What’s coming up");
        box.getChildren().addAll(eventRow("22 DEC","Winter concert","Auditorium · 04:00 PM"),eventRow("23 DEC","Grade 8 science fair","Innovation hall · 10:30 AM"),eventRow("24 DEC","Term break begins","School-wide · All day"));
        Button add = new Button("＋  Add event"); add.getStyleClass().add("outline-button"); box.getChildren().add(add); return box;
    }
    private HBox eventRow(String date,String title,String info) { Label d=new Label(date); d.getStyleClass().add("event-date"); VBox t=new VBox(4,new Label(title),new Label(info)); t.getStyleClass().add("event-copy"); HBox row=new HBox(12,d,t); row.setAlignment(Pos.CENTER_LEFT); row.getStyleClass().add("event-row"); return row; }

    private VBox recentCard() {
        VBox box=panel("Recent attendance","Monday, December 21 · Today");
        for(String[] a:new String[][]{{"OB","Olivia Bennett","8A · Blue","08:02 AM","Present"},{"EC","Ethan Carter","6B · Green","08:11 AM","Present"},{"AO","Amara Okafor","9A · Gold","—","Absent"},{"NW","Noah Williams","7C · Blue","08:24 AM","Late"}}){HBox r=new HBox(10,new Label(a[0]),new VBox(3,new Label(a[1]),new Label(a[2])),new Region(),new Label(a[3]),badge(a[4]));r.setAlignment(Pos.CENTER_LEFT);HBox.setHgrow(r.getChildren().get(2),Priority.ALWAYS);r.getStyleClass().add("list-row");box.getChildren().add(r);}
        return box;
    }
    private VBox quickCard() { VBox box=panel("Quick actions","Common tasks, one click away"); for(String task:List.of("Enroll student","Take attendance","Record payment","Send announcement")){Button b=new Button("＋   "+task+"     ↗");b.getStyleClass().add("quick-action");b.setMaxWidth(Double.MAX_VALUE);b.setOnAction(e->{if(task.startsWith("Enroll"))showAddStudentDialog();else if(task.startsWith("Take"))navigate("Attendance");else if(task.startsWith("Record"))navigate("Fees & finance");else navigate("Announcements");});box.getChildren().add(b);}return box; }

    private void showStudents() {
        VBox page=basePage(); page.getChildren().add(pageHeader("PEOPLE & ENROLMENT","Students","Manage enrolment, records, and student wellbeing.","Add student",this::showAddStudentDialog));
        HBox kpis=new HBox(12,miniMetric("Total enrolled",String.valueOf(students.size()),"Across all grades"),miniMetric("Active students",String.valueOf(students.size()),"Currently enrolled"),miniMetric("Fee follow-up","2","Pending or overdue"));kpis.getChildren().forEach(n->HBox.setHgrow(n,Priority.ALWAYS));
        VBox directory=panel("All students","View and manage your student directory");
        HBox tools=new HBox(8);tools.setAlignment(Pos.CENTER_LEFT);TextField search=new TextField();search.setPromptText("Search students by name, grade or ID");search.getStyleClass().add("table-search");HBox.setHgrow(search,Priority.ALWAYS);ComboBox<String> status=new ComboBox<>(FXCollections.observableArrayList("All students","Active","Inactive"));status.setValue("All students");Button export=new Button("⇩  Export CSV");export.getStyleClass().add("outline-button");tools.getChildren().addAll(search,status,export);
        TableView<Student> table=new TableView<>();table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);table.getStyleClass().add("student-table");
        TableColumn<Student,String> name=column("STUDENT",Student::getName);TableColumn<Student,String> id=column("STUDENT ID",Student::getStudentNumber);TableColumn<Student,String> grade=column("GRADE & CLASS",s->s.getGrade()+" · "+s.getClassName());TableColumn<Student,String> email=column("EMAIL",Student::getEmail);TableColumn<Student,String> state=column("STATUS",Student::getStatus);table.getColumns().addAll(name,id,grade,email,state);table.setItems(students);VBox.setVgrow(table,Priority.ALWAYS);
        Runnable filter=()->{String q=search.getText()==null?"":search.getText().toLowerCase(Locale.ROOT);String st=status.getValue();table.setItems(students.filtered(s->(q.isBlank()||s.getName().toLowerCase(Locale.ROOT).contains(q)||s.getStudentNumber().toLowerCase(Locale.ROOT).contains(q)||s.getGrade().toLowerCase(Locale.ROOT).contains(q))&&(st.equals("All students")||s.getStatus().equals(st))));};search.textProperty().addListener((o,a,b)->filter.run());status.valueProperty().addListener((o,a,b)->filter.run());
        export.setOnAction(e->exportCsv());directory.getChildren().addAll(tools,table);page.getChildren().addAll(kpis,directory);VBox.setVgrow(directory,Priority.ALWAYS);setWorkspace(page);
    }
    private VBox miniMetric(String label,String value,String note){VBox c=new VBox(6);c.getStyleClass().add("mini-metric");c.getChildren().addAll(new Label(label),new Label(value),new Label(note));return c;}
    private TableColumn<Student,String> column(String title,java.util.function.Function<Student,String> getter){TableColumn<Student,String> c=new TableColumn<>(title);c.setCellValueFactory(cell->new javafx.beans.property.SimpleStringProperty(getter.apply(cell.getValue())));return c;}

    private void showAttendance(){VBox page=basePage();page.getChildren().add(pageHeader("SCHOOL OPERATIONS","Attendance","Track daily attendance and follow up on absences.","Mark attendance",()->showInfo("Attendance","Choose a student and record Present, Absent, Late, or Excused.")));HBox stats=new HBox(12,miniMetric("Present today","1,218","Across all grades"),miniMetric("Absent","34","Families to follow up"),miniMetric("Late arrivals","32","As of 9:00 AM"));stats.getChildren().forEach(n->HBox.setHgrow(n,Priority.ALWAYS));VBox register=panel("Daily register","Attendance records are synced with the school API when available.");TableView<Student> table=new TableView<>();table.getColumns().addAll(column("STUDENT",Student::getName),column("STUDENT ID",Student::getStudentNumber),column("GRADE / CLASS",s->s.getGrade()+" · "+s.getClassName()),column("TODAY’S STATUS",Student::getStatus));table.setItems(students);register.getChildren().add(table);VBox.setVgrow(table,Priority.ALWAYS);page.getChildren().addAll(stats,register);VBox.setVgrow(register,Priority.ALWAYS);setWorkspace(page);}
    private void showFinance(){VBox page=basePage();page.getChildren().add(pageHeader("SCHOOL OPERATIONS","Fees & finance","Monitor collections, balances, and payment activity.","Record payment",()->showInfo("Record payment","Connect this workflow to a verified payment gateway before collecting funds.")));HBox stats=new HBox(12,miniMetric("Collected this term","₦8.42m","Posted payments"),miniMetric("Outstanding","₦1.78m","Pending or overdue"),miniMetric("Collection rate","82.5%","Against term target"));stats.getChildren().forEach(n->HBox.setHgrow(n,Priority.ALWAYS));VBox panel=panel("Finance workspace","Payment records are returned by the Java service.");Button refresh=new Button("Refresh payments");refresh.getStyleClass().add("outline-button");refresh.setOnAction(e->showInfo("Payments","Use GET /api/v1/payments to load payment activity."));panel.getChildren().add(refresh);page.getChildren().addAll(stats,panel);setWorkspace(page);}
    private void showModule(String title){VBox page=basePage();page.getChildren().add(pageHeader("SCHOOL MANAGEMENT",title,"Manage your school’s "+title.toLowerCase(Locale.ROOT)+" workspace.","Add record",()->showInfo(title,"This module is ready to connect to the corresponding domain workflow.")));VBox card=panel(title+" workspace","A native JavaFX workspace for "+title.toLowerCase(Locale.ROOT)+".");card.getChildren().add(new Label("Manage records, review updates, and keep your school team in sync."));page.getChildren().add(card);setWorkspace(page);}

    private void showAddStudentDialog(){Dialog<Student> dialog=new Dialog<>();dialog.setTitle("Add student");dialog.setHeaderText("Create a student record");dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL,ButtonType.OK);Button ok=(Button)dialog.getDialogPane().lookupButton(ButtonType.OK);ok.setText("Add student");GridPane form=new GridPane();form.setHgap(12);form.setVgap(10);form.setPadding(new Insets(8));TextField first=new TextField();first.setPromptText("First name");TextField last=new TextField();last.setPromptText("Last name");TextField number=new TextField("NS-"+(2400+students.size()+1));TextField email=new TextField();email.setPromptText("student@northstar.edu");ComboBox<String> grade=new ComboBox<>(FXCollections.observableArrayList("Grade 5","Grade 6","Grade 7","Grade 8","Grade 9","Grade 10"));grade.setValue("Grade 8");TextField cls=new TextField("8A · Blue");form.addRow(0,new Label("First name"),first);form.addRow(1,new Label("Last name"),last);form.addRow(2,new Label("Student ID"),number);form.addRow(3,new Label("Email"),email);form.addRow(4,new Label("Grade"),grade);form.addRow(5,new Label("Class"),cls);dialog.getDialogPane().setContent(form);ok.disableProperty().bind(first.textProperty().isEmpty().or(last.textProperty().isEmpty()).or(number.textProperty().isEmpty()));dialog.setResultConverter(button->button==ButtonType.OK?new Student("",number.getText(),first.getText(),last.getText(),email.getText(),grade.getValue(),cls.getText(),"Active"):null);dialog.showAndWait().ifPresent(this::createStudent);
    }
    private void createStudent(Student student){api.createStudent(student).whenComplete((saved,error)->Platform.runLater(()->{if(error==null&&saved!=null){students.add(0,saved);showStudents();showInfo("Student added",saved.getName()+" is now in the student directory.");}else{Student local=new Student(UUID.randomUUID().toString(),student.getStudentNumber(),student.getFirstName(),student.getLastName(),student.getEmail(),student.getGrade(),student.getClassName(),"Active");students.add(0,local);showStudents();showInfo("Saved locally", "API unavailable; record is in this desktop session only.");}}));}
    private void refreshStudents(){api.listStudents().whenComplete((records,error)->Platform.runLater(()->{if(error==null&&!records.isEmpty()){students.setAll(records);connectionLabel.setText("● API connected");connectionLabel.getStyleClass().remove("offline");}else{connectionLabel.setText("● Demo data");connectionLabel.getStyleClass().add("offline");}}));}
    private void exportCsv(){String csv="Student ID,First name,Last name,Email,Grade,Class,Status\n"+students.stream().map(s->String.join(",",quote(s.getStudentNumber()),quote(s.getFirstName()),quote(s.getLastName()),quote(s.getEmail()),quote(s.getGrade()),quote(s.getClassName()),quote(s.getStatus()))).collect(Collectors.joining("\n"));try{java.nio.file.Files.writeString(java.nio.file.Path.of("northstar-students.csv"),csv,StandardCharsets.UTF_8);showInfo("Export complete","Saved northstar-students.csv in the current folder.");}catch(Exception ex){showInfo("Export failed",ex.getMessage());}}
    private String quote(String s){return "\""+(s==null?"":s.replace("\"","\"\""))+"\"";}
    private Label badge(String text){Label l=new Label("●  "+text);l.getStyleClass().add("status-badge");l.getStyleClass().add(text.toLowerCase(Locale.ROOT).replace(' ','-'));return l;}
    private void showInfo(String title,String message){Alert a=new Alert(Alert.AlertType.INFORMATION);a.initOwner(stage);a.setTitle("Northstar");a.setHeaderText(title);a.setContentText(message);a.showAndWait();}
    private void setWorkspace(javafx.scene.Node node){workspace.getChildren().setAll(node);}

    public static void main(String[] args){launch(args);}

    private static final class ApiClient {
        private final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        private final ObjectMapper mapper=new ObjectMapper();
        private final String base=System.getProperty("northstar.api","http://localhost:8080/api/v1");
        // Optional credentials: pass -Dnorthstar.username=<user> -Dnorthstar.password=<password> (see desktop/README.md)
        private final String username=System.getProperty("northstar.username");
        private final String password=System.getProperty("northstar.password");
        private volatile String token;
        CompletableFuture<List<Student>> listStudents(){return authed().thenCompose(t->{HttpRequest.Builder b=HttpRequest.newBuilder(URI.create(base+"/students?page=0&size=100")).timeout(Duration.ofSeconds(4)).GET();if(t!=null)b.header("Authorization","Bearer "+t);return http.sendAsync(b.build(),HttpResponse.BodyHandlers.ofString());}).thenApply(r->{if(r.statusCode()!=200)throw new RuntimeException("API status "+r.statusCode());try{JsonNode content=mapper.readTree(r.body()).path("content");List<Student> result=new ArrayList<>();for(JsonNode n:content)result.add(fromJson(n));return result;}catch(Exception e){throw new RuntimeException(e);}});}
        CompletableFuture<Student> createStudent(Student s){try{ObjectNode body=mapper.createObjectNode().put("studentNumber",s.getStudentNumber()).put("firstName",s.getFirstName()).put("lastName",s.getLastName()).put("email",s.getEmail().isBlank()?s.getStudentNumber().toLowerCase()+"@northstar.edu":s.getEmail()).put("grade",s.getGrade()).put("className",s.getClassName());return authed().thenCompose(t->{HttpRequest.Builder b=HttpRequest.newBuilder(URI.create(base+"/students")).header("Content-Type","application/json");if(t!=null)b.header("Authorization","Bearer "+t);return http.sendAsync(b.POST(HttpRequest.BodyPublishers.ofString(body.toString())).build(),HttpResponse.BodyHandlers.ofString());}).thenApply(r->{if(r.statusCode()!=201)throw new RuntimeException("Create failed: "+r.statusCode());try{return fromJson(mapper.readTree(r.body()));}catch(Exception e){throw new RuntimeException(e);}});}catch(Exception e){return CompletableFuture.failedFuture(e);}}
        /** Resolves a bearer token: already cached, or logs in when credentials were supplied. Returns null when the client runs without credentials. */
        private CompletableFuture<String> authed(){if(token!=null)return CompletableFuture.completedFuture(token);if(username==null||password==null)return CompletableFuture.completedFuture(null);try{String body=mapper.writeValueAsString(Map.of("username",username,"password",password));HttpRequest req=HttpRequest.newBuilder(URI.create(base+"/auth/login")).timeout(Duration.ofSeconds(4)).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build();return http.sendAsync(req,HttpResponse.BodyHandlers.ofString()).thenApply(r->{if(r.statusCode()==200){try{token=mapper.readTree(r.body()).path("token").asText(null);}catch(Exception ignored){}}return token;});}catch(Exception e){return CompletableFuture.completedFuture(null);}}
        private Student fromJson(JsonNode n){return new Student(n.path("id").asText(),n.path("studentNumber").asText(),n.path("firstName").asText(),n.path("lastName").asText(),n.path("email").asText(),n.path("grade").asText(),n.path("className").asText(),n.path("status").asText("ACTIVE").equals("ACTIVE")?"Active":"Inactive");}
    }

    private static final class Student {
        private final String id,studentNumber,firstName,lastName,email,grade,className,status;
        Student(String id,String studentNumber,String firstName,String lastName,String email,String grade,String className,String status){this.id=id;this.studentNumber=studentNumber;this.firstName=firstName;this.lastName=lastName;this.email=email==null?"":email;this.grade=grade;this.className=className;this.status=status;}
        String getId(){return id;}String getStudentNumber(){return studentNumber;}String getFirstName(){return firstName;}String getLastName(){return lastName;}String getName(){return firstName+" "+lastName;}String getEmail(){return email;}String getGrade(){return grade;}String getClassName(){return className;}String getStatus(){return status;}
        static List<Student> samples(){return new ArrayList<>(List.of(new Student("1","NS-2401","Olivia","Bennett","olivia.bennett@northstar.edu","Grade 8","8A · Blue","Active"),new Student("2","NS-2402","Ethan","Carter","ethan.carter@northstar.edu","Grade 6","6B · Green","Active"),new Student("3","NS-2403","Amara","Okafor","amara.okafor@northstar.edu","Grade 9","9A · Gold","Active"),new Student("4","NS-2404","Noah","Williams","noah.williams@northstar.edu","Grade 7","7C · Blue","Active"),new Student("5","NS-2405","Mia","Chen","mia.chen@northstar.edu","Grade 5","5A · Green","Active")));}
    }
}
