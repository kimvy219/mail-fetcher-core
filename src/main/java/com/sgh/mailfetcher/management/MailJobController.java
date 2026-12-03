package com.sgh.mailfetcher.management;

import java.util.List;
import java.util.Map;

import org.quartz.SchedulerException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

/** Management API, protected by the {@code X-API-Key} header ({@link ApiKeyFilter}). */
@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
public class MailJobController {

	private final MailJobManagementService service;

	@GetMapping
	public List<JobStatusView> list() throws SchedulerException {
		return service.list();
	}

	@GetMapping("/{name}")
	public JobStatusView get(@PathVariable final String name) throws SchedulerException {
		return service.get(name);
	}

	@PostMapping("/{name}/pause")
	public JobStatusView pause(@PathVariable final String name) throws SchedulerException {
		return service.pause(name);
	}

	@PostMapping("/{name}/resume")
	public JobStatusView resume(@PathVariable final String name) throws SchedulerException {
		return service.resume(name);
	}

	@PostMapping("/{name}/trigger")
	public ResponseEntity<Map<String, String>> trigger(@PathVariable final String name) throws SchedulerException {
		service.trigger(name);
		return ResponseEntity.status(HttpStatus.ACCEPTED).body(Map.of("message", "run of job '" + name + "' triggered"));
	}

	@GetMapping("/{name}/checkpoints")
	public List<CheckpointView> checkpoints(@PathVariable final String name) {
		return service.checkpoints(name);
	}
}
