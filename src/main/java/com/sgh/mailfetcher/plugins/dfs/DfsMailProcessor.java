package com.sgh.mailfetcher.plugins.dfs;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.sgh.mailfetcher.mail.MailAttachment;
import com.sgh.mailfetcher.processor.MailContext;
import com.sgh.mailfetcher.processor.MailProcessor;
import com.sgh.mailfetcher.processor.ProcessingResult;
import com.sgh.mailfetcher.processor.attachment.AttachmentRejectedException;
import com.sgh.mailfetcher.processor.builtin.AttachmentCollector;
import com.sgh.mailfetcher.processor.rule.RuleViolation;
import com.sgh.mailfetcher.support.FileNameGenerator;
import com.sgh.mailfetcher.support.SafePaths;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * {@code dfs}: DFS invoice mailbox, ported from the DPP {@code MailProcessorDfs}.
 * <ol>
 * <li><b>Master data</b> (if enabled): a mail with a CSV attachment is master data. The CSVs are written to the
 * master-data folder under their original name (replacing an older file), rules and PDFs are ignored, and the
 * mail succeeds.</li>
 * <li><b>Invoice</b>: the job's rule chain (attachment / PDF / mixed checks with their bounce codes), then every
 * PDF is validated (special characters, empty, password protected, invalid) before anything is written; the first
 * failing PDF rejects the mail. Valid mails are collected like {@code attachment-collector}: PDFs to
 * {@code data/<emailName>/}, EML to {@code park/}, signal file last.</li>
 * </ol>
 * Differences to DPP (agreed): a master-data mail is SUCCEEDED (DPP archived it as FAIL_BUSINESS), and only the
 * configured special characters are rejected (DPP always added '&amp;').
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DfsMailProcessor implements MailProcessor<DfsSettings> {

	public static final String TYPE = "dfs";

	private final AttachmentCollector collector;
	private final DfsPdfValidator pdfValidator;
	private final FileNameGenerator fileNames;

	@Override
	public String type() {
		return TYPE;
	}

	@Override
	public Class<DfsSettings> settingsType() {
		return DfsSettings.class;
	}

	@Override
	public ProcessingResult process(final MailContext context, final DfsSettings settings) throws IOException {
		if (settings.getMasterData().isEnabled()) {
			final Set<String> masterDataExtensions = settings.getMasterData().extensionSet();
			final List<MailAttachment> masterData = context.getMail().getAttachments().stream()
					.filter(attachment -> masterDataExtensions.contains(attachment.getExtension()))
					.toList();
			if (!masterData.isEmpty()) {
				return processMasterData(context, settings, masterData);
			}
		}
		return processInvoice(context, settings);
	}

	private ProcessingResult processInvoice(final MailContext context, final DfsSettings settings) throws IOException {
		final Optional<RuleViolation> violation = context.getRules().check(context.getMail());
		if (violation.isPresent()) {
			log.info("[{}] mail {} rejected by rule {}: {}", context.getJobName(), context.getMail().describe(),
					violation.get().getRuleType(), violation.get().getMessage());
			return ProcessingResult.rejected(violation.get().getCode(), violation.get().getMessage());
		}
		if (settings.getPdf().isEnabled()) {
			final Optional<ProcessingResult> rejected = validatePdfs(context, settings.getPdf());
			if (rejected.isPresent()) {
				return rejected.get();
			}
		}
		return collector.collect(context, settings);
	}

	/** validates every PDF before anything is written, like DPP; the first failing PDF decides the bounce */
	private Optional<ProcessingResult> validatePdfs(final MailContext context, final DfsSettings.PdfValidation pdf)
			throws IOException {
		final String extension = pdf.normalizedExtension();
		final Path workDir = context.getJobWorkspace().resolve("tmp");
		int index = 0;
		for (final MailAttachment attachment : context.getMail().getAttachments()) {
			if (!extension.equals(attachment.getExtension())) {
				continue;
			}
			index++;
			final String fileName = fileNames.attachmentFileName(context.getProcessedAt(), attachment.getFileName(), index);
			try {
				pdfValidator.validate(attachment, fileName, pdf, workDir);
			} catch (AttachmentRejectedException e) {
				log.info("[{}] mail {} rejected: {}", context.getJobName(), context.getMail().describe(), e.getMessage());
				return Optional.of(ProcessingResult.rejected(e.getCode(), e.getMessage()));
			}
		}
		return Optional.empty();
	}

	private ProcessingResult processMasterData(final MailContext context, final DfsSettings settings,
			final List<MailAttachment> files) throws IOException {
		final Path directory = Path.of(settings.getMasterData().getOutputDir());
		Files.createDirectories(directory);
		final List<Path> written = new ArrayList<>();
		for (final MailAttachment attachment : files) {
			written.add(replace(directory, SafePaths.sanitizeFileName(attachment.getFileName()), attachment));
		}
		if (settings.isSaveEml()) {
			written.add(collector.saveEml(context, settings));
		}
		log.info("[{}] mail {} is master data: {} file(s) written to {}", context.getJobName(),
				context.getMail().describe(), files.size(), directory);
		return ProcessingResult.succeeded(written);
	}

	/**
	 * writes to a hidden temporary file in the same directory, then replaces the target in one step, so an
	 * importer never reads a half written file
	 */
	private static Path replace(final Path directory, final String fileName, final MailAttachment attachment)
			throws IOException {
		final Path target = SafePaths.resolveInside(directory, fileName);
		final Path temporary = SafePaths.resolveInside(directory, "." + fileName + "." + UUID.randomUUID() + ".part");
		try {
			attachment.saveTo(temporary);
			try {
				Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (AtomicMoveNotSupportedException e) {
				Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
			}
			return target;
		} finally {
			Files.deleteIfExists(temporary);
		}
	}
}
