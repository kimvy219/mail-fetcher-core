package com.sgh.mailfetcher.management;

import org.quartz.SchedulerException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.sgh.mailfetcher.engine.JobNotFoundException;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice(assignableTypes = MailJobController.class)
public class ApiExceptionHandler {

	@ExceptionHandler(JobNotFoundException.class)
	ProblemDetail notFound(final JobNotFoundException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
	}

	@ExceptionHandler(IllegalStateException.class)
	ProblemDetail conflict(final IllegalStateException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
	}

	@ExceptionHandler(SchedulerException.class)
	ProblemDetail scheduler(final SchedulerException e) {
		log.error("scheduler error", e);
		return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "scheduler error: " + e.getMessage());
	}
}
