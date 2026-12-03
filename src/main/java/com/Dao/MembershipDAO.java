package com.Dao;

import com.Config.HibernateUtil;
import com.Entity.Student;
import com.Entity.Club;

import org.hibernate.Session;
import org.hibernate.Transaction;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MembershipDAO {

    public boolean joinClubs(int studentId, List<Integer> clubIds) {
        Transaction transaction = null;

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {

            transaction = session.beginTransaction();

            Student student = session.find(Student.class, studentId);

            if (student == null) {
                transaction.rollback();
                return false;
            }

            if (student.getClubs() == null) {
                student.setClubs(new HashSet<>());
            }

            for (Integer clubId : clubIds) {

                Club club = session.find(Club.class, clubId);

                if (club == null) {
                    // Invalid club ID — skip karo
                    continue;
                }

                // Prevent duplicate membership
                if (student.getClubs().contains(club)) {
                    continue;
                }

                // Check club capacity — full hai toh skip karo
                if (club.getStudents() != null && club.getStudents().size() >= club.getMaximumMembers()) {
                    continue;
                }

                student.getClubs().add(club);
                if (club.getStudents() != null) {
                    club.getStudents().add(student);
                }
            }

            transaction.commit();

            return true;

        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }

            e.printStackTrace();
            return false;
        }
    }

    public Set<Club> getJoinedClubs(int studentId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {

            Student student = session.createQuery(
                            "SELECT DISTINCT s FROM Student s " +
                                    "LEFT JOIN FETCH s.clubs WHERE s.studentId = :id",
                            Student.class)
                    .setParameter("id", studentId)
                    .uniqueResult();

            if (student == null || student.getClubs() == null) {
                return new HashSet<>();
            }

            return new HashSet<>(student.getClubs());
        }
    }

    public boolean leaveClub(int studentId, int clubId) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();

            Student student = session.find(Student.class, studentId);
            Club club = session.find(Club.class, clubId);

            if (student != null && club != null) {
                if (student.getClubs() != null) {
                    student.getClubs().remove(club);
                }
                if (club.getStudents() != null) {
                    club.getStudents().remove(student);
                }
                transaction.commit();
                return true;
            }

            if (transaction != null) {
                transaction.rollback();
            }
            return false;
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            e.printStackTrace();
            return false;
        }
    }
}