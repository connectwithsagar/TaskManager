package com.example.taskmanager.service;

import com.example.taskmanager.dto.TaskDto;
import com.example.taskmanager.dto.TaskRequest;
import com.example.taskmanager.exception.ResourceNotFoundException;
import com.example.taskmanager.model.Task;
import com.example.taskmanager.model.User;
import com.example.taskmanager.repository.TaskRepository;
import com.example.taskmanager.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class TaskServiceImpl implements TaskService {

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private UserRepository userRepository;

    private TaskDto convertToDto(Task task) {
        TaskDto dto = new TaskDto();
        dto.setId(task.getId());
        dto.setTitle(task.getTitle());
        dto.setDescription(task.getDescription());
        dto.setPriority(task.getPriority());
        dto.setStatus(task.getStatus());
        dto.setDueDate(task.getDueDate());

        if (task.getOwner() != null) {
            dto.setOwnerUsername(task.getOwner().getUsername());
        }

        List<String> collabNames = task.getCollaborators()
                .stream()
                .map(User::getUsername)
                .collect(Collectors.toList());

        dto.setCollaborators(collabNames);

        return dto;
    }

    @Override
    public List<TaskDto> getAllTasksForUser(String username) {
        User user = userRepository.findByUsername(username).orElseThrow(() -> new ResourceNotFoundException("Resource not found"));
        Set<Task> allTasks = new HashSet<>();
        allTasks.addAll(taskRepository.findByOwner(user));
        allTasks.addAll(taskRepository.findByCollaboratorsContaining(user));

        return allTasks.stream().sorted(Comparator.comparing(Task::getDueDate, Comparator.nullsLast(Comparator.naturalOrder())).thenComparing(Task::getId)).map(this::convertToDto).collect(Collectors.toList());
    }

    @Override
    public TaskDto getTaskByIdForUser(Long taskId, String username) {
        Task task = taskRepository.findById(taskId).orElseThrow(() -> new ResourceNotFoundException("Resource not found"));
        if (!username.equals(task.getOwner() == null ? null : task.getOwner().getUsername()) &&
                task.getCollaborators().stream().noneMatch(u -> u.getUsername().equals(username))) {
            throw new ResourceNotFoundException("Resource not found");
        }
        return convertToDto(task);
    }

    @Override
    @Transactional
    public TaskDto createTask(TaskRequest request, String username) {
        Task task = new Task(request.title().trim(), request.description(), request.priority(), request.status(), request.dueDate());
        User owner = userRepository.findByUsername(username).orElseThrow(() -> new ResourceNotFoundException("Resource not found"));
        task.setOwner(owner);
        Task saved = taskRepository.save(task);
        return convertToDto(saved);
    }

    @Override
    public TaskDto updateTask(Long taskId, TaskRequest updatedTask, String username) {
        Task task = taskRepository.findById(taskId).orElseThrow(() -> new ResourceNotFoundException("Resource not found"));
        if (!username.equals(task.getOwner() == null ? null : task.getOwner().getUsername())) {
            throw new ResourceNotFoundException("Resource not found");
        }

        task.setTitle(updatedTask.title().trim());
        task.setDescription(updatedTask.description());
        task.setPriority(updatedTask.priority());
        task.setStatus(updatedTask.status());
        task.setDueDate(updatedTask.dueDate());

        return convertToDto(taskRepository.save(task));
    }

    @Override
    public void deleteTask(Long taskId, String username) {
        Task task = taskRepository.findById(taskId).orElseThrow(() -> new ResourceNotFoundException("Resource not found"));
        if (!username.equals(task.getOwner() == null ? null : task.getOwner().getUsername())) {
            throw new ResourceNotFoundException("Resource not found");
        }
        taskRepository.delete(task);
    }

    @Override
    public TaskDto addCollaborator(Long taskId, String collaboratorUsername, String ownerUsername) {
        Task task = taskRepository.findById(taskId).orElseThrow(() -> new ResourceNotFoundException("Resource not found"));
        if (!ownerUsername.equals(task.getOwner() == null ? null : task.getOwner().getUsername())) {
            throw new ResourceNotFoundException("Resource not found");
        }

        if (ownerUsername.equals(collaboratorUsername)) throw new IllegalArgumentException("Owner cannot be a collaborator.");
        User collab = userRepository.findByUsername(collaboratorUsername).orElseThrow(() -> new ResourceNotFoundException("Resource not found"));
        task.getCollaborators().add(collab);
        return convertToDto(taskRepository.save(task));
    }
}
