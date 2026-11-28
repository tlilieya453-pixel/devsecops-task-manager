package com.devsecops.taskmanager.service;

import com.devsecops.taskmanager.dto.TaskRequest;
import com.devsecops.taskmanager.dto.TaskResponse;
import com.devsecops.taskmanager.exception.ResourceNotFoundException;
import com.devsecops.taskmanager.model.Task;
import com.devsecops.taskmanager.model.TaskPriority;
import com.devsecops.taskmanager.model.TaskStatus;
import com.devsecops.taskmanager.repository.TaskRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @InjectMocks
    private TaskService taskService;

    @Test
    void createTaskAppliesDefaultsAndTrimsFields() {
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> {
            Task saved = inv.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        TaskRequest request = new TaskRequest("  Setup CI  ", "  Configure Jenkins  ", null, null);
        TaskResponse response = taskService.createTask(request);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.title()).isEqualTo("Setup CI");
        assertThat(response.description()).isEqualTo("Configure Jenkins");
        assertThat(response.status()).isEqualTo(TaskStatus.TODO);
        assertThat(response.priority()).isEqualTo(TaskPriority.MEDIUM);
    }

    @Test
    void getAllTasksFiltersByStatusWhenProvided() {
        Task doneTask = new Task();
        doneTask.setId(2L);
        doneTask.setTitle("Write Dockerfile");
        doneTask.setStatus(TaskStatus.DONE);
        doneTask.setPriority(TaskPriority.HIGH);

        when(taskRepository.findByStatus(TaskStatus.DONE)).thenReturn(List.of(doneTask));

        List<TaskResponse> result = taskService.getAllTasks(TaskStatus.DONE);
        assertThat(result).hasSize(1);
        assertThat(result.get(0).title()).isEqualTo("Write Dockerfile");
    }

    @Test
    void updateTaskUpdatesExistingRecord() {
        Task existing = new Task();
        existing.setId(3L);
        existing.setTitle("Old Title");
        existing.setStatus(TaskStatus.TODO);
        existing.setPriority(TaskPriority.LOW);

        when(taskRepository.findById(3L)).thenReturn(Optional.of(existing));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        TaskRequest update = new TaskRequest("New Title", "Updated desc", TaskStatus.IN_PROGRESS, TaskPriority.HIGH);
        TaskResponse response = taskService.updateTask(3L, update);

        assertThat(response.title()).isEqualTo("New Title");
        assertThat(response.status()).isEqualTo(TaskStatus.IN_PROGRESS);
        assertThat(response.priority()).isEqualTo(TaskPriority.HIGH);
    }

    @Test
    void getTaskByIdThrowsWhenMissing() {
        when(taskRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.getTaskById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void deleteTaskDeletesExistingRecord() {
        Task existing = new Task();
        existing.setId(4L);
        when(taskRepository.findById(4L)).thenReturn(Optional.of(existing));

        taskService.deleteTask(4L);

        verify(taskRepository).delete(existing);
    }
}
