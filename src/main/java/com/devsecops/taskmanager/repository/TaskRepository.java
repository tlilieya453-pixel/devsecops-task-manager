package com.devsecops.taskmanager.repository;

import com.devsecops.taskmanager.model.Task;
import com.devsecops.taskmanager.model.TaskStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskRepository extends JpaRepository<Task, Long> {
    List<Task> findByStatus(TaskStatus status);
}
