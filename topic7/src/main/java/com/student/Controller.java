package com.student;

import javafx.collections.*;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import java.sql.*;

public class Controller {

    @FXML private TextField txtName;
    @FXML private TextField txtCourse;
    @FXML private ChoiceBox<YearLevel> cbYear;

    @FXML private TableView<Student> table;
    @FXML private TableColumn<Student, Integer> colId;
    @FXML private TableColumn<Student, String>  colName;
    @FXML private TableColumn<Student, String>  colCourse;
    @FXML private TableColumn<Student, String>  colYear;

    private ObservableList<Student> list = FXCollections.observableArrayList();
    private Connection conn;
    private int selectedId = -1;

    @FXML
    public void initialize() {
        cbYear.getItems().setAll(YearLevel.values());

        colId.setCellValueFactory(d -> d.getValue().idProperty().asObject());
        colName.setCellValueFactory(d -> d.getValue().nameProperty());
        colCourse.setCellValueFactory(d -> d.getValue().courseProperty());
        colYear.setCellValueFactory(d -> d.getValue().yearLevelProperty());

        try {
            conn = DBConnection.connect();
            initializeDatabase();
        } catch (SQLException e) {
            showAlert("Database connection failed:\n" + e.getMessage());
            setFormDisabled(true);
            e.printStackTrace();
            return;
        }

        loadData();

        table.setOnMouseClicked(e -> {
            Student s = table.getSelectionModel().getSelectedItem();
            if (s != null) {
                selectedId = s.getId();
                txtName.setText(s.getName());
                txtCourse.setText(s.getCourse());
                for (YearLevel y : YearLevel.values())
                    if (y.toString().equals(s.getYearLevel()))
                        cbYear.setValue(y);
            }
        });
    }

    private void initializeDatabase() throws SQLException {
        String sql = """
                CREATE TABLE IF NOT EXISTS students (
                    id SERIAL PRIMARY KEY,
                    name VARCHAR(100) NOT NULL,
                    course VARCHAR(100) NOT NULL,
                    year_level VARCHAR(20) NOT NULL
                )
                """;
        try (Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(sql);
        }
    }

    private void loadData() {
        list.clear();
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM students ORDER BY id")) {
            while (rs.next())
                list.add(new Student(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("course"),
                        rs.getString("year_level")
                ));
            table.setItems(list);
        } catch (SQLException e) {
            showAlert("Could not load students:\n" + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void addStudent() {
        if (txtName.getText().isEmpty() || txtCourse.getText().isEmpty() || cbYear.getValue() == null) {
            showAlert("Please fill in all fields.");
            return;
        }
        try (PreparedStatement pst = conn.prepareStatement(
                "INSERT INTO students(name, course, year_level) VALUES (?, ?, ?)")) {
            pst.setString(1, txtName.getText());
            pst.setString(2, txtCourse.getText());
            pst.setString(3, cbYear.getValue().toString());
            pst.executeUpdate();
            loadData(); clearFields();
        } catch (SQLException e) {
            showAlert("Could not add student:\n" + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void updateStudent() {
        if (selectedId == -1) { showAlert("Select a student first."); return; }
        if (txtName.getText().isEmpty() || txtCourse.getText().isEmpty() || cbYear.getValue() == null) {
            showAlert("Please fill in all fields.");
            return;
        }
        try (PreparedStatement pst = conn.prepareStatement(
                "UPDATE students SET name=?, course=?, year_level=? WHERE id=?")) {
            pst.setString(1, txtName.getText());
            pst.setString(2, txtCourse.getText());
            pst.setString(3, cbYear.getValue().toString());
            pst.setInt(4, selectedId);
            pst.executeUpdate();
            loadData(); clearFields();
        } catch (SQLException e) {
            showAlert("Could not update student:\n" + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void deleteStudent() {
        if (selectedId == -1) { showAlert("Select a student first."); return; }
        try (PreparedStatement pst = conn.prepareStatement("DELETE FROM students WHERE id=?")) {
            pst.setInt(1, selectedId);
            pst.executeUpdate();
            loadData(); clearFields();
        } catch (SQLException e) {
            showAlert("Could not delete student:\n" + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void clearFields() {
        txtName.clear(); txtCourse.clear();
        cbYear.setValue(null); selectedId = -1;
    }

    private void showAlert(String msg) {
        new Alert(Alert.AlertType.WARNING, msg, ButtonType.OK).showAndWait();
    }

    private void setFormDisabled(boolean disabled) {
        txtName.setDisable(disabled);
        txtCourse.setDisable(disabled);
        cbYear.setDisable(disabled);
        table.setDisable(disabled);
    }
}
