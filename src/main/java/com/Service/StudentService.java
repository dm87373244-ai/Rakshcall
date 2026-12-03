package com.Service;

import com.Dao.StudentDAO;
import com.Entity.Student;

import java.util.List;

public class StudentService {

    private StudentDAO studentDAO = new StudentDAO();

    // Register Student
    public void registerStudent(Student student) {
        studentDAO.saveStudent(student);
    }

    // Get All Students
    public List<Student> getAllStudents() {
        return studentDAO.getAllStudents();
    }

    // Get Student By ID
    public Student getStudentById(int id) {
        return studentDAO.getStudentById(id);
    }

    // Update Student
    public void updateStudent(Student student) {
        studentDAO.updateStudent(student);
    }

    // Delete Student
    public void deleteStudent(int id) {
        studentDAO.deleteStudent(id);
    }

    // Find Student By Email
    public Student getStudentByEmail(String email) {
        return studentDAO.getStudentByEmail(email);
    }
}