package com.taskflow.service;

import com.taskflow.dao.BoardDAO;
import com.taskflow.model.Board;

import java.sql.SQLException;
import java.util.List;

public class BoardService {
    private final BoardDAO boardDAO;

    public BoardService() {
        this.boardDAO = new BoardDAO();
    }

    public Board createBoard(String name) throws SQLException {
        return boardDAO.create(name);
    }

    public Board getBoard(Integer id) throws SQLException {
        return boardDAO.findById(id);
    }

    public List<Board> getBoards() throws SQLException {
        return boardDAO.findAll();
    }

    public void updateBoard(Board board) throws SQLException {
        boardDAO.update(board);
    }

    public void deleteBoard(Integer id) throws SQLException {
        boardDAO.delete(id);
    }
}
