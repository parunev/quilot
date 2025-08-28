package com.quilot.ui.history;

import com.quilot.audio.ouput.AudioOutputService;
import com.quilot.db.dao.InterviewDao;
import com.quilot.db.model.Interview;
import com.quilot.exceptions.DatabaseCredentialsException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.swing.*;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/**
 * Unit tests for the {@link InterviewHistoryDialog}.
 */
@ExtendWith(MockitoExtension.class)
class InterviewHistoryDialogTest {

    @Mock
    private InterviewDao mockInterviewDao;
    @Mock
    private AudioOutputService mockAudioOutputService;

    private InterviewHistoryDialog dialog;

    @Test
    @DisplayName("Should load and display interviews when DAO returns data")
    void loadInterviews_WithData_PopulatesList() throws SQLException {
        Interview interview1 = new Interview();
        interview1.setId(1);
        interview1.setTitle("Test Interview 1");
        interview1.setInterviewDate(LocalDateTime.now());

        Interview interview2 = new Interview();
        interview2.setId(2);
        interview2.setTitle("Test Interview 2");
        interview2.setInterviewDate(LocalDateTime.now());

        when(mockInterviewDao.getAllInterviews()).thenReturn(List.of(interview1, interview2));

        dialog = new InterviewHistoryDialog(null, mockInterviewDao, mockAudioOutputService);
        JList<Interview> list = dialog.getInterviewList();

        assertEquals(2, list.getModel().getSize(), "The list should contain two interviews.");
    }

    @Test
    @DisplayName("Should show an empty list when DAO throws a generic SQLException")
    void loadInterviews_WhenDaoFails_ShowsEmptyList() throws SQLException {
        when(mockInterviewDao.getAllInterviews()).thenThrow(new SQLException("Database connection failed"));

        dialog = new InterviewHistoryDialog(null, mockInterviewDao, mockAudioOutputService);
        JList<Interview> list = dialog.getInterviewList();

        assertEquals(0, list.getModel().getSize(), "The list should be empty when the DAO throws an exception.");
    }

    @Test
    @DisplayName("Should show an empty list when DAO throws DatabaseCredentialsException")
    void loadInterviews_WhenCredentialsFail_ShowsEmptyListAndHandlesException() throws SQLException {
        when(mockInterviewDao.getAllInterviews()).thenThrow(new DatabaseCredentialsException("Test credentials error"));

        assertDoesNotThrow(() -> {
            dialog = new InterviewHistoryDialog(new JFrame(), mockInterviewDao, mockAudioOutputService);
        });

        JList<Interview> list = dialog.getInterviewList();
        assertEquals(0, list.getModel().getSize(), "The list should be empty when credentials fail.");
    }

    @Test
    @DisplayName("deleteSelectedInterview should not call DAO when no item is selected")
    void deleteSelectedInterview_NoSelection_DoesNotCallDao() throws SQLException {
        Interview testInterview = new Interview();
        testInterview.setId(1);
        testInterview.setTitle("Test Title");
        testInterview.setInterviewDate(LocalDateTime.now());

        when(mockInterviewDao.getAllInterviews()).thenReturn(Collections.singletonList(testInterview));
        dialog = new InterviewHistoryDialog(new JFrame(), mockInterviewDao, mockAudioOutputService);
        dialog.getInterviewList().clearSelection();

        dialog.deleteSelectedInterview();

        verify(mockInterviewDao, never()).deleteInterview(anyInt());
    }

    @Test
    @DisplayName("deleteSelectedInterview should call DAO when item is selected and confirmed")
    void deleteSelectedInterview_WithSelectionAndConfirmation_CallsDao() throws SQLException {
        Interview interviewToDelete = new Interview();
        interviewToDelete.setId(123);
        interviewToDelete.setTitle("To Be Deleted");
        interviewToDelete.setInterviewDate(LocalDateTime.now());

        when(mockInterviewDao.getAllInterviews()).thenReturn(Collections.singletonList(interviewToDelete));
        dialog = new InterviewHistoryDialog(new JFrame(), mockInterviewDao, mockAudioOutputService);
        dialog.getInterviewList().setSelectedValue(interviewToDelete, false);

        try (MockedStatic<JOptionPane> mockedOptionPane = Mockito.mockStatic(JOptionPane.class)) {
            mockedOptionPane.when(() -> JOptionPane.showConfirmDialog(any(), any(), any(), anyInt(), anyInt()))
                    .thenReturn(JOptionPane.YES_OPTION);

            dialog.deleteSelectedInterview();

            verify(mockInterviewDao, times(1)).deleteInterview(123);
        }
    }
}
