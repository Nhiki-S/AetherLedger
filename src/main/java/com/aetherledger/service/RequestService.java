package com.aetherledger.service;

import com.aetherledger.entity.*;
import com.aetherledger.repository.*;
import com.aetherledger.dto.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
public class RequestService {

    private final ServiceRequestRepository requests;
    private final AuditLogRepository audits;
    private final UserRepository users;

    public RequestService(
            ServiceRequestRepository requests,
            AuditLogRepository audits,
            UserRepository users) {

        this.requests = requests;
        this.audits = audits;
        this.users = users;
    }

    private boolean isAdmin(User user) {
        return "ADMIN".equals(user.role);
    }

    private void requireAdmin(User user) {
        if (!isAdmin(user)) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Administrator access required"
            );
        }
    }

    private ServiceRequest findRequest(Long id) {
        return requests.findById(id)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Request not found"
                )
            );
    }

    private void checkAccess(
            ServiceRequest request, User user) {

        if (!isAdmin(user)
            && !Objects.equals(request.createdBy, user.id)
            && !Objects.equals(request.assignedTo, user.id)) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Access denied"
            );
        }
    }

    private void audit(
            Long requestId,
            Long userId,
            String action,
            String details) {

        AuditLog log = new AuditLog();

        log.requestId = requestId;
        log.performedBy = userId;
        log.action = action;
        log.details = details;

        audits.save(log);
    }

    @Transactional
    public ServiceRequest create(
            CreateRequest input, User user) {

        ServiceRequest request = new ServiceRequest();

        request.title = input.title().trim();
        request.description = input.description().trim();
        request.category = input.category();
        request.priority = input.priority();
        request.status = "OPEN";
        request.createdBy = user.id;

        ServiceRequest saved = requests.save(request);

        audit(saved.id, user.id,
            "CREATED", "Service request created");

        return saved;
    }

    public List<ServiceRequest> list(
            User user,
            String status,
            String priority,
            String search) {

        String keyword = search == null
            ? ""
            : search.toLowerCase(Locale.ROOT);

        return requests.findAll().stream()

            .filter(r -> isAdmin(user)
                || Objects.equals(r.createdBy, user.id)
                || Objects.equals(r.assignedTo, user.id))

            .filter(r -> status == null
                || status.isBlank()
                || r.status.equalsIgnoreCase(status))

            .filter(r -> priority == null
                || priority.isBlank()
                || r.priority.equalsIgnoreCase(priority))

            .filter(r ->
                r.title.toLowerCase(Locale.ROOT)
                    .contains(keyword)
                || r.description.toLowerCase(Locale.ROOT)
                    .contains(keyword))

            .sorted(Comparator.comparing(
                (ServiceRequest r) -> r.createdAt
            ).reversed())

            .toList();
    }

    public ServiceRequest get(Long id, User user) {

        ServiceRequest request = findRequest(id);

        checkAccess(request, user);

        return request;
    }

    @Transactional
    public ServiceRequest assign(
            Long id, Long assigneeId, User user) {

        requireAdmin(user);

        ServiceRequest request = findRequest(id);

        if (!"OPEN".equals(request.status)
            && !"IN_PROGRESS".equals(request.status)) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Cannot assign completed requests"
            );
        }

        User assignee = users.findById(assigneeId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Assignee not found"
                )
            );

        request.assignedTo = assignee.id;

        ServiceRequest saved = requests.save(request);

        audit(id, user.id, "ASSIGNED",
            "Assigned to " + assignee.name);

        return saved;
    }

    @Transactional
    public ServiceRequest updateStatus(
            Long id, String nextStatus, User user) {

        ServiceRequest request = findRequest(id);

        checkAccess(request, user);

        boolean assigned = Objects.equals(
            request.assignedTo, user.id
        );

        boolean creator = Objects.equals(
            request.createdBy, user.id
        );

        String oldStatus = request.status;

        boolean allowed = switch (oldStatus) {

            case "OPEN" ->
                nextStatus.equals("IN_PROGRESS")
                && request.assignedTo != null
                && (isAdmin(user) || assigned);

            case "IN_PROGRESS" ->
                nextStatus.equals("RESOLVED")
                && (isAdmin(user) || assigned);

            case "RESOLVED" ->
                nextStatus.equals("CLOSED")
                && (isAdmin(user) || creator);

            default -> false;
        };

        if (!allowed) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Invalid or unauthorized status transition"
            );
        }

        request.status = nextStatus;

        ServiceRequest saved = requests.save(request);

        audit(id, user.id, "STATUS_CHANGED",
            oldStatus + " -> " + nextStatus);

        return saved;
    }

    public List<AuditLog> history(
            Long id, User user) {

        ServiceRequest request = findRequest(id);

        checkAccess(request, user);

        return audits
            .findByRequestIdOrderByTimestampDesc(id);
    }

    public Map<String, Long> dashboard(User user) {

        List<ServiceRequest> visible =
            list(user, null, null, null);

        Map<String, Long> result =
            new LinkedHashMap<>();

        result.put("total", (long) visible.size());

        for (String status : List.of(
                "OPEN", "IN_PROGRESS",
                "RESOLVED", "CLOSED")) {

            result.put(status,
                visible.stream()
                    .filter(r -> r.status.equals(status))
                    .count()
            );
        }

        result.put("critical",
            visible.stream()
                .filter(r -> "CRITICAL".equals(r.priority))
                .filter(r -> !"CLOSED".equals(r.status))
                .count()
        );

        return result;
    }

    public List<Map<String, Object>> listUsers(User user) {

        requireAdmin(user);

        return users.findAll().stream()
            .map(u -> Map.<String, Object>of(
                "id", u.id,
                "name", u.name,
                "email", u.email,
                "role", u.role
            ))
            .toList();
    }
}