package com.Dao;

import com.Config.HibernateUtil;
import com.Entity.Club;
import com.Entity.Student;
import org.hibernate.Session;
import org.hibernate.Transaction;

import java.util.List;

public class ClubDAO {

    public void saveClub(Club club) {
        Transaction transaction = null;

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            session.persist(club);
            transaction.commit();
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            e.printStackTrace();
        }
    }

    public List<Club> getAllClubs() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("FROM Club", Club.class).list();
        }
    }

    public Club getClubById(int id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.find(Club.class, id);
        }
    }

    public void updateClub(Club club) {
        Transaction transaction = null;

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            Club managed = session.find(Club.class, club.getClubId());
            if (managed != null) {
                managed.setClubName(club.getClubName());
                managed.setCategory(club.getCategory());
                managed.setFacultyCoordinator(club.getFacultyCoordinator());
                managed.setMaximumMembers(club.getMaximumMembers());
                managed.setDescription(club.getDescription());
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

    public void deleteClub(int id) {
        Transaction transaction = null;

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();

            Club club = session.find(Club.class, id);

            if (club != null) {
                // Disassociate from all students to clean up student_club join table
                if (club.getStudents() != null) {
                    for (Student student : club.getStudents()) {
                        student.getClubs().remove(club);
                    }
                    club.getStudents().clear();
                }
                session.remove(club);
            }

            transaction.commit();
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            e.printStackTrace();
        }
    }
}
