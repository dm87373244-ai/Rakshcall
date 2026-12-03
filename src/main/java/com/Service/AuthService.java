package com.Service;

import com.Dao.StudentDAO;
import com.Entity.Student;

public class AuthService {

    private StudentDAO studentDAO = new StudentDAO();

    public Student login(String email, String password) {
        if (email == null || password == null) {
            return null;
        }

        Student student = studentDAO.getStudentByEmail(email.trim());

        if (student != null && student.getPassword() != null && student.getPassword().equals(password)) {
            return student;
        }

        return null;
    }
}