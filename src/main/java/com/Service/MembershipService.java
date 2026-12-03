package com.Service;

import com.Dao.MembershipDAO;
import com.Entity.Club;

import java.util.List;
import java.util.Set;

public class MembershipService {

    private MembershipDAO membershipDAO = new MembershipDAO();

    // Join Multiple Clubs
    public boolean joinClubs(int studentId, List<Integer> clubIds) {
        return membershipDAO.joinClubs(studentId, clubIds);
    }

    // Get Student's Joined Clubs
    public Set<Club> getJoinedClubs(int studentId) {
        return membershipDAO.getJoinedClubs(studentId);
    }

    // Leave Club
    public boolean leaveClub(int studentId, int clubId) {
        return membershipDAO.leaveClub(studentId, clubId);
    }
}