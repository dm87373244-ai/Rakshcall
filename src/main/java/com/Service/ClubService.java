package com.Service;

import com.Dao.ClubDAO;
import com.Entity.Club;

import java.util.List;

public class ClubService {

    private ClubDAO clubDAO = new ClubDAO();

    // Add Club
    public void addClub(Club club) {
        clubDAO.saveClub(club);
    }

    // Get All Clubs
    public List<Club> getAllClubs() {
        return clubDAO.getAllClubs();
    }

    // Get Club By ID
    public Club getClubById(int id) {
        return clubDAO.getClubById(id);
    }

    // Update Club
    public void updateClub(Club club) {
        clubDAO.updateClub(club);
    }

    // Delete Club
    public void deleteClub(int id) {
        clubDAO.deleteClub(id);
    }
}