/*******************************************************************************
 * Copyright 2020 SAP
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy at http://www.apache.org/licenses/LICENSE-2.0
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *******************************************************************************/
package com.hybris.hyeclipse.impex.lsp;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;

import com.hybris.hyeclipse.impex.ls.types.HoverDocumentation;

/** Supplies a bundled catalog and refreshes a validated workspace cache in the background. */
public final class HoverDocumentationRepository implements AutoCloseable {

	private static final int MAX_BYTES = 256 * 1024;
	private static final String REMOTE = "https://mikolayek.github.io/hybris-commerce-eclipse-plugin/" //$NON-NLS-1$
			+ "com.hybris.hyeclipse.impex.ls/src/com/hybris/hyeclipse/impex/ls/types/hover-documentation.properties"; //$NON-NLS-1$
	private final HoverDocumentation bundled = HoverDocumentation.bundled();
	private volatile HoverDocumentation current = bundled;
	private volatile boolean closed;
	private Job refresh;

	/** @return current immutable snapshot; never performs network or disk I/O */
	public HoverDocumentation get() {
		return current;
	}

	/** Starts a single background cache restore and HTTPS refresh for this connection. */
	public synchronized void start(final Path cache) {
		if (refresh != null || closed) {
			return;
		}
		refresh = new Job("Refresh ImpEx hover documentation") { //$NON-NLS-1$
			@Override
			protected IStatus run(final IProgressMonitor monitor) {
				try {
					if (Files.isRegularFile(cache)) {
						try (InputStream input = Files.newInputStream(cache)) {
							accept(input, null);
						} catch (final IOException e) {
							// Ignore a corrupt cache and retain the bundled catalog.
						}
					}
					if (!closed && !monitor.isCanceled()) {
						final HttpURLConnection connection = (HttpURLConnection) URI.create(REMOTE).toURL().openConnection();
						connection.setInstanceFollowRedirects(false);
						connection.setConnectTimeout(3000);
						connection.setReadTimeout(3000);
						try {
							if (connection.getResponseCode() == HttpURLConnection.HTTP_OK) {
								try (InputStream input = connection.getInputStream()) {
									accept(input, cache);
								}
							}
						} finally {
							connection.disconnect();
						}
					}
				} catch (final IOException | RuntimeException e) {
					// Offline, invalid or unwritable updates leave the last good snapshot in place.
				}
				return Status.OK_STATUS;
			}
		};
		refresh.setSystem(true);
		refresh.schedule();
	}

	/** Accepts only newer, complete, validated catalogs; optionally persists them atomically. */
	public synchronized boolean accept(final InputStream input, final Path cache) throws IOException {
		final byte[] bytes = input.readNBytes(MAX_BYTES + 1);
		if (bytes.length > MAX_BYTES) {
			throw new IOException("Hover documentation exceeds size limit"); //$NON-NLS-1$
		}
		final HoverDocumentation candidate = HoverDocumentation.read(new ByteArrayInputStream(bytes));
		if (closed || candidate.getVersion() <= current.getVersion() || !candidate.covers(bundled)) {
			return false;
		}
		if (cache != null) {
			Files.createDirectories(cache.getParent());
			final Path temporary = Files.createTempFile(cache.getParent(), "hover-documentation-", ".tmp"); //$NON-NLS-1$ //$NON-NLS-2$
			try {
				Files.write(temporary, bytes);
				Files.move(temporary, cache, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} finally {
				Files.deleteIfExists(temporary);
			}
		}
		current = candidate;
		return true;
	}

	/** Cancels background work and prevents late publication. */
	@Override
	public synchronized void close() {
		closed = true;
		if (refresh != null) {
			refresh.cancel();
		}
	}
}