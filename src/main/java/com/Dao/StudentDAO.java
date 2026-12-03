package com.Dao;

import com.Config.HibernateUtil;
import com.Entity.Student;

import org.hibernate.Session;
import org.hibernate.Transaction;

import java.util.List;

public class StudentDAO {

    // Register Student
    public void saveStudent(Student student) {
        Transaction transaction = null;

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();

            session.persist(student);

            transaction.commit();
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            e.printStackTrace();
        }
    }

    // Get All Students
    public List<Student> getAllStudents() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                    "FROM Student", Student.class
            ).list();
        }
    }

    // Get Student By ID
    public Student getStudentById(int id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.find(Student.class, id);
        }
    }

    // Update Student (clubs/memberships are kept as they are)
    public void updateStudent(Student student) {
        Transaction transaction = null;

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();

            Student managed = session.find(Student.class, student.getStudentId());

            if (managed != null) {
                managed.setStudentName(student.getStudentName());
                managed.setEmail(student.getEmail());
                managed.setPassword(student.getPassword());
                managed.setCourse(student.getCourse());
                managed.setYearOfStudy(student.getYearOfStudy());
                transaction.commit();
            } else {
                transaction.rollback();
            }
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            e.printStackTrace();
        }
    }

    // Delete Student
    public void deleteStudent(int id) {
        Transaction transaction = null;

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();

            Student student = session.find(Student.class, id);

            if (student != null) {
                if (student.getClubs() != null) {
                    student.getClubs().clear();
                }
                session.remove(student);
            }

            transaction.commit();
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            e.printStackTrace();
        }
    }

    // Find Student By Email (Login)
    public Student getStudentByEmail(String email) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                            "FROM Student WHERE email = :email",
                            Student.class
                    )
                    .setParameter("email", email)
                    .uniqueResult();
        }
    }
}
