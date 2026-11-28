package com.devsecops.taskmanager.dto;

import com.devsecops.taskmanager.model.TaskPriority;
import com.devsecops.taskmanager.model.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TaskRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 100, message = "Title must not exceed 100 characters")
        String title,

        @Size(max = 500, message = "Description must not exceed 500 characters")
        String description,

        TaskStatus status,

        TaskPriority priority
) {
}
