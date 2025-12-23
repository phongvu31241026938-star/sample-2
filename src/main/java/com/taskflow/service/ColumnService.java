package com.taskflow.service;

import com.taskflow.dao.ColumnDAO;
import com.taskflow.model.Column;

import java.sql.SQLException;
import java.util.List;

public class ColumnService {
    private final ColumnDAO columnDAO;

    public ColumnService() {
        this.columnDAO = new ColumnDAO();
    }

    public Column createColumn(Integer boardId, String name) throws SQLException {
        Column column = new Column();
        column.setBoardId(boardId);
        column.setName(name);
        column.setPosition(getNextPosition(boardId));
        return columnDAO.create(column);
    }

    public Column getColumn(Integer id) throws SQLException {
        return columnDAO.findById(id);
    }

    public List<Column> getBoardColumns(Integer boardId) throws SQLException {
        return columnDAO.findByBoardId(boardId);
    }

    public void updateColumn(Column column) throws SQLException {
        columnDAO.update(column);
    }

    public void deleteColumn(Integer id) throws SQLException {
        columnDAO.delete(id);
    }

    /**
     * Reorder columns within a board.
     * Uses transaction-safe DAO operation to ensure consistent ordering.
     * 
     * @param boardId the board ID
     * @param orderedColumnIds list of column IDs in desired order (0-based positions)
     * @throws IllegalArgumentException if boardId is null or orderedColumnIds is empty
     * @throws SQLException if database error occurs
     */
    public void reorderColumns(Integer boardId, List<Integer> orderedColumnIds) throws SQLException {
        if (boardId == null) {
            throw new IllegalArgumentException("boardId is required");
        }
        if (orderedColumnIds == null || orderedColumnIds.isEmpty()) {
            throw new IllegalArgumentException("orderedColumnIds cannot be empty");
        }
        columnDAO.reorderColumns(boardId, orderedColumnIds);
    }

    private int getNextPosition(Integer boardId) throws SQLException {
        List<Column> columns = columnDAO.findByBoardId(boardId);
        return columns.size();
    }
}
